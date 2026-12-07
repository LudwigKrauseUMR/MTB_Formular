package de.example.notes.mtbdiagnosis.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Form-backing DTO for the MTB diagnosis web form. Mirrors the fields of the MV64e DTO
 * {@code dev.pcvolkmer.mv64e.model.MtbDiagnosis}; the wrapper objects {@code grading},
 * {@code staging} and {@code type} are flattened to their {@code history} lists.
 */
public class MtbDiagnosisForm {

	public static final String ICD10_SYSTEM = "http://fhir.de/CodeSystem/bfarm/icd-10-gm";
	public static final String ICDO3_SYSTEM = "urn:oid:2.16.840.1.113883.6.43.1";
	public static final String TNM_SYSTEM = "UICC";
	public static final String PATIENT_TYPE = "Patient";

	@NotBlank(message = "Diagnosis ID is required")
	@Size(max = 255)
	private String id;

	@NotNull
	@Valid
	private ReferenceForm patient = new ReferenceForm(null, null, null, PATIENT_TYPE);

	@NotNull(message = "Recorded on is required")
	@PastOrPresent(message = "Recorded on must not be in the future")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate recordedOn;

	@NotNull
	@Valid
	private CodingForm code = CodingForm.withSystem(ICD10_SYSTEM);

	@NotNull
	@Valid
	private CodingForm topography = CodingForm.withSystem(ICDO3_SYSTEM);

	@NotEmpty(message = "At least one diagnosis type entry is required")
	@Valid
	private List<TypeEntryForm> typeHistory = new ArrayList<>();

	@Valid
	private List<CodingForm> germlineCodes = new ArrayList<>();

	@Valid
	private List<GradingEntryForm> gradingHistory = new ArrayList<>();

	@Valid
	private List<StagingEntryForm> stagingHistory = new ArrayList<>();

	@Valid
	private List<ReferenceForm> histology = new ArrayList<>();

	private GuidelineTreatmentStatusCode guidelineTreatmentStatus;

	private List<@Size(max = 4000) String> notes = new ArrayList<>();

	/** A new, empty form with one diagnosis-type row so the required section is visible. */
	public static MtbDiagnosisForm empty() {
		MtbDiagnosisForm form = new MtbDiagnosisForm();
		form.getTypeHistory().add(new TypeEntryForm());
		return form;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public ReferenceForm getPatient() {
		return patient;
	}

	public void setPatient(ReferenceForm patient) {
		this.patient = patient;
	}

	public LocalDate getRecordedOn() {
		return recordedOn;
	}

	public void setRecordedOn(LocalDate recordedOn) {
		this.recordedOn = recordedOn;
	}

	public CodingForm getCode() {
		return code;
	}

	public void setCode(CodingForm code) {
		this.code = code;
	}

	public CodingForm getTopography() {
		return topography;
	}

	public void setTopography(CodingForm topography) {
		this.topography = topography;
	}

	public List<TypeEntryForm> getTypeHistory() {
		return typeHistory;
	}

	public void setTypeHistory(List<TypeEntryForm> typeHistory) {
		this.typeHistory = typeHistory;
	}

	public List<CodingForm> getGermlineCodes() {
		return germlineCodes;
	}

	public void setGermlineCodes(List<CodingForm> germlineCodes) {
		this.germlineCodes = germlineCodes;
	}

	public List<GradingEntryForm> getGradingHistory() {
		return gradingHistory;
	}

	public void setGradingHistory(List<GradingEntryForm> gradingHistory) {
		this.gradingHistory = gradingHistory;
	}

	public List<StagingEntryForm> getStagingHistory() {
		return stagingHistory;
	}

	public void setStagingHistory(List<StagingEntryForm> stagingHistory) {
		this.stagingHistory = stagingHistory;
	}

	public List<ReferenceForm> getHistology() {
		return histology;
	}

	public void setHistology(List<ReferenceForm> histology) {
		this.histology = histology;
	}

	public GuidelineTreatmentStatusCode getGuidelineTreatmentStatus() {
		return guidelineTreatmentStatus;
	}

	public void setGuidelineTreatmentStatus(GuidelineTreatmentStatusCode guidelineTreatmentStatus) {
		this.guidelineTreatmentStatus = guidelineTreatmentStatus;
	}

	public List<String> getNotes() {
		return notes;
	}

	public void setNotes(List<String> notes) {
		this.notes = notes;
	}
}
