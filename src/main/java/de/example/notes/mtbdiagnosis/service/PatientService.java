package de.example.notes.mtbdiagnosis.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.notes.mtbdiagnosis.domain.CodedValue;
import de.example.notes.mtbdiagnosis.domain.MtbPatient;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeSummary;
import de.example.notes.mtbdiagnosis.dto.patient.PatientDiagnosis;
import de.example.notes.mtbdiagnosis.dto.patient.PatientSummary;
import de.example.notes.mtbdiagnosis.dto.patient.PatientView;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;
import dev.pcvolkmer.mv64e.model.Patient;

/**
 * MTB-123: the patient is the top level of the GUI. A patient has one or more episodes of care and diagnoses.
 * MTB-124: its data (MV64e {@code Patient}: sex, birth date, …) is entered in the patient form, no longer in the
 * diagnosis form.
 */
@Service
@Transactional
public class PatientService {

	private final MtbPatientRepository patients;

	private final EpisodeOfCareRepository episodes;

	private final MtbDiagnosisRepository diagnoses;

	private final EpisodeService episodeService;

	private final MtbPatientMapper patientMapper;

	public PatientService(MtbPatientRepository patients, EpisodeOfCareRepository episodes,
			MtbDiagnosisRepository diagnoses, EpisodeService episodeService, MtbPatientMapper patientMapper) {
		this.patientMapper = patientMapper;
		this.patients = patients;
		this.episodes = episodes;
		this.diagnoses = diagnoses;
		this.episodeService = episodeService;
	}

	/** All patients, by patient ID. */
	@Transactional(readOnly = true)
	public List<PatientSummary> findAll() {
		return patients.findAllByOrderByPatientIdAsc()
			.stream()
			.map(p -> new PatientSummary(p.getPk(), p.getPatientId(), label(p.getGender()), p.getBirthDate(),
					episodes.findByPatient_PatientIdOrderByPkAsc(p.getPatientId()).size(),
					diagnoses.findByPatient_IdOrderByPkAsc(p.getPatientId()).size()))
			.toList();
	}

	@Transactional(readOnly = true)
	public PatientView get(Long pk) {
		MtbPatient p = load(pk);
		String age = p.getAgeValue() == null ? null
				: p.getAgeValue().stripTrailingZeros().toPlainString()
						+ (p.getAgeUnit() == null ? "" : " " + p.getAgeUnit().getLabel());
		return new PatientView(p.getPk(), p.getPatientId(), label(p.getGender()), p.getBirthDate(),
				p.getDateOfDeath(), label(p.getVitalStatus()), age, label(p.getHealthInsuranceType()),
				p.getHealthInsurance() == null ? null : p.getHealthInsurance().getId(), p.getMunicipalityCode(),
				p.getManagingSite() == null ? null : p.getManagingSite().getCode());
	}

	/** The patient's episodes of care, oldest first. */
	@Transactional(readOnly = true)
	public List<EpisodeSummary> episodes(Long pk) {
		String patientId = load(pk).getPatientId();
		return episodeService.findAll().stream().filter(e -> patientId.equals(e.patientId()))
			.sorted((a, b) -> Long.compare(a.pk(), b.pk())).toList();
	}

	/** Whether a patient with this ID is stored. */
	@Transactional(readOnly = true)
	public boolean exists(String patientId) {
		return patientId != null && patients.findByPatientId(patientId.strip()).isPresent();
	}

	/** MTB-124: the stored data of the patient, as the MV64e DTO the patient form binds. */
	@Transactional(readOnly = true)
	public Patient getData(Long pk) {
		return patientMapper.toDto(load(pk));
	}

	/** MTB-124: stores a new patient with its data and returns its key; the ID must not be in use yet. */
	public Long create(Patient data) {
		String patientId = data.getId().strip();
		if (patients.findByPatientId(patientId).isPresent()) {
			throw new PatientExistsException(patientId);
		}
		MtbPatient entity = new MtbPatient(patientId);
		patientMapper.copyToEntity(data, entity);
		return patients.save(entity).getPk();
	}

	/** MTB-124: replaces the data of patient {@code pk}; its ID stays (episodes and diagnoses refer to it). */
	public void update(Long pk, Patient data) {
		patientMapper.copyToEntity(data, load(pk));
	}

	/** MTB-124: the patient's diagnoses, oldest first, with the episode each belongs to. */
	@Transactional(readOnly = true)
	public List<PatientDiagnosis> diagnoses(Long pk) {
		return diagnoses.findByPatient_IdOrderByPkAsc(load(pk).getPatientId())
			.stream()
			.map(d -> new PatientDiagnosis(d.getPk(),
					d.getCode() != null && d.getCode().getCode() != null ? d.getCode().getCode() : d.getDiagnosisId(),
					d.getRecordedOn(), d.getEpisodeOfCare() == null ? null : d.getEpisodeOfCare().getPk(),
					d.getEpisodeOfCare() == null ? null : d.getEpisodeOfCare().getAnmeldedatum()))
			.toList();
	}

	/** The key of the patient with this ID; 404 when there is none. */
	@Transactional(readOnly = true)
	public Long pkOf(String patientId) {
		return patients.findByPatientId(patientId).map(MtbPatient::getPk)
			.orElseThrow(() -> new PatientNotFoundException(patientId));
	}

	private static String label(CodedValue value) {
		return value == null ? null : value.getLabel();
	}

	private MtbPatient load(Long pk) {
		return patients.findById(pk).orElseThrow(() -> new PatientNotFoundException(pk));
	}
}
