package de.example.notes.mtbdiagnosis.domain;

/** Mirrors {@code TumorStagingMethodCoding.CodeEnum}. */
public enum StagingMethodCode implements CodedValue {
	CLINICAL("clinical", "Clinical"),
	PATHOLOGIC("pathologic", "Pathologic");

	private final String code;
	private final String label;

	StagingMethodCode(String code, String label) {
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
