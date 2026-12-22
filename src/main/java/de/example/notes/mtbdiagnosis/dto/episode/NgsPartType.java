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
	SEQUENZIERKIT("sequenzierkit", "Sequenzierkit", "Sequenzierkit", "genomic-study-device", false,
			List.of(text("hersteller", "Hersteller"), text("bezeichnung", "Bezeichnung"))),
	LIBRARY_PRAEPARATIONSKIT("library-praeparationskit", "Library-Präparationskit", "Library_Praeperationskit",
			"genomic-study-device", false, List.of(text("hersteller", "Hersteller"), text("bezeichnung", "Bezeichnung"))),
	SEQUENZIERGERAET("sequenziergeraet", "Sequenziergerät", "Sequenziergeraet", "genomic-study-device", false,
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
	/**
	 * MTB-139: the attributes of the logical model (Gen, Positionsbereich, Interpretation) and the components the
	 * profile mii-pr-mtb-einfache-variante adds; Gen and Positionsbereich are boxes inside each entry.
	 */
	EINFACHE_VARIANTE("einfache-variante", "Einfache Variante", "Einfache_Variante", "mii-pr-mtb-einfache-variante", true,
			List.of(chromosome("chromosom"),
					text("dnaChange", "DNA-Veränderung (HGVS c.)")
						.withHelp("Mit Transkript, z. B. NM_004333.6:c.1799T>A"),
					text("proteinChange", "Protein-Veränderung (HGVS p.)").withHelp("z. B. p.(Val600Glu)"),
					transcript("transcriptId"), text("refAllele", "Referenz-Allel").withHelp("z. B. A"),
					text("altAllele", "Alternatives Allel").withHelp("z. B. T"),
					decimal("allelicFrequency", "Allelfrequenz (%)").withRange("0", "100").withHelp("z. B. 30.25"),
					number("readDepth", "Read-Tiefe (Allelic read depth)"),
					text("dbsnpId", "dbSNP-ID").withHelp("z. B. rs113488022"),
					text("cosmicId", "COSMIC-ID").withHelp("z. B. COSV56056643"),
					text("dnaRegion", "DNA-Region").withSuggestions("Exon 15", "Exon 19", "Exon 21", "Intron 1", "Promotor")
						.withHelp("z. B. Exon 15"),
					text("interpretation", "Interpretation").withSuggestions("pathogen", "wahrscheinlich pathogen",
							"unklare Signifikanz (VUS)", "wahrscheinlich benigne", "benigne"),
					text("variantenId", "Varianten-ID"), remark(),
					text("genHgncId", "HGNC-ID").withHelp("z. B. HGNC:1097"),
					text("genSymbol", "Symbol").withHelp("z. B. BRAF"),
					text("genEnsemblId", "Ensembl-ID").withHelp("z. B. ENSG00000157764"),
					text("genName", "Name des Gens (Name_Gen)").withHelp("z. B. B-Raf proto-oncogene, serine/threonine kinase"),
					count("positionStart", "Start"), count("positionEnde", "Ende"))),

	RNA_SEQ("rna-seq", "RNA-Seq", "RNA_Seq", "variant (HL7 Genomics Reporting)", true,
			List.of(text("gen", "Gen (HGNC-Symbol)").withHelp("Beispiel: HGNC:3236 EGFR oder EGFR"),
					text("ensemblId", "Ensembl-ID").withHelp("Beispiel: ENSG00000146648"),
					text("entrezId", "Entrez-ID").withHelp("Beispiel: 1956"),
					text("transcriptId", "Transcript-ID"), text("variantenId", "Varianten-ID"),
					positive("transcriptsPerMillion", "Transcripts per Million"),
					yesNo("tissueCorrectedExpression", "Tissue Corrected Expression"),
					number("rawCounts", "Raw Counts"), number("librarySize", "Library Size"),
					number("cohortRanking", "Cohort Ranking"), remark())),

	PLOIDIE("ploidie", "Ploidie", "Ploidie", "mii-pr-mtb-ploidie", false,
			List.of(positive("kopienanzahl", "Kopienanzahl").withHelp("Beispiel: 2.4"), highLow(), remark())),
	/** MTB-136: StrukturelleVeraenderungen; the 5' and 3' DNA_Fusion_Partner are part of each entry. */
	DNA_FUSION("dna-fusion", "DNA-Fusion", "DNA_Fusion", "mii-pr-mtb-dna-fusion", true,
			List.of(count("numberReportedReads", "Anzahl Reads (Number reported reads)"),
					text("domain5", "5'-Domäne"), text("domain3", "3'-Domäne"), text("variantenId", "Varianten-ID"),
					chromosome("partner5Chromosom"), count("partner5Position", "Position (Bruchpunkt)"),
					gene("partner5Gen"), chromosome("partner3Chromosom"),
					count("partner3Position", "Position (Bruchpunkt)"), gene("partner3Gen"), remark())),
	/** MTB-136: the 5' and 3' RNA_Fusion_Partner are part of each entry (the profile wants exactly one of each). */
	RNA_FUSION("rna-fusion", "RNA-Fusion", "RNA_Fusion", "mii-pr-mtb-rna-fusion", true,
			List.of(count("numberReportedReads", "Anzahl Reads (Number reported reads)"),
					text("cosmicId", "COSMIC-ID").withHelp("z. B. COSF1171"), text("effect", "Effekt (Effect)"),
					text("fusionPartner5", "5'-Fusionspartner"), text("fusionPartner3", "3'-Fusionspartner"),
					text("variantenId", "Varianten-ID"), gene("partner5Gen"),
					transcript("partner5TranscriptId"), text("partner5ExonId", "Exon-ID").withHelp("z. B. Exon 13"),
					count("partner5TranscriptPosition", "Transkript-Position (Bruchpunkt)"), strand("partner5Strand"),
					gene("partner3Gen"), transcript("partner3TranscriptId"),
					text("partner3ExonId", "Exon-ID").withHelp("z. B. Exon 20"),
					count("partner3TranscriptPosition", "Transkript-Position (Bruchpunkt)"), strand("partner3Strand"),
					remark())),
	/** MTB-136: with its Positionsbereich and the Reported_Affected_Genes (Gen_Kodierung). */
	COPY_NUMBER_VARIANTE("copy-number-variante", "Copy-Number-Variante", "Copy_Number_Variante",
			"mii-pr-mtb-copy-number-variant", true,
			List.of(chromosome("chromosom"), count("positionStart", "Positionsbereich: Start"),
					count("positionEnde", "Positionsbereich: Ende"),
					text("betroffeneGene", "Betroffene Gene (Reported_Affected_Genes)")
						.withHelp("Kommagetrennt, je HGNC-ID mit Symbol (\"HGNC:3236 EGFR\") oder nur Symbol."),
					text("type", "Typ (Type)").withOptions(MiiMtbRelease.BWHC_COPY_NUMBER_VARIANT,
							new PartOption("low-level-gain", "Low-level gain", "low-level-gain"),
							new PartOption("high-level-gain", "High-level gain (Amplifikation)", "high-level-gain"),
							new PartOption("loss", "Loss (Deletion)", "loss")),
					count("totalCn", "Total Copy Number (Total_CN)"),
					decimal("relativeCn", "Relative Copy Number (Relative_CN)"),
					count("cna", "Kopienzahl Allel A (CNA)"), count("cnb", "Kopienzahl Allel B (CNB)"),
					text("reportedFocality", "Fokalität (Reported_Focality)")
						.withHelp("Anteil in Prozent, z. B. 100; anderer Text wird als Bemerkung exportiert."),
					text("copyNumberNeutralLoh", "Copy-Number-neutraler LoH").withOptions(MiiMtbRelease.LOINC,
							new PartOption("LA33-6", "Ja", "Yes"), new PartOption("LA32-8", "Nein", "No")),
					text("variantenId", "Varianten-ID"), remark()));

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
		KOMPLEXE_BIOMARKER("gruppe-komplexe-biomarker", "Komplexe Biomarker", "KomplexeBiomarker"),
		/** MTB-136. */
		STRUKTURELLE_VERAENDERUNGEN("gruppe-strukturelle-veraenderungen", "Strukturelle Veränderungen",
				"StrukturelleVeraenderungen");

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
			case PLOIDIE, DNA_FUSION, RNA_FUSION, COPY_NUMBER_VARIANTE -> Group.STRUKTURELLE_VERAENDERUNGEN;
			case EINFACHE_VARIANTE, RNA_SEQ -> null;
		};
	}

	/** MTB-135: the kits and the sequencer, which belong to the NGS_Metadaten of the report; MTB-137: one of each. */
	public boolean isDevice() {
		return this == SEQUENZIERKIT || this == LIBRARY_PRAEPARATIONSKIT || this == SEQUENZIERGERAET;
	}

	/** MTB-136: fields of an entry shown together; label null for the entry's own fields. */
	public record FieldGroup(String label, String slug, List<PartField> fields) {
	}

	/**
	 * MTB-136: the fields in boxes: the entry's own, then the 5' and the 3' partner of a fusion; MTB-139: the Gen and the
	 * Positionsbereich of an Einfache_Variante.
	 */
	public List<FieldGroup> fieldGroups() {
		List<FieldGroup> groups = new java.util.ArrayList<>();
		String slug = null;
		List<PartField> run = null;
		for (PartField field : getFields()) {
			String[] box = box(field.key());
			String fieldSlug = box == null ? null : box[1];
			if (run == null || !java.util.Objects.equals(slug, fieldSlug)) {
				slug = fieldSlug;
				run = new java.util.ArrayList<>();
				groups.add(box == null ? new FieldGroup(null, null, run) : new FieldGroup(box[0], box[1], run));
			}
			run.add(field);
		}
		return groups;
	}

	/** Label and slug of the box a field belongs to, or null for the entry's own fields. */
	private String[] box(String key) {
		if (key.startsWith("partner5") || key.startsWith("partner3")) {
			String side = key.substring(7, 8);
			return new String[] { side + "'-Fusionspartner (" + getModelClass() + "_Partner)", "partner-" + side };
		}
		if (this == EINFACHE_VARIANTE && key.startsWith("gen")) {
			return new String[] { "Gen (Gen_Kodierung)", "gen" };
		}
		if (this == EINFACHE_VARIANTE && key.startsWith("position")) {
			return new String[] { "Positionsbereich", "positionsbereich" };
		}
		return null;
	}

	/** MTB-139: each entry has its own Save button (it saves the whole form, as the one at the end). */
	public boolean isSavedPerEntry() {
		return this == EINFACHE_VARIANTE;
	}

	/** Chromosomes of the LOINC answer list LL2938-0, which the variant profiles require. */
	private static PartField chromosome(String key) {
		return text(key, "Chromosom").withOptions(MiiMtbRelease.LOINC,
				new PartOption("LA21254-0", "1", "Chromosome 1"),
				new PartOption("LA21255-7", "2", "Chromosome 2"),
				new PartOption("LA21256-5", "3", "Chromosome 3"),
				new PartOption("LA21257-3", "4", "Chromosome 4"),
				new PartOption("LA21258-1", "5", "Chromosome 5"),
				new PartOption("LA21259-9", "6", "Chromosome 6"),
				new PartOption("LA21260-7", "7", "Chromosome 7"),
				new PartOption("LA21261-5", "8", "Chromosome 8"),
				new PartOption("LA21262-3", "9", "Chromosome 9"),
				new PartOption("LA21263-1", "10", "Chromosome 10"),
				new PartOption("LA21264-9", "11", "Chromosome 11"),
				new PartOption("LA21265-6", "12", "Chromosome 12"),
				new PartOption("LA21266-4", "13", "Chromosome 13"),
				new PartOption("LA21267-2", "14", "Chromosome 14"),
				new PartOption("LA21268-0", "15", "Chromosome 15"),
				new PartOption("LA21269-8", "16", "Chromosome 16"),
				new PartOption("LA21270-6", "17", "Chromosome 17"),
				new PartOption("LA21271-4", "18", "Chromosome 18"),
				new PartOption("LA21272-2", "19", "Chromosome 19"),
				new PartOption("LA21273-0", "20", "Chromosome 20"),
				new PartOption("LA21274-8", "21", "Chromosome 21"),
				new PartOption("LA21275-5", "22", "Chromosome 22"),
				new PartOption("LA21276-3", "X", "Chromosome X"),
				new PartOption("LA21277-1", "Y", "Chromosome Y"));
	}

	private static PartField gene(String key) {
		return text(key, "Gen").withHelp("HGNC-ID mit Symbol, z. B. \"HGNC:427 ALK\", oder nur das Symbol.");
	}

	private static PartField transcript(String key) {
		return text(key, "Transkript-ID").withHelp("RefSeq (NM_…) oder Ensembl (ENST…), z. B. NM_004304.5");
	}

	private static PartField strand(String key) {
		return text(key, "Strang (Strand)").withOptions(MiiMtbRelease.SEQUENCE_ONTOLOGY,
				new PartOption("SO:0002262", "+ (Watson)", "Watson_strand"),
				new PartOption("SO:0002263", "− (Crick)", "Crick_strand"));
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
