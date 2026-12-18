package de.example.notes.mtbdiagnosis.service;

import java.util.List;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.domain.MtbPatient;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;
import dev.pcvolkmer.mv64e.model.Patient;
import dev.pcvolkmer.mv64e.model.Reference;

/**
 * Stores and reads diagnoses and their patients; callers work with the MV64e DTOs
 * {@link dev.pcvolkmer.mv64e.model.MtbDiagnosis} and {@link Patient}.
 *
 * <p>A patient is stored once per patient ID and shared by all diagnoses that refer to that ID
 * ({@code MtbDiagnosis.patient.id}). Saving a diagnosis saves its patient too (created or updated); a
 * patient no diagnosis refers to any more is deleted, together with its empty episodes; a patient whose episode
 * holds data stays.
 *
 * <p>MTB-122: every diagnosis belongs to an episode of care of its patient ({@link EpisodeService#episodeFor}).
 */
@Service
@Transactional
public class MtbDiagnosisService {

	static final String PATIENT_TYPE = "Patient";

	private final MtbDiagnosisRepository repository;

	private final MtbPatientRepository patients;

	private final MtbDiagnosisMapper mapper;

	private final MtbPatientMapper patientMapper;

	private final MiiTumorausbreitungMapper tumorausbreitungMapper;

	private final MiiWhoGradZnsMapper whoGradZnsMapper;

	private final EpisodeService episodes;

	public MtbDiagnosisService(MtbDiagnosisRepository repository, MtbPatientRepository patients,
			MtbDiagnosisMapper mapper, MtbPatientMapper patientMapper, MiiTumorausbreitungMapper tumorausbreitungMapper,
			MiiWhoGradZnsMapper whoGradZnsMapper, EpisodeService episodes) {
		this.repository = repository;
		this.patients = patients;
		this.mapper = mapper;
		this.patientMapper = patientMapper;
		this.tumorausbreitungMapper = tumorausbreitungMapper;
		this.whoGradZnsMapper = whoGradZnsMapper;
		this.episodes = episodes;
	}

	/** All diagnoses, newest first, keyed by their technical key (used in URLs). */
	@Transactional(readOnly = true)
	public Map<Long, dev.pcvolkmer.mv64e.model.MtbDiagnosis> findAll() {
		Map<Long, dev.pcvolkmer.mv64e.model.MtbDiagnosis> result = new LinkedHashMap<>();
		repository.findAll(Sort.by(Sort.Direction.DESC, "recordedOn", "pk"))
			.forEach(entity -> result.put(entity.getPk(), mapper.toDto(entity)));
		return result;
	}

	@Transactional(readOnly = true)
	public dev.pcvolkmer.mv64e.model.MtbDiagnosis get(Long pk) {
		return mapper.toDto(load(pk));
	}

	/** The MII Tumorausbreitungen of diagnosis {@code pk} (empty objects where none is stored). */
	@Transactional(readOnly = true)
	public MiiDiagnoseTumorausbreitung getTumorausbreitung(Long pk) {
		return tumorausbreitungMapper.toDto(load(pk));
	}

	/** The MII WHO grade ZNS of diagnosis {@code pk} (an empty object when none is stored). */
	@Transactional(readOnly = true)
	public MiiWhoGradTumorZns getWhoGradZns(Long pk) {
		return whoGradZnsMapper.toDto(load(pk));
	}

	/**
	 * The stored patient with this ID; a patient with only the ID when none is stored (diagnoses saved
	 * before MTB-108 have no patient data) or when {@code patientId} is null.
	 */
	@Transactional(readOnly = true)
	public Patient getPatient(String patientId) {
		if (patientId == null) {
			return new Patient();
		}
		return patients.findByPatientId(patientId).map(patientMapper::toDto).orElseGet(() -> new Patient().id(patientId));
	}

	/** MTB-125: the IDs of all stored patients, sorted (the diagnosis form's patient dropdown). */
	@Transactional(readOnly = true)
	public List<String> patientIds() {
		return patients.findAllByOrderByPatientIdAsc().stream().map(MtbPatient::getPatientId).toList();
	}

	/** Whether a patient with this patient ID is stored. */
	@Transactional(readOnly = true)
	public boolean hasPatient(String patientId) {
		return patientId != null && patients.findByPatientId(patientId).isPresent();
	}

