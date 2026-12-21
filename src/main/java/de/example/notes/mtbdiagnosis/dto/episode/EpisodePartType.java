package de.example.notes.mtbdiagnosis.dto.episode;

import static de.example.notes.mtbdiagnosis.dto.episode.ModelNode.of;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.code;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.count;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.date;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.decimal;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.longText;
import static de.example.notes.mtbdiagnosis.dto.episode.PartField.text;

import java.util.Arrays;

import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import java.util.List;
import java.util.Optional;

/**
 * The first-degree parts of {@code MTB_EpisodeOfCare} in the MII MTB logical model (MII_MTB_LM_wo_cardinalities.svg)
 * that get a simple form (MTB-122), in the model's order. {@code Diagnose} is not listed: it has its own, full form.
 * {@code MTB_Followup} has no owner in the model and belongs to the episode (decision 0014).
 */
public enum EpisodePartType {

	/** MTB-125: exported as Observation mii-pr-mtb-consent-given (SNOMED yes/no). */
	EINWILLIGUNG("einwilligung", "Einwilligung", "MTB_Einwilligung",
			List.of(code("status", "Einwilligung erteilt").asRequired()
				.withOptions(MiiMtbRelease.SNOMED, new PartOption("373066001", "Ja (373066001)", "Yes"),
						new PartOption("373067005", "Nein (373067005)", "No"))),
			List.of()),

	VORTHERAPIE("vortherapie", "Vortherapie", "Vortherapie",
			List.of(code("zulassungsstatus", "Zulassungsstatus"), count("therapielinie", "Therapielinie"),
					date("startdatum", "Startdatum"), date("enddatum", "Enddatum"), text("wirkstoffe", "Wirkstoffe"),
					code("systemischeTherapieEndeGrund", "Systemische Therapie Ende Grund"),
					text("typKategorie", "Typ / Kategorie")),
			List.of()),

	/** MTB-125: exported as Observation mii-pr-onko-allgemeiner-leistungszustand-ecog. */
	ECOG("ecog", "ECOG", "ECOG",
			List.of(date("datum", "Datum"),
					code("allgemeinerLeistungszustand", "Allgemeiner Leistungszustand").asRequired()
						.withOptions(MiiMtbRelease.ECOG_CODE_SYSTEM,
								new PartOption("0", "0 – normale, uneingeschränkte Aktivität", null),
								new PartOption("1", "1 – eingeschränkt bei Anstrengung, gehfähig", null),
								new PartOption("2", "2 – gehfähig, Selbstversorgung, nicht arbeitsfähig", null),
								new PartOption("3", "3 – begrenzte Selbstversorgung", null),
								new PartOption("4", "4 – völlig pflegebedürftig", null),
								new PartOption("U", "U – unbekannt", null))),
			List.of()),

	PROBE("probe", "Probe", "Probe",
			// MTB-125: exported as Specimen mii-pr-onko-specimen with Observation mii-pr-mtb-tumorzellgehalt.
			List.of(code("tumorzellgehaltMethode", "Tumorzellgehalt Methode").requiredTogetherWith("tumorzellgehaltWert")
				.withOptions(MiiMtbRelease.TUMORZELLGEHALT_METHOD_CODE_SYSTEM,
						new PartOption("histologic", "Histologisch", null),
						new PartOption("bioinformatic", "Bioinformatisch", null)),
					decimal("tumorzellgehaltWert", "Tumorzellgehalt (%)").requiredTogetherWith("tumorzellgehaltMethode")
						.withRange("0", "100")
						.withHelp(MiiMtbRelease.TUMORZELLGEHALT_HELP)),
			List.of()),

	MOLEKULAR_PATHOLOGIE_BEFUND("molekular-pathologie-befund", "Molekular-Pathologie-Befund",
			"Molekular_Pathologie_Befund", List.of(code("artDiagnostik", "Art der Diagnostik")),
			List.of(of("IHC_Befund", of("Protein_Befunde", of("IHC_Ergebnis", of("MSI_MMR_Ergebnis")))),
					of("ISH_Befund", of("ISH_Ergebnis")))),

