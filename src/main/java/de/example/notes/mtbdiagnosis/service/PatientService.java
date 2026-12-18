package de.example.notes.mtbdiagnosis.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.notes.mtbdiagnosis.domain.CodedValue;
import de.example.notes.mtbdiagnosis.domain.MtbPatient;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeSummary;
import de.example.notes.mtbdiagnosis.dto.patient.PatientForm;
import de.example.notes.mtbdiagnosis.dto.patient.PatientSummary;
import de.example.notes.mtbdiagnosis.dto.patient.PatientView;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;

/**
 * MTB-123: the patient is the top level of the GUI. A patient has one or more episodes of care; its data (sex, birth
 * date, …) is still entered in the diagnosis form (decision 0006).
 */
@Service
@Transactional
public class PatientService {

	private final MtbPatientRepository patients;

	private final EpisodeOfCareRepository episodes;

	private final MtbDiagnosisRepository diagnoses;

	private final EpisodeService episodeService;

	public PatientService(MtbPatientRepository patients, EpisodeOfCareRepository episodes,
			MtbDiagnosisRepository diagnoses, EpisodeService episodeService) {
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

	/** Stores a new patient with only its ID and returns its key. */
	public Long create(PatientForm form) {
		return patients.save(new MtbPatient(form.getPatientId().strip())).getPk();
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
