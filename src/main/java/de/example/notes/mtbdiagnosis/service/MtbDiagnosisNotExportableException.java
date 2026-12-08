package de.example.notes.mtbdiagnosis.service;

import java.util.List;

/** The diagnosis lacks data the FHIR profile requires, so it cannot be exported. */
public class MtbDiagnosisNotExportableException extends RuntimeException {

	private final List<String> missingFields;

	public MtbDiagnosisNotExportableException(List<String> missingFields) {
		super("Diagnosis cannot be exported as FHIR XML; missing: " + String.join(", ", missingFields));
		this.missingFields = List.copyOf(missingFields);
	}

	public List<String> getMissingFields() {
		return missingFields;
	}
}
