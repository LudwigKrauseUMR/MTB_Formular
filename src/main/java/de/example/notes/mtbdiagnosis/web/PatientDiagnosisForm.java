package de.example.notes.mtbdiagnosis.web;

import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.Patient;
import jakarta.validation.Valid;

/**
 * The object behind the diagnosis form (MTB-108): the patient on top, the diagnosis below. Both parts
 * are the MV64e DTOs themselves; form inputs are named {@code patient.*} and {@code diagnosis.*}.
 * Validation cascades into both (constraints in {@code META-INF/validation/mv64e-mtb-diagnosis.xml}).
 */
public class PatientDiagnosisForm {

	@Valid
	private Patient patient;

	@Valid
	private MtbDiagnosis diagnosis;

	public PatientDiagnosisForm() {
		this(new Patient(), new MtbDiagnosis());
	}

	public PatientDiagnosisForm(Patient patient, MtbDiagnosis diagnosis) {
		this.patient = patient;
		this.diagnosis = diagnosis;
	}

	public Patient getPatient() {
		return patient;
	}

	public void setPatient(Patient patient) {
		this.patient = patient;
	}

	public MtbDiagnosis getDiagnosis() {
		return diagnosis;
	}

	public void setDiagnosis(MtbDiagnosis diagnosis) {
		this.diagnosis = diagnosis;
	}
}
