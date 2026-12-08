package de.example.notes.mtbdiagnosis.domain;

/** Mirrors {@code Age.UnitEnum}. */
public enum AgeUnitCode implements CodedValue {
	YEARS("Years", "Years"),
	MONTHS("Months", "Months");

	private final String code;
	private final String label;

	AgeUnitCode(String code, String label) {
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
