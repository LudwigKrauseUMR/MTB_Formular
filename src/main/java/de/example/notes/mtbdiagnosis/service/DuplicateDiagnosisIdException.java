package de.example.notes.mtbdiagnosis.service;

public class DuplicateDiagnosisIdException extends RuntimeException {

	public DuplicateDiagnosisIdException(String diagnosisId) {
		super("A diagnosis with ID '" + diagnosisId + "' already exists");
	}
}
