package de.example.notes.mtbdiagnosis.dto.patient;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** New patient (MTB-123): only the patient ID; the other patient data is entered in the diagnosis form. */
public class PatientForm {

	@NotBlank(message = "Patient ID is required.")
	@Size(max = 255, message = "At most 255 characters.")
	private String patientId;

	public PatientForm() {
	}

	public PatientForm(String patientId) {
		this.patientId = patientId;
	}

	public String getPatientId() {
		return patientId;
	}

	public void setPatientId(String patientId) {
		this.patientId = patientId;
	}
}
