package de.example.notes.mtbdiagnosis.dto.mii;

/**
 * WHO grade of a central nervous system tumor: ValueSet {@code mii-vs-mtb-who-grad-tumor-zns} (SNOMED CT,
 * release {@value MiiMtbRelease#VERSION}).
 */
public enum MiiWhoGradZnsWert {

	GRADE_I("396922003", "World Health Organization grade I central nervous system tumor (finding)", "WHO grade I"),
	GRADE_II("396923008", "World Health Organization grade II central nervous system tumor (finding)", "WHO grade II"),
	GRADE_III("396924002", "World Health Organization grade III central nervous system tumor (finding)", "WHO grade III"),
	GRADE_IV("396925001", "World Health Organization grade IV central nervous system tumor (finding)", "WHO grade IV");

	private final String snomedCode;

	private final String display;

	private final String label;

	MiiWhoGradZnsWert(String snomedCode, String display, String label) {
		this.snomedCode = snomedCode;
		this.display = display;
		this.label = label;
	}

	/** The grade with this SNOMED CT code. */
	public static MiiWhoGradZnsWert fromSnomedCode(String code) {
		for (MiiWhoGradZnsWert value : values()) {
			if (value.snomedCode.equals(code)) {
				return value;
			}
		}
		throw new IllegalArgumentException("No WHO grade ZNS with SNOMED code '" + code + "'");
	}

	/** The value with this SNOMED CT code, or {@code null} when the code is not in the ValueSet. */
	public static MiiWhoGradZnsWert findBySnomedCode(String code) {
		for (MiiWhoGradZnsWert value : values()) {
			if (value.snomedCode.equals(code)) {
				return value;
			}
		}
		return null;
	}

	public String getSnomedCode() {
		return snomedCode;
	}

	/** SNOMED CT display as in the ValueSet. */
	public String getDisplay() {
		return display;
	}

	/** Short label for the form. */
	public String getLabel() {
		return label;
	}
}
