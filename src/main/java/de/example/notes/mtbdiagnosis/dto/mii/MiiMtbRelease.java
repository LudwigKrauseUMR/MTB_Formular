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

	/** MTB-125: LOINC, for the consent and Tumorzellgehalt codes. */
	public static final String LOINC = "http://loinc.org";

	/** MTB-125: Einwilligung (MTB_Einwilligung), LOINC 105511-0 with a SNOMED yes/no value. */
	public static final String CONSENT_GIVEN_PROFILE = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/StructureDefinition/mii-pr-mtb-consent-given";

	/** MTB-125: ECOG, from the MII Onkologie module (2026.0.3), referenced by the MTB Behandlungsepisode. */
	public static final String ECOG_PROFILE = "https://www.medizininformatik-initiative.de/fhir/ext/modul-onko/StructureDefinition/mii-pr-onko-allgemeiner-leistungszustand-ecog";

	public static final String ECOG_CODE_SYSTEM = "https://www.medizininformatik-initiative.de/fhir/ext/modul-onko/CodeSystem/mii-cs-onko-allgemeiner-leistungszustand-ecog";

	/** MTB-125: Probe, as the Specimen profile the MTB NGS-Bericht references (MII Onkologie). */
	public static final String SPECIMEN_PROFILE = "https://www.medizininformatik-initiative.de/fhir/ext/modul-onko/StructureDefinition/mii-pr-onko-specimen";

	/** MTB-125: Tumorzellgehalt of a Probe, value in percent. */
	public static final String TUMORZELLGEHALT_PROFILE = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/StructureDefinition/mii-pr-mtb-tumorzellgehalt";

	public static final String TUMORZELLGEHALT_METHOD_CODE_SYSTEM = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/CodeSystem/mii-cs-mtb-bestimmungsmethode-tumorzellgehalt";

	/**
	 * MTB-126: the unit of the Tumorzellgehalt. The FHIR profile mii-pr-mtb-tumorzellgehalt (MTB 2026.0.1) fixes
	 * valueQuantity to UCUM "%" (unit "percent"), so the value is the share of tumour cells in percent.
	 */
	public static final String TUMORZELLGEHALT_HELP = "Einheit: Prozent (%), Anteil der Tumorzellen an allen Zellen der Probe, "
			+ "0 bis 100. Beispiel: 70 % Tumorzellen → 70 eingeben (nicht 0.7); Dezimalpunkt: 35.5. "
			+ "FHIR: valueQuantity in UCUM \"%\" (Profil mii-pr-mtb-tumorzellgehalt).";


	private static final String MTB_PROFILE = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/StructureDefinition/";

	/** MTB-129: NGS-Bericht (DiagnosticReport). */
	public static final String NGS_BERICHT_PROFILE = MTB_PROFILE + "mii-pr-mtb-ngs-bericht";

	/** MTB-129: extension of the NGS-Bericht that refers to its {@link #GENOMIC_STUDY_PROFILE} Procedure. */
	public static final String NGS_BERICHT_GENOMIC_STUDY_EXTENSION = MTB_PROFILE + "mii-ex-mtb-ngs-bericht-genomic-study";

	/** MTB-129: NGS-Metadaten and NGS-QC (Procedure). */
	public static final String GENOMIC_STUDY_PROFILE = MTB_PROFILE + "mii-pr-mtb-genomic-study";

	/** MTB-129: MII code system with the BRCAness code. */
	public static final String MOLEKULARE_BIOMARKER_CODE_SYSTEM = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/CodeSystem/mii-cs-mtb-molekulare-biomarker";

	/** MTB-131: the NGS_QC values belong to the analysis of the genomic study (Procedure). */
	public static final String GENOMIC_STUDY_ANALYSIS_PROFILE = MTB_PROFILE + "mii-pr-mtb-genomic-study-analysis";

	public static final String MUTATIONSLAST_PROFILE = MTB_PROFILE + "mii-pr-mtb-mutationslast";

	public static final String HRD_SCORE_PROFILE = MTB_PROFILE + "mii-pr-mtb-hrd-score";

	public static final String BRCANESS_PROFILE = MTB_PROFILE + "mii-pr-mtb-brcaness";

	public static final String MSI_PROFILE = MTB_PROFILE + "mii-pr-mtb-mikrosatelliteninstabilitaet";

	public static final String PLOIDIE_PROFILE = MTB_PROFILE + "mii-pr-mtb-ploidie";

	/** MTB-131: canonical base of the HL7 Genomics Reporting guide (3.0.0), which the MII MTB module builds on. */
	public static final String GENOMICS_REPORTING = "http://hl7.org/fhir/uv/genomics-reporting/StructureDefinition/";

	/** MTB-131: base of mii-pr-mtb-rna-seq; the MII profile rejects every component (decision 0023). */
	public static final String VARIANT_PROFILE = GENOMICS_REPORTING + "variant";

	/** MTB-131: value set mii-vs-mtb-msi-method-type. */
	public static final String MSI_METHOD_CODE_SYSTEM = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/CodeSystem/mii-cs-mtb-msi-method-type";

	/** MTB-131: code system of value set high-low-codes-vs (H, I, L). */
	public static final String OBSERVATION_INTERPRETATION = "http://terminology.hl7.org/CodeSystem/v3-ObservationInterpretation";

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

	// MTB-135: NGS_Metadaten with its kits and the sequencer.
	public static final String GENOMIC_STUDY_DEVICE_PROFILE = MTB_PROFILE + "genomic-study-device";

	public static final String DEVICE_FUNCTION_CODE_SYSTEM = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/CodeSystem/mii-cs-mtb-genomicanalysis-devicefunction";

	public static final String ANALYSIS_METHOD_TYPE_CODE_SYSTEM = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/CodeSystem/mii-cs-mtb-genomic-analysis-method-type";

	public static final String HL7_METHOD_TYPE_CODE_SYSTEM = "http://hl7.org/fhir/uv/genomics-reporting/CodeSystem/genomic-study-method-type-cs";

	// MTB-136: StrukturelleVeraenderungen (DNA-/RNA-Fusion, Copy_Number_Variante).
	public static final String DNA_FUSION_PROFILE = MTB_PROFILE + "mii-pr-mtb-dna-fusion";

	public static final String RNA_FUSION_PROFILE = MTB_PROFILE + "mii-pr-mtb-rna-fusion";

	public static final String COPY_NUMBER_VARIANT_PROFILE = MTB_PROFILE + "mii-pr-mtb-copy-number-variant";

	/** MTB-139: Einfache_Variante. */
	public static final String EINFACHE_VARIANTE_PROFILE = MTB_PROFILE + "mii-pr-mtb-einfache-variante";

	/** MTB-139: HGVS nomenclature, as in the package example of mii-pr-mtb-einfache-variante. */
	public static final String HGVS = "http://varnomen.hgvs.org";

	/** MTB-139: dbSNP, as in the package example of mii-pr-mtb-einfache-variante. */
	public static final String DBSNP = "http://www.ncbi.nlm.nih.gov/projects/SNP";

	public static final String SEQUENCE_ONTOLOGY = "http://www.sequenceontology.org";

	public static final String HGNC = "http://www.genenames.org/geneId";

	public static final String COSMIC = "https://cancer.sanger.ac.uk/cosmic";

	public static final String REFSEQ = "https://www.ncbi.nlm.nih.gov/refseq/";

	public static final String ENSEMBL = "http://www.ensembl.org";

	/** NCBI Gene (Entrez) IDs, as HL7 Genomics Reporting codes them (MTB-140). */
	public static final String NCBI_GENE = "http://www.ncbi.nlm.nih.gov/gene";

	public static final String BWHC_COPY_NUMBER_VARIANT = "http://bwhc.de/mtb/genetics-copy-number-variant";
}
