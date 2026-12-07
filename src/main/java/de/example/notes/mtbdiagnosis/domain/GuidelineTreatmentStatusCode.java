package de.example.notes.mtbdiagnosis.domain;

/** Mirrors {@code MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum}. */
public enum GuidelineTreatmentStatusCode implements CodedValue {
	UNKNOWN("unknown", "Unknown"),
	EXHAUSTED("exhausted", "Guideline therapies exhausted"),
	NON_EXHAUSTED("non-exhausted", "Guideline therapies not exhausted"),
	NO_GUIDELINES_AVAILABLE("no-guidelines-available", "No guidelines available"),
	IMPOSSIBLE("impossible", "Guideline therapy impossible");

	private final String code;
	private final String label;

	GuidelineTreatmentStatusCode(String code, String label) {
		this.code = code;
		this.label = label;
	}

	@Override
	public String getCode() {
		return code;
	}

	@Override
	public String getLabel() {
		return label;
	}
}
