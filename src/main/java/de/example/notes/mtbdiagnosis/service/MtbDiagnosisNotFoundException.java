package de.example.notes.mtbdiagnosis.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class MtbDiagnosisNotFoundException extends RuntimeException {

	public MtbDiagnosisNotFoundException(Long pk) {
		super("MTB diagnosis " + pk + " not found");
	}
}
