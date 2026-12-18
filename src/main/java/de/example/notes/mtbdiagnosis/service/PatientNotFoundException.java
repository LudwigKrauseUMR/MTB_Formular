package de.example.notes.mtbdiagnosis.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** MTB-123: no patient with this key (answered with 404). */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class PatientNotFoundException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public PatientNotFoundException(Object key) {
		super("Patient " + key + " not found");
	}
}
