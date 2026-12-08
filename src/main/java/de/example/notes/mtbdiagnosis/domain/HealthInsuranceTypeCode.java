package de.example.notes.mtbdiagnosis.domain;

/** Mirrors {@code HealthInsuranceTypeCoding.CodeEnum}. */
public enum HealthInsuranceTypeCode implements CodedValue {
	GKV("GKV", "GKV – statutory health insurance"),
	PKV("PKV", "PKV – private health insurance"),
	BG("BG", "BG – employers' liability insurance"),
	BEI("BEI", "BEI – civil service allowance (Beihilfe)"),
	SEL("SEL", "SEL – self-payer"),
	SOZ("SOZ", "SOZ – social welfare office"),
	GPV("GPV", "GPV – statutory long-term care insurance"),
	PPV("PPV", "PPV – private long-term care insurance"),
	SKT("SKT", "SKT – other payer"),
	UNK("UNK", "UNK – unknown");

	private final String code;
	private final String label;

	HealthInsuranceTypeCode(String code, String label) {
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
