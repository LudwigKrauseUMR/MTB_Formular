package de.example.notes.mtbdiagnosis.dto.episode;

import static de.example.notes.mtbdiagnosis.dto.episode.PartField.count;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.date;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.decimal;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.longText;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.text;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.yesNo;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;

/**
 * MTB-131: the direct parts of an NGS-Bericht with a structured form (MTB-135: also NGS_Metadaten with its kits and
 * the sequencer), in the order of the MII MTB logical model. The
 * fields are the model's attributes plus those of the part's FHIR profile (MII MTB 2026.0.1); coded fields offer the
 * profile's value set. The profile {@code mii-pr-mtb-ngs-bericht} allows one TMB, HRD-Score, BRCAness, MSI and Ploidie
 * per report, the study analysis one QC, and any number of RNA-Seq results.
 */
public enum NgsPartType implements PartDefinition {

	/** MTB-135: Art_Sequenzierung offers the value set mii-vs-mtb-genomic-analysis-method-type (MII codes, HL7 NGS). */
	NGS_METADATEN("ngs-metadaten", "NGS-Metadaten", "NGS_Metadaten", "mii-pr-mtb-genomic-study-analysis", false,
			List.of(text("artSequenzierungCode", "Art der Sequenzierung").withOptions(
					MiiMtbRelease.ANALYSIS_METHOD_TYPE_CODE_SYSTEM, new PartOption("tngs", "Targeted NGS", "Targeted NGS"),
					new PartOption("gene-panel", "Genpanel", "Genpanel"),
					new PartOption("fusion-detection-panel", "Fusions-Detektions-Panel", "Fusions-Detektions-Panel"),
					new PartOption("whole-genom-sequencing", "Whole Genome Sequencing (WGS)", "Whole Genom Sequencing (WGS)"),
					new PartOption("whole-exom-sequencing", "Whole Exome Sequencing (WES)", "Whole Exom Sequencing (WES)"),
					new PartOption("rnaseq-transcriptomics", "RNA Sequencing (RNA-Seq)", "RNA Sequencing (RNA-Seq)"),
					new PartOption("ngs-mps", "NGS / Massively parallel sequencing (HL7)",
							"Next-Generation (NGS)/Massively parallel sequencing (MPS)")),
					date("erstellungsdatum", "Erstellungsdatum"),
					text("referenzgenom", "Referenzgenom").withSuggestions("GRCh38", "GRCh37")
						.withHelp("GRCh38 und GRCh37 werden als LOINC-Code exportiert, anderes als Text."),
					text("fragmentierung", "Fragmentierung"), text("pipeline", "Pipeline (Bioinformatik)"), remark())),
	SEQUENZIERKIT("sequenzierkit", "Sequenzierkit", "Sequenzierkit", "genomic-study-device", true,
			List.of(text("hersteller", "Hersteller"), text("bezeichnung", "Bezeichnung"))),
	LIBRARY_PRAEPARATIONSKIT("library-praeparationskit", "Library-Präparationskit", "Library_Praeperationskit",
			"genomic-study-device", true, List.of(text("hersteller", "Hersteller"), text("bezeichnung", "Bezeichnung"))),
	SEQUENZIERGERAET("sequenziergeraet", "Sequenziergerät", "Sequenziergeraet", "genomic-study-device", true,
			List.of(text("modell", "Modell"), text("hersteller", "Hersteller"))),
	NGS_QC("ngs-qc", "NGS-QC", "NGS_QC", "mii-pr-mtb-genomic-study-analysis", false,
			List.of(text("sequencingReadType", "Sequencing Read Type").withSuggestions("Paired-end", "Single-end")
				.withHelp("Vorschläge; das MII-Profil gibt kein Value Set vor."),
					number("readLaenge", "Read-Länge (bp)"),
					positive("lueckenstatistik", "Lückenstatistik"),
					positive("leseTiefe", "Lesetiefe (Read Depth, x)"),
					decimal("abdeckung", "Abdeckung (Sequencing Coverage, %)").withRange("0", "100")
						.withHelp("Anteil der untersuchten Regionen, der sequenziert wurde."),
					longText("beschreibung", "Beschreibung"))),

	TMB("tmb", "TMB", "TMB", "mii-pr-mtb-mutationslast", false,
			List.of(positive("wert", "Wert (Mutationen/Megabase)"), highLow(), remark())),

	HRD_SCORE("hrd-score", "HRD-Score", "HRD_Score", "mii-pr-mtb-hrd-score", false,
			List.of(number("wert", "HRD-Score").withHelp("Ganze Zahl: Summe aus LOH, TAI und LST."), highLow(),
					number("loh", "LOH (Loss of Heterozygosity)"),
					number("tai", "TAI (Telomeric Allelic Imbalance)"),
					number("lst", "LST (Large-Scale State Transitions)"), remark())),

	BRCANESS("brcaness", "BRCAness", "BRCAness", "mii-pr-mtb-brcaness", false,
			List.of(positive("wert", "Wert (Score)"), highLow(), remark())),

	MSI("msi", "MSI", "MSI", "mii-pr-mtb-mikrosatelliteninstabilitaet", false,
			List.of(decimal("wert", "Wert (%)").withRange("0", "100")
				.withHelp("Einheit: Prozent, 0 bis 100. Beispiel: 2.61"),
					text("interpretation", "Interpretation").withOptions(MiiMtbRelease.LOINC,
							new PartOption("LA14122-8", "Stabil (LA14122-8)", "Stable"),
							new PartOption("LA14123-6", "Instabil (LA14123-6)", "Instable"),
							new PartOption("LA11884-6", "Unbestimmt (LA11884-6)", "Indeterminate"),
							new PartOption("LA26202-4", "MSI-L (LA26202-4)", "MSI-L"),
							new PartOption("LA26203-2", "MSI-H (LA26203-2)", "MSI-H")),
					text("methode", "Methode").withOptions(MiiMtbRelease.MSI_METHOD_CODE_SYSTEM,
							new PartOption("IHC", "IHC", "IHC"), new PartOption("PCR", "PCR", "PCR"),
							new PartOption("bioinformatic", "Sequenzierung (bioinformatisch)", "Sequenzierung")),
					remark())),