	/**
	 * MTB-129: exported as DiagnosticReport mii-pr-mtb-ngs-bericht. The model's direct parts (NGS_QC ... CNV) are one
	 * simple text field each.
	 */
	NGS_BERICHT("ngs-bericht", "NGS-Bericht", "NGS_Bericht",
			List.of(date("erstellungsdatum", "Erstellungsdatum"), longText("ngsQc", "NGS-QC"),
					longText("ngsMetadaten", "NGS-Metadaten"),
					longText("tmb", "TMB"),
					longText("hrdScore", "HRD-Score"),
					longText("brcaness", "BRCAness"),
					longText("msi", "MSI"),
					longText("einfacheVariante", "Einfache Variante"),
					longText("rnaSeq", "RNA-Seq"),
					longText("rnaFusion", "RNA-Fusion"),
					longText("dnaFusion", "DNA-Fusion"),
					longText("ploidie", "Ploidie"),
					longText("cnv", "Copy-Number-Variante (CNV)")),
			List.of(of("NGS_QC"),
					of("NGS_Metadaten", of("Sequenzierkit"), of("Library_Praeperationskit"), of("Sequenziergeraet")),
					of("TMB"), of("HRD_Score"), of("BRCAness"), of("MSI"),
					of("Einfache_Variante", of("Gen_Kodierung"), of("Positionsbereich")), of("RNA_Seq"),
					of("RNA_Fusion", of("RNA_Fusion_Partner")), of("DNA_Fusion", of("DNA_Fusion_Partner")),
					of("Ploidie"), of("Copy_Number_Variante", of("Gen_Kodierung"), of("Positionsbereich")))),

	BESCHLUSS_THERAPIEPLAN("beschluss-therapieplan", "MTB-Beschluss / Therapieplan", "MTB_Beschluss_Therapieplan",
			List.of(date("erstellungsdatum", "Erstellungsdatum"), longText("protokollauszug", "Protokollauszug"),
					longText("statusBegruendung", "Status Begründung")),
			List.of(of("Therapie_Empfehlung", of("Evidenz_Level", of("Publikation")),
					of("Studien_Einschluss_Empfehlung")), of("Rebiopsie_Auftrag"),
					of("Humangenetische_Beratung_Auftrag"), of("Histologie_Reevaluation_Auftrag"))),

	FOLLOWUP("followup", "Follow-up", "MTB_Followup",
			List.of(date("erfassungsdatum", "Erfassungsdatum"), code("followUpStatus", "Follow-up Status"),
					code("grundNichtUmsetzung", "Grund Nicht-Umsetzung"),
					code("systemischeTherapie", "Systemische Therapie")),
			List.of(of("MTB_Systemische_Therapie", of("Response_Befund")), of("MTB_Antrag_Kostenuebernahme"),
					of("MTB_Antwort_Kostenuebernahme")));

	private final String slug;

	private final String label;

	private final String modelClass;

	private final List<PartField> fields;

	private final List<ModelNode> subTypes;

	EpisodePartType(String slug, String label, String modelClass, List<PartField> fields, List<ModelNode> subTypes) {
		this.slug = slug;
		this.label = label;
		this.modelClass = modelClass;
		this.fields = fields;
		this.subTypes = subTypes;
	}

	/** The part type with this URL segment, e.g. {@code ngs-bericht}. */
	public static Optional<EpisodePartType> fromSlug(String slug) {
		return Arrays.stream(values()).filter(type -> type.slug.equals(slug)).findFirst();
	}

	/** URL segment: {@code /episodes/{pk}/parts/{slug}}. */
	public String getSlug() {
		return slug;
	}

	public String getLabel() {
		return label;
	}

	/** The class name in the MII MTB logical model. */
	public String getModelClass() {
		return modelClass;
	}

	public List<PartField> getFields() {
		return fields;
	}

	/** The model's classes below this part; they have no form yet. */
	public List<ModelNode> getSubTypes() {
		return subTypes;
	}

	/** MTB-125: the field with {@code key}, if this part has one. */
	public Optional<PartField> field(String key) {
		return fields.stream().filter(f -> f.key().equals(key)).findFirst();
	}

	/** MTB-125: whether entries of this part are in the FHIR export (Einwilligung, ECOG, Probe; MTB-129: NGS-Bericht). */
	public boolean isExported() {
		return getFhirProfile() != null;
	}

	/** MTB-125: the name of the MII profile entries of this part are exported with; null when not exported. */
	public String getFhirProfile() {
		return switch (this) {
			case EINWILLIGUNG -> "mii-pr-mtb-consent-given";
			case ECOG -> "mii-pr-onko-allgemeiner-leistungszustand-ecog";
			case PROBE -> "mii-pr-onko-specimen + mii-pr-mtb-tumorzellgehalt";
			case NGS_BERICHT -> "mii-pr-mtb-ngs-bericht";
			default -> null;
		};
	}

	/**
	 * MTB-127: the parts shown on the Allgemein page of a Molekulares Tumorboard and listed under "Allgemein" in the
	 * navigation (with Diagnose), in the model's order.
	 */
	public static final List<EpisodePartType> ALLGEMEIN = List.of(EINWILLIGUNG, VORTHERAPIE, ECOG, PROBE);

	/** MTB-127: whether this part is on the Allgemein page. */
	public boolean isAllgemein() {
		return ALLGEMEIN.contains(this);
	}
}
