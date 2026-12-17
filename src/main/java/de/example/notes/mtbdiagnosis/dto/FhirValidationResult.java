package de.example.notes.mtbdiagnosis.dto;

import java.util.List;

/**
 * The outcome of sending one diagnosis' FHIR export to the MII FHIR validator (MTB-119). Either the
 * validator answered ({@code problem} is null, {@code issues} holds its OperationOutcome), or it could not be
 * used ({@code problem} says why, e.g. not reachable).
 *
 * @param validatorUrl the URL the export was posted to
 * @param problem why there is no validation result, or null
 * @param issues the validator's issues, most severe first
 */
public record FhirValidationResult(String validatorUrl, String problem, List<FhirValidationIssue> issues) {

	public static FhirValidationResult unavailable(String validatorUrl, String problem) {
		return new FhirValidationResult(validatorUrl, problem, List.of());
	}

	public boolean isAvailable() {
		return problem == null;
	}

	public long count(String severity) {
		return issues.stream().filter(i -> severity.equals(i.severity())).count();
	}

	/** Valid: the validator answered and reported no error or fatal issue. */
	public boolean isValid() {
		return isAvailable() && issues.stream().noneMatch(FhirValidationIssue::isError);
	}
}
