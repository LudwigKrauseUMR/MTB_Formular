package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Procedure;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.junit.jupiter.api.Test;

import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;

/** MTB-129/MTB-131: an NGS-Bericht as MII DiagnosticReport with its genomic study and one Observation per part. */
class NgsBerichtFhirMapperTest {

	private static final String PATIENT = "urn:uuid:patient";

	private final NgsBerichtFhirMapper mapper = new NgsBerichtFhirMapper();

	@Test
	void everyPartIsExportedWithItsProfileAndReachedFromTheReport() {
		List<Resource> resources = mapper.resources(full(), PATIENT);

		assertThat(resources).extracting(Resource::fhirType)
			.containsExactly("DiagnosticReport", "Procedure", "Procedure", "Observation", "Observation", "Observation",
					"Observation", "Observation", "Observation", "Observation");
		DiagnosticReport report = (DiagnosticReport) resources.get(0);
		assertThat(report.getMeta().hasProfile(MiiMtbRelease.NGS_BERICHT_PROFILE)).isTrue();
		assertThat(report.getCode().getCodingFirstRep().getCode()).isEqualTo("51969-4");
		assertThat(report.getSubject().getReference()).isEqualTo(PATIENT);
		assertThat(report.getIssuedElement().getValueAsString()).startsWith("2026-09-30");

		Procedure study = (Procedure) resources.get(1);
		Procedure analysis = (Procedure) resources.get(2);
		assertThat(study.getMeta().hasProfile(MiiMtbRelease.GENOMIC_STUDY_PROFILE)).isTrue();
		assertThat(study.getNoteFirstRep().getText()).isEqualTo("NGS-Metadaten: meta");
		assertThat(target(report.getExtensionByUrl(MiiMtbRelease.NGS_BERICHT_GENOMIC_STUDY_EXTENSION))).isEqualTo(url(study));
		assertThat(target(study.getExtension().get(0))).isEqualTo(url(analysis));
		assertThat(analysis.getMeta().hasProfile(MiiMtbRelease.GENOMIC_STUDY_ANALYSIS_PROFILE)).isTrue();
		Extension metrics = analysis.getExtension().get(0);
		assertThat(((Quantity) metrics.getExtensionByUrl("read-depth").getValue()).getValue()).isEqualByComparingTo("850");
		assertThat(((Quantity) metrics.getExtensionByUrl("sequencing-coverage").getValue()).getCode()).isEqualTo("%");
		assertThat(metrics.getExtensionByUrl("metrics-description").getValue().primitiveValue())
			.isEqualTo("Sequencing Read Type: Paired-end; Read-Länge: 150 bp; Lückenstatistik: 0.8; gut");

		Observation results = (Observation) resources.get(3);
		assertThat(report.getResult()).as("one result: the profile's slices overlap").singleElement()
			.satisfies(r -> assertThat(r.getReference()).isEqualTo(url(results)));
		assertThat(results.getMeta().hasProfile()).isFalse();
		assertThat(results.getComponent())
			.extracting(c -> c.getCode().getText() + "=" + c.getValueStringType().getValue())
			.containsExactly("Einfache Variante=ev", "RNA-Fusion=rna", "DNA-Fusion=dna", "Copy-Number-Variante=cnv");
		List<Resource> parts = resources.subList(4, resources.size());
		assertThat(results.getHasMember()).extracting(Reference::getReference)
			.containsExactlyElementsOf(parts.stream().map(NgsBerichtFhirMapperTest::url).toList());
		assertThat(parts).extracting(r -> r.getMeta().getProfile().get(0).getValue())
			.containsExactly(MiiMtbRelease.MUTATIONSLAST_PROFILE, MiiMtbRelease.HRD_SCORE_PROFILE,
					MiiMtbRelease.BRCANESS_PROFILE, MiiMtbRelease.MSI_PROFILE, MiiMtbRelease.VARIANT_PROFILE,
					MiiMtbRelease.PLOIDIE_PROFILE);
		assertThat(parts).allSatisfy(r -> assertThat(((Observation) r).getSubject().getReference()).isEqualTo(PATIENT));
	}