	/** MTB-122: whether any diagnosis refers to the patient with this ID. */
	@Transactional(readOnly = true)
	public boolean hasDiagnosis(String patientId) {
		return patientId != null && repository.existsByPatient_Id(patientId);
	}

	/** Stores a new diagnosis in the patient's first episode (see the next method). */
	public Long create(Patient patient, dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis,
			MiiDiagnoseTumorausbreitung tumorausbreitung, MiiWhoGradTumorZns whoGradZns) {
		return create(patient, diagnosis, tumorausbreitung, whoGradZns, null);
	}

	/**
	 * Stores a new diagnosis with its patient and returns the diagnosis' technical key. The diagnosis ID
	 * is generated here (a random UUID); an ID in {@code diagnosis} is ignored. The diagnosis refers to
	 * {@code patient} by its ID and belongs to episode {@code episodePk} when that is an episode of the patient,
	 * otherwise to the patient's first episode (created when missing).
	 */
	public Long create(Patient patient, dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis,
			MiiDiagnoseTumorausbreitung tumorausbreitung, MiiWhoGradTumorZns whoGradZns, Long episodePk) {
		savePatient(patient, diagnosis);
		MtbDiagnosis entity = new MtbDiagnosis();
		entity.setEpisodeOfCare(episodes.episodeFor(diagnosis.getPatient().getId(), episodePk, null));
		entity.setDiagnosisId(UUID.randomUUID().toString());
		mapper.copyToEntity(diagnosis, entity);
		tumorausbreitungMapper.copyToEntity(tumorausbreitung, entity);
		whoGradZnsMapper.copyToEntity(whoGradZns, entity);
		return repository.save(entity).getPk();
	}

	/**
	 * Replaces the values of a stored diagnosis, its patient and its MII data; the diagnosis ID never
	 * changes. The diagnosis stays in its episode unless the patient ID changed (MTB-122).
	 */
	public void update(Long pk, Patient patient, dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis,
			MiiDiagnoseTumorausbreitung tumorausbreitung, MiiWhoGradTumorZns whoGradZns) {
		MtbDiagnosis entity = load(pk);
		String previousPatientId = entity.getPatient() == null ? null : entity.getPatient().getId();
		savePatient(patient, diagnosis);
		mapper.copyToEntity(diagnosis, entity);
		tumorausbreitungMapper.copyToEntity(tumorausbreitung, entity);
		whoGradZnsMapper.copyToEntity(whoGradZns, entity);
		entity.setEpisodeOfCare(episodes.episodeFor(diagnosis.getPatient().getId(), null, entity.getEpisodeOfCare()));
		repository.flush();
		deletePatientIfUnused(previousPatientId);
	}

	public void delete(Long pk) {
		MtbDiagnosis entity = load(pk);
		String patientId = entity.getPatient() == null ? null : entity.getPatient().getId();
		repository.delete(entity);
		repository.flush();
		deletePatientIfUnused(patientId);
	}

	/** Creates or updates the patient and points the diagnosis' patient reference at its ID. */
	private void savePatient(Patient patient, dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis) {
		String patientId = patient.getId().strip();
		MtbPatient entity = patients.findByPatientId(patientId).orElseGet(() -> new MtbPatient(patientId));
		patientMapper.copyToEntity(patient, entity);
		patients.save(entity);
		Reference reference = diagnosis.getPatient() == null ? new Reference() : diagnosis.getPatient();
		reference.setId(patientId);
		if (reference.getType() == null || reference.getType().isBlank()) {
			reference.setType(PATIENT_TYPE);
		}
		diagnosis.setPatient(reference);
	}

	private void deletePatientIfUnused(String patientId) {
		if (patientId != null && !repository.existsByPatient_Id(patientId)) {
			// MTB-122: episodes without any data go with the patient's last diagnosis; episodes with data keep it.
			episodes.deleteEmptyEpisodes(patientId);
			if (!episodes.hasEpisode(patientId)) {
				patients.findByPatientId(patientId).ifPresent(patients::delete);
			}
		}
	}

	private MtbDiagnosis load(Long pk) {
		return repository.findById(pk).orElseThrow(() -> new MtbDiagnosisNotFoundException(pk));
	}
}
