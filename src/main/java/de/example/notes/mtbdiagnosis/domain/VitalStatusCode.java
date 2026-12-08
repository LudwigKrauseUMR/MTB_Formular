package de.example.notes.mtbdiagnosis.domain;

/** Mirrors {@code VitalStatusCoding.CodeEnum}. */
public enum VitalStatusCode implements CodedValue {
	ALIVE("alive", "Alive"),
	DECEASED("deceased", "Deceased");

	private final String code;
	private final String label;

	VitalStatusCode(String code, String label) {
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