	/** Exported with the HL7 profile the MII profile mii-pr-mtb-rna-seq is based on (decision 0023). */
	RNA_SEQ("rna-seq", "RNA-Seq", "RNA_Seq", "variant (HL7 Genomics Reporting)", true,
			List.of(text("gen", "Gen (HGNC-Symbol)").withHelp("Beispiel: EGFR"),
					text("ensemblId", "Ensembl-ID").withHelp("Beispiel: ENSG00000146648"),
					text("entrezId", "Entrez-ID").withHelp("Beispiel: 1956"),
					text("transcriptId", "Transcript-ID"), text("variantenId", "Varianten-ID"),
					positive("transcriptsPerMillion", "Transcripts per Million"),
					yesNo("tissueCorrectedExpression", "Tissue Corrected Expression"),
					number("rawCounts", "Raw Counts"), number("librarySize", "Library Size"),
					number("cohortRanking", "Cohort Ranking"), remark())),

	PLOIDIE("ploidie", "Ploidie", "Ploidie", "mii-pr-mtb-ploidie", false,
			List.of(positive("kopienanzahl", "Kopienanzahl").withHelp("Beispiel: 2.4"), highLow(), remark()));

	private final String slug;

	private final String label;

	private final String modelClass;

	private final String fhirProfile;

	private final boolean multiple;

	private final List<PartField> fields;

	NgsPartType(String slug, String label, String modelClass, String fhirProfile, boolean multiple,
			List<PartField> fields) {
		this.slug = slug;
		this.label = label;
		this.modelClass = modelClass;
		this.fhirProfile = fhirProfile;
		this.multiple = multiple;
		this.fields = fields;
	}

	/** Value set high-low-codes-vs of HL7 Genomics Reporting (STU2), which the MII profiles require. */
	private static PartField highLow() {
		return text("interpretation", "Interpretation").withOptions(MiiMtbRelease.OBSERVATION_INTERPRETATION,
				new PartOption("H", "Hoch (H)", "High"), new PartOption("I", "Intermediär (I)", "Intermediate"),
				new PartOption("L", "Niedrig (L)", "Low"));
	}

	private static PartField remark() {
		return longText("bemerkung", "Bemerkung");
	}

	/** Decimal number from 0; 13 digits before the point fit into the column. */
	private static PartField positive(String key, String label) {
		return decimal(key, label).withRange("0", "9999999999999");
	}

	/** Whole number from 0 to the largest FHIR integer. */
	private static PartField number(String key, String label) {
		return count(key, label).withRange("0", "2147483647");
	}

	/**
	 * MTB-135: groups of parts on the NGS-Bericht page and in the navigation: NGS_Metadaten with its kits, the
	 * sequencer and the QC (NGS_QC refers to NGS_Metadaten), and the KomplexeBiomarker cluster of the logical model.
	 */
	public enum Group {

		NGS_METADATEN("gruppe-ngs-metadaten", "NGS-Metadaten", "NGS_Metadaten"),
		KOMPLEXE_BIOMARKER("gruppe-komplexe-biomarker", "Komplexe Biomarker", "KomplexeBiomarker");

		private final String slug;

		private final String label;

		private final String modelClass;

		Group(String slug, String label, String modelClass) {
			this.slug = slug;
			this.label = label;
			this.modelClass = modelClass;
		}

		public String getSlug() {
			return slug;
		}

		public String getLabel() {
			return label;
		}

		public String getModelClass() {
			return modelClass;
		}
	}

	/** The group of this part, null for one that stands alone (RNA-Seq, Ploidie). */
	public Group getGroup() {
		return switch (this) {
			case NGS_METADATEN, SEQUENZIERKIT, LIBRARY_PRAEPARATIONSKIT, SEQUENZIERGERAET, NGS_QC -> Group.NGS_METADATEN;
			case TMB, HRD_SCORE, BRCANESS, MSI -> Group.KOMPLEXE_BIOMARKER;
			case RNA_SEQ, PLOIDIE -> null;
		};
	}

	/** MTB-135: the kits and the sequencer, which belong to the NGS_Metadaten of the report. */
	public boolean isDevice() {
		return this == SEQUENZIERKIT || this == LIBRARY_PRAEPARATIONSKIT || this == SEQUENZIERGERAET;
	}

	/** The part type with this URL segment, e.g. {@code hrd-score}. */
	public static Optional<NgsPartType> fromSlug(String slug) {
		return Arrays.stream(values()).filter(type -> type.slug.equals(slug)).findFirst();
	}

	@Override
	public String getSlug() {
		return slug;
	}

	@Override
	public String getLabel() {
		return label;
	}

	/** The class name in the MII MTB logical model. */
	public String getModelClass() {
		return modelClass;
	}

	/** The name of the profile an entry is exported with. */
	public String getFhirProfile() {
		return fhirProfile;
	}

	/** Whether an NGS-Bericht can have several entries of this part. */
	public boolean isMultiple() {
		return multiple;
	}

	@Override
	public List<PartField> getFields() {
		return fields;
	}
}
