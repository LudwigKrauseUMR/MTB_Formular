package de.example.notes.mtbdiagnosis.domain;

/** Mirrors {@code GenderCoding.CodeEnum}. */
public enum GenderCode implements CodedValue {
	FEMALE("female", "Female"),
	MALE("male", "Male"),
	OTHER("other", "Other"),
	UNKNOWN("unknown", "Unknown");

	private final String code;
	private final String label;

	GenderCode(String code, String label) {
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