	@Test
	void valuesAreCodedAsTheProfilesRequire() {
		List<Resource> resources = mapper.resources(full(), PATIENT);
		Observation tmb = (Observation) resources.get(4);
		assertThat(tmb.getValueQuantity().getCode()).isEqualTo("1/1000000{Base}");
		assertThat(tmb.getValueQuantity().getValue()).isEqualByComparingTo("5.1");
		assertThat(tmb.getCode().getCodingFirstRep().getDisplay()).isEqualTo("Mutations/Megabase [# Ratio] in Tumor");
		assertThat(tmb.getInterpretationFirstRep().getCodingFirstRep()).satisfies(c -> {
			assertThat(c.getSystem()).isEqualTo(MiiMtbRelease.OBSERVATION_INTERPRETATION);
			assertThat(c.getCode()).isEqualTo("L");
			assertThat(c.getDisplay()).isEqualTo("Low");
		});
		assertThat(tmb.getNoteFirstRep().getText()).isEqualTo("Notiz");

		Observation hrd = (Observation) resources.get(5);
		assertThat(hrd.getValueIntegerType().getValue()).isEqualTo(43);
		assertThat(hrd.getComponent())
			.extracting(c -> c.getCode().getCodingFirstRep().getCode() + "=" + c.getValueIntegerType().getValue())
			.containsExactly("C18016=14", "C129774=12", "C120466=17");

		Observation msi = (Observation) resources.get(7);
		assertThat(msi.getValueQuantity().getCode()).isEqualTo("%");
		assertThat(msi.getInterpretationFirstRep().getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.LOINC);
		assertThat(msi.getMethod().getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.MSI_METHOD_CODE_SYSTEM);

		Observation rna = (Observation) resources.get(8);
		assertThat(rna.getIdentifierFirstRep().getValue()).isEqualTo("VAR-1");
		assertThat(rna.getComponent()).extracting(c -> c.getCode().getText())
			.containsExactly("Gen", "Ensembl-ID", "Entrez-ID", "Transcript ID", "Transcripts per million",
					"Tissue corrected expression", "Raw counts", "Library size", "Cohort ranking");
		assertThat(rna.getComponent().get(4).getValueRatio().getDenominator().getValue()).isEqualByComparingTo("1000000");
	}

	@Test
	void emptyPartsAndEmptyEntriesAreLeftOut() {
		NgsBericht bericht = new NgsBericht();
		assertThat(mapper.resources(bericht, PATIENT)).isEmpty();

		bericht.setErstellungsdatum(LocalDate.of(2026, 9, 30));
		assertThat(mapper.resources(bericht, PATIENT)).singleElement().satisfies(r -> {
			assertThat(((DiagnosticReport) r).hasResult()).isFalse();
			assertThat(((DiagnosticReport) r).hasExtension()).isFalse();
		});
	}

	@Test
	void partWithOnlyARemarkSaysThatTheResultIsMissing() {
		NgsBericht bericht = new NgsBericht();
		add(bericht, NgsPartType.BRCANESS, Map.of("bemerkung", "nicht bestimmt"));

		List<Resource> resources = mapper.resources(bericht, PATIENT);

		assertThat(resources).extracting(Resource::fhirType).containsExactly("DiagnosticReport", "Observation", "Observation");
		Observation brcaness = (Observation) resources.get(2);
		assertThat(brcaness.hasValue()).isFalse();
		assertThat(brcaness.getDataAbsentReason().getCodingFirstRep().getCode()).isEqualTo("unknown");
		assertThat(brcaness.getNoteFirstRep().getText()).isEqualTo("nicht bestimmt");
	}

	private static NgsBericht full() {
		NgsBericht b = new NgsBericht();
		b.setErstellungsdatum(LocalDate.of(2026, 9, 30));
		b.setNgsMetadaten("meta");
		b.setEinfacheVariante("ev");
		b.setRnaFusion("rna");
		b.setDnaFusion("dna");
		b.setCnv("cnv");
		add(b, NgsPartType.NGS_QC, Map.of("sequencingReadType", "Paired-end", "readLaenge", "150", "lueckenstatistik", "0.8",
				"leseTiefe", "850", "abdeckung", "98.5", "beschreibung", "gut"));
		add(b, NgsPartType.TMB, Map.of("wert", "5.1", "interpretation", "L", "bemerkung", "Notiz"));
		add(b, NgsPartType.HRD_SCORE, Map.of("wert", "43", "interpretation", "H", "loh", "14", "tai", "12", "lst", "17"));
		add(b, NgsPartType.BRCANESS, Map.of("wert", "0.2", "interpretation", "L"));
		add(b, NgsPartType.MSI, Map.of("wert", "2.61", "interpretation", "LA14122-8", "methode", "bioinformatic"));
		add(b, NgsPartType.RNA_SEQ, Map.of("gen", "EGFR", "ensemblId", "ENSG00000146648", "entrezId", "1956", "transcriptId",
				"ENST00000275493", "variantenId", "VAR-1", "transcriptsPerMillion", "85.4", "tissueCorrectedExpression", "true",
				"rawCounts", "1250", "librarySize", "25000000", "cohortRanking", "3"));
		add(b, NgsPartType.PLOIDIE, Map.of("kopienanzahl", "2.4", "interpretation", "H"));
		return b;
	}

	/** Stores form values in the entity, as NgsBerichtService does. */
	private static void add(NgsBericht bericht, NgsPartType type, Map<String, String> values) {
		NgsBerichtService.write(bericht, type, List.of(new EpisodePartRow(null, values)));
	}

	private static String target(Extension extension) {
		return ((Reference) extension.getValue()).getReference();
	}

	private static String url(Resource resource) {
		return "urn:uuid:" + resource.getIdElement().getIdPart();
	}
}
