package de.example.notes.mtbdiagnosis.dto.mii;

/** The MII MTB module release the DTOs in this package follow, and the canonical URLs used from it. */
public final class MiiMtbRelease {

	/** Release of the MII Kerndatensatzmodul Molekulares Tumorboard (git tag v2026.0.1). */
	public static final String VERSION = "2026.0.1";

	public static final String TUMORAUSBREITUNG_PROFILE = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/StructureDefinition/mii-pr-mtb-tumorausbreitung";

	public static final String TUMORAUSBREITUNG_VALUE_SET = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/ValueSet/mii-vs-mtb-tumorausbreitung";

	public static final String DIAGNOSE_PRIMAERTUMOR_PROFILE = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/StructureDefinition/mii-pr-mtb-diagnose-primaertumor";

	public static final String WHO_GRAD_ZNS_PROFILE = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/StructureDefinition/mii-pr-mtb-who-grad-tumor-zns";

	public static final String WHO_GRAD_ZNS_VALUE_SET = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/ValueSet/mii-vs-mtb-who-grad-tumor-zns";

	public static final String SNOMED = "http://snomed.info/sct";

	/** NCI Thesaurus as the MTB profiles name it. */
	public static final String NCIT = "https://nih-ncpi.github.io/ncpi-fhir-ig/CodeSystem-ncit.html";

	/** {@code Observation.code} of a Tumorausbreitung: SNOMED 371508000 "Tumor stage". */
	public static final String TUMOR_STAGE_CODE = "371508000";

	public static final String TUMOR_STAGE_DISPLAY = "Tumor stage";

	/** {@code Observation.code} of a WHO grade ZNS: SNOMED 396921005. */
	public static final String WHO_GRAD_ZNS_CODE = "396921005";

	public static final String WHO_GRAD_ZNS_DISPLAY = "WHO grade finding for central nervous system tumor";

	/** {@code Condition.stage.type} of slice {@code WHOGradZNS}: SNOMED 396920006. */
	public static final String WHO_GRAD_ZNS_STAGE_TYPE_CODE = "396920006";

	public static final String WHO_GRAD_ZNS_STAGE_TYPE_DISPLAY = "WHO grade for central nervous system tumor";

	private MiiMtbRelease() {
	}
}
