package de.example.notes.mtbdiagnosis.web;

import dev.pcvolkmer.mv64e.model.Patient;
import jakarta.validation.Valid;

/**
 * MTB-124: the patient form at the top level of the GUI. Holds the MV64e {@link Patient} unchanged (decision 0003);
 * inputs are {@code patient.*}, as they were in the diagnosis form (decision 0006).
 */
public class PatientDataForm {

	@Valid
	private Patient patient;

	public PatientDataForm() {
		this(new Patient());
	}

	public PatientDataForm(Patient patient) {
		this.patient = patient;
	}

	public Patient getPatient() {
		return patient;
	}

	public void setPatient(Patient patient) {
		this.patient = patient;
	}
}
