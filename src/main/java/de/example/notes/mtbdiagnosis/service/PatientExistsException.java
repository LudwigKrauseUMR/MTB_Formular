package de.example.notes.mtbdiagnosis.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** MTB-124: a new patient's ID is already in use (answered with 409 when not handled by the form). */
@ResponseStatus(HttpStatus.CONFLICT)
public class PatientExistsException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public PatientExistsException(String patientId) {
		super("Patient " + patientId + " exists already");
	}
}
