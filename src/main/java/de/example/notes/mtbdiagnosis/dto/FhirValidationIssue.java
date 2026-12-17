package de.example.notes.mtbdiagnosis.dto;

/**
 * One issue of the MII FHIR validator's {@code OperationOutcome}: severity ({@code fatal}, {@code error},
 * {@code warning} or {@code information}), where in the exported Bundle it was found, and the message.
 */
public record FhirValidationIssue(String severity, String location, String message) {

	public boolean isError() {
		return "error".equals(severity) || "fatal".equals(severity);
	}
}
