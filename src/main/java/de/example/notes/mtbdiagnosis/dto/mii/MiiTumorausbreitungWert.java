package de.example.notes.mtbdiagnosis.dto.mii;

/**
 * The value of a Tumorausbreitung: ValueSet {@code mii-vs-mtb-tumorausbreitung} (SNOMED CT, release
 * {@value MiiMtbRelease#VERSION}). The DNPM code is the one named in the ValueSet's source.
 */
public enum MiiTumorausbreitungWert {

	NO_EVIDENCE_OF_TUMOR("58899004", "No evidence of tumor", "tumor-free"),
	LOCAL_TUMOR_SPREAD("255127006", "Local tumor spread", "local"),
	METASTASES("128462008", "Metastases", "metastasized"),
	UNKNOWN("261665006", "Unknown", "unknown");

	private final String snomedCode;

	private final String display;

	private final String dnpmCode;

	MiiTumorausbreitungWert(String snomedCode, String display, String dnpmCode) {
		this.snomedCode = snomedCode;
		this.display = display;
		this.dnpmCode = dnpmCode;
	}

	/** The value with this SNOMED CT code. */
	public static MiiTumorausbreitungWert fromSnomedCode(String code) {
		for (MiiTumorausbreitungWert value : values()) {
			if (value.snomedCode.equals(code)) {
				return value;
			}
		}
		throw new IllegalArgumentException("No Tumorausbreitung value with SNOMED code '" + code + "'");
	}

	/** The value with this SNOMED CT code, or {@code null} when the code is not in the ValueSet. */
	public static MiiTumorausbreitungWert findBySnomedCode(String code) {
		for (MiiTumorausbreitungWert value : values()) {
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

	public String getDnpmCode() {
		return dnpmCode;
	}
}
