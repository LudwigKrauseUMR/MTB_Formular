package de.example.notes.mtbdiagnosis.domain;

/** Mirrors {@code MtbDiagnosisTypeCoding.CodeEnum}. */
public enum DiagnosisTypeCode implements CodedValue {
	MAIN("main", "Main diagnosis"),
	METACHRONOUS("metachronous", "Metachronous"),
	SECONDARY("secondary", "Secondary");

	private final String code;
	private final String label;

	DiagnosisTypeCode(String code, String label) {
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
