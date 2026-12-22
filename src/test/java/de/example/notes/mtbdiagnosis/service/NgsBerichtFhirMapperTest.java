package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Procedure;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;

/** MTB-129/MTB-131: an NGS-Bericht as MII DiagnosticReport with its genomic study and one Observation per part. */
@Tag("fhir")
class NgsBerichtFhirMapperTest {

	private static final String PATIENT = "urn:uuid:patient";

	private final NgsBerichtFhirMapper mapper = new NgsBerichtFhirMapper();

	@Test
	void everyPartIsExportedWithItsProfileAndReachedFromTheReport() {
		List<Resource> resources = mapper.resources(full(), PATIENT);

		assertThat(resources).extracting(Resource::fhirType)
			.containsExactly("DiagnosticReport", "Procedure", "Procedure", "Device", "Device", "Device", "Observation",
					"Observation", "Observation", "Observation", "Observation", "Observation", "Observation");
		DiagnosticReport report = (DiagnosticReport) resources.get(0);
		assertThat(report.getMeta().hasProfile(MiiMtbRelease.NGS_BERICHT_PROFILE)).isTrue();
		assertThat(report.getCode().getCodingFirstRep().getCode()).isEqualTo("51969-4");
		assertThat(report.getSubject().getReference()).isEqualTo(PATIENT);
		assertThat(report.getIssuedElement().getValueAsString()).startsWith("2026-09-30");

		Procedure study = (Procedure) resources.get(1);
		Procedure analysis = (Procedure) resources.get(2);
		assertThat(study.getMeta().hasProfile(MiiMtbRelease.GENOMIC_STUDY_PROFILE)).isTrue();
		assertThat(target(report.getExtensionByUrl(MiiMtbRelease.NGS_BERICHT_GENOMIC_STUDY_EXTENSION))).isEqualTo(url(study));
		assertThat(target(study.getExtension().get(0))).isEqualTo(url(analysis));
		assertThat(analysis.getMeta().hasProfile(MiiMtbRelease.GENOMIC_STUDY_ANALYSIS_PROFILE)).isTrue();
		Extension metrics = analysis.getExtensionByUrl(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-metrics");
		assertThat(((Quantity) metrics.getExtensionByUrl("read-depth").getValue()).getValue()).isEqualByComparingTo("850");
		assertThat(((Quantity) metrics.getExtensionByUrl("sequencing-coverage").getValue()).getCode()).isEqualTo("%");
		assertThat(metrics.getExtensionByUrl("metrics-description").getValue().primitiveValue())
			.isEqualTo("Sequencing Read Type: Paired-end; Read-Länge: 150 bp; Lückenstatistik: 0.8; gut");

		Observation results = (Observation) resources.get(6);
		assertThat(report.getResult()).as("one result: the profile's slices overlap").singleElement()
			.satisfies(r -> assertThat(r.getReference()).isEqualTo(url(results)));
		assertThat(results.getMeta().hasProfile()).isFalse();
		assertThat(results.getComponent()).as("MTB-139: no simple texts any more").isEmpty();
		assertThat(results.getNote()).extracting(n -> n.getText()).as("MTB-136/MTB-139: text only")
			.containsExactly("Einfache Variante: ev", "RNA-Fusion: keine weitere");
		List<Resource> parts = resources.subList(7, resources.size());
		assertThat(results.getHasMember()).extracting(Reference::getReference)
			.containsExactlyElementsOf(parts.stream().map(NgsBerichtFhirMapperTest::url).toList());
		assertThat(parts).extracting(r -> r.getMeta().getProfile().get(0).getValue())
			.containsExactly(MiiMtbRelease.MUTATIONSLAST_PROFILE, MiiMtbRelease.HRD_SCORE_PROFILE,
					MiiMtbRelease.BRCANESS_PROFILE, MiiMtbRelease.MSI_PROFILE, MiiMtbRelease.VARIANT_PROFILE,
					MiiMtbRelease.PLOIDIE_PROFILE);
		assertThat(parts).allSatisfy(r -> assertThat(((Observation) r).getSubject().getReference()).isEqualTo(PATIENT));
	}

	/** MTB-135: NGS_Metadaten go into the analysis, kits and sequencer are its devices. */
	@Test
	void ngsMetadatenAreInTheAnalysisAndKitsAreDevices() {
		List<Resource> resources = mapper.resources(full(), PATIENT);
		Procedure analysis = (Procedure) resources.get(2);
		CodeableConcept method = (CodeableConcept) analysis
			.getExtensionByUrl(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-method-type").getValue();
		assertThat(method.getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.ANALYSIS_METHOD_TYPE_CODE_SYSTEM);
		assertThat(method.getCodingFirstRep().getCode()).isEqualTo("tngs");
		CodeableConcept build = (CodeableConcept) analysis
			.getExtensionByUrl(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-genome-build").getValue();
		assertThat(build.getCodingFirstRep().getCode()).isEqualTo("LA26806-2");
		assertThat(analysis.getPerformedDateTimeType().getValueAsString()).isEqualTo("2026-09-28");
		assertThat(analysis.getNote()).extracting(n -> n.getText())
			.containsExactly("Fragmentierung: enzymatisch", "Pipeline: nf-core/sarek 3.4", "meta");

		List<Resource> devices = resources.subList(3, 6);
		assertThat(devices).extracting(d -> ((Device) d).getType().getCodingFirstRep().getCode())
			.containsExactly("sequencing-kit", "library-preparation-kit", "sequencing-device");
		assertThat(devices).allSatisfy(d -> assertThat(d.getMeta().hasProfile(MiiMtbRelease.GENOMIC_STUDY_DEVICE_PROFILE)).isTrue());
		Device sequencer = (Device) devices.get(2);
		assertThat(sequencer.getManufacturer()).isEqualTo("Illumina");
		assertThat(sequencer.getDeviceNameFirstRep().getName()).isEqualTo("NovaSeq 6000");
		List<Extension> uses = analysis.getExtensionsByUrl(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-device");
		assertThat(uses).hasSize(3).allSatisfy(use -> assertThat(use.getExtensionByUrl("function").getValue()).isNotNull());
		assertThat(uses).extracting(use -> target(use.getExtensionByUrl("device")))
			.containsExactlyElementsOf(devices.stream().map(NgsBerichtFhirMapperTest::url).toList());
	}

	@Test
	void otherMethodsAndGenomesKeepTheirCodeSystemOrText() {
		NgsBericht bericht = new NgsBericht();
		add(bericht, NgsPartType.NGS_METADATEN, Map.of("artSequenzierungCode", "ngs-mps", "referenzgenom", "T2T-CHM13"));
		Procedure analysis = (Procedure) mapper.resources(bericht, PATIENT).get(2);
		Coding method = ((CodeableConcept) analysis
			.getExtensionByUrl(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-method-type").getValue()).getCodingFirstRep();
		assertThat(method.getSystem()).isEqualTo(MiiMtbRelease.HL7_METHOD_TYPE_CODE_SYSTEM);
		assertThat(((CodeableConcept) analysis
			.getExtensionByUrl(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-genome-build").getValue()).getText())
			.isEqualTo("T2T-CHM13");
	}

	/** MTB-136: DNA_Fusion, RNA_Fusion and Copy_Number_Variante with the components of their MII profiles. */
	@Test
	void structuralChangesFollowTheirProfiles() {
		NgsBericht bericht = new NgsBericht();
		add(bericht, NgsPartType.DNA_FUSION, Map.of("numberReportedReads", "85", "domain5", "Kinase", "variantenId", "SV-1",
				"partner5Chromosom", "LA21257-3", "partner5Position", "1808661", "partner5Gen", "HGNC:3690 FGFR3",
				"partner3Chromosom", "LA21257-3", "partner3Position", "1739324", "partner3Gen", "TACC3"));
		add(bericht, NgsPartType.RNA_FUSION, Map.of("cosmicId", "COSF1171", "effect", "in-frame", "fusionPartner3", "ALK",
				"partner5Gen", "HGNC:1316 EML4", "partner5TranscriptId", "NM_019063.4", "partner5ExonId", "Exon 13",
				"partner5TranscriptPosition", "42396490", "partner5Strand", "SO:0002262", "partner3TranscriptId",
				"ENST00000389048.8", "partner3Strand", "SO:0002263"));
		add(bericht, NgsPartType.COPY_NUMBER_VARIANTE, Map.of("chromosom", "LA21260-7", "positionStart", "55019017",
				"positionEnde", "55211628", "betroffeneGene", "HGNC:3236 EGFR", "type", "high-level-gain", "totalCn", "24",
				"relativeCn", "11.4", "cna", "22", "reportedFocality", "fokal", "copyNumberNeutralLoh", "LA32-8"));

		List<Resource> resources = mapper.resources(bericht, PATIENT);
		Observation dna = observation(resources, MiiMtbRelease.DNA_FUSION_PROFILE);
		Observation rna = observation(resources, MiiMtbRelease.RNA_FUSION_PROFILE);
		Observation cnv = observation(resources, MiiMtbRelease.COPY_NUMBER_VARIANT_PROFILE);

		for (Observation variant : List.of(dna, rna, cnv)) {
			assertThat(variant.getCode().getCodingFirstRep().getCode()).isEqualTo("69548-6");
			assertThat(variant.getValueCodeableConcept().getCodingFirstRep().getCode()).isEqualTo("LA9633-4");
		}
		assertThat(codes(dna)).containsExactly("82121-5", "five-prime-chromosome", "five-prime-position", "five-prime-gene",
				"three-prime-chromosome", "three-prime-position", "three-prime-gene");
		assertThat(dna.getIdentifierFirstRep().getValue()).isEqualTo("SV-1");
		assertThat(value(dna, "five-prime-gene").getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.HGNC);
		assertThat(value(dna, "five-prime-gene").getCodingFirstRep().getCode()).isEqualTo("HGNC:3690");
		assertThat(value(dna, "three-prime-gene").getText()).isEqualTo("TACC3");
		assertThat(value(dna, "five-prime-chromosome").getCodingFirstRep().getDisplay()).isEqualTo("Chromosome 4");
		assertThat(dna.getNote()).extracting(n -> n.getText()).containsExactly("5'-Domäne: Kinase");

		assertThat(codes(rna)).containsExactly("five-prime-gene", "five-prime-transcript-id", "five-prime-exon-id",
				"five-prime-position", "five-prime-strand", "three-prime-gene", "three-prime-transcript-id",
				"three-prime-strand", "81252-9");
		assertThat(value(rna, "three-prime-gene").getText()).as("from 3'FusionPartner").isEqualTo("ALK");
		assertThat(value(rna, "five-prime-transcript-id").getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.REFSEQ);
		assertThat(value(rna, "three-prime-transcript-id").getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.ENSEMBL);
		assertThat(value(rna, "three-prime-strand").getCodingFirstRep().getDisplay()).isEqualTo("Crick_strand");
		assertThat(value(rna, "81252-9").getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.COSMIC);

		assertThat(codes(cnv)).containsExactly("48000-4", "81254-5", "48018-6", "82155-3", "relative-copy-number",
				"copy-number-allele-a", "type", "copy-number-neutral-loh");
		assertThat(cnv.getNote()).extracting(n -> n.getText()).containsExactly("Reported focality: fokal");
		assertThat(value(cnv, "type").getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.BWHC_COPY_NUMBER_VARIANT);
		assertThat(cnv.getComponent().get(1).getValueRange().getHigh().getValue()).isEqualByComparingTo("55211628");
	}

	private static Observation observation(List<Resource> resources, String profile) {
		return resources.stream().filter(r -> r.getMeta().hasProfile(profile)).map(Observation.class::cast).findFirst()
			.orElseThrow();
	}

	private static List<String> codes(Observation observation) {
		return observation.getComponent().stream().map(c -> c.getCode().getCodingFirstRep().getCode()).toList();
	}

	private static CodeableConcept value(Observation observation, String code) {
		return observation.getComponent().stream().filter(c -> c.getCode().getCodingFirstRep().getCode().equals(code))
			.findFirst().orElseThrow().getValueCodeableConcept();
	}

	@Test
	void valuesAreCodedAsTheProfilesRequire() {
		List<Resource> resources = mapper.resources(full(), PATIENT);
		Observation tmb = (Observation) resources.get(7);
		assertThat(tmb.getValueQuantity().getCode()).isEqualTo("1/1000000{Base}");
		assertThat(tmb.getValueQuantity().getValue()).isEqualByComparingTo("5.1");
		assertThat(tmb.getCode().getCodingFirstRep().getDisplay()).isEqualTo("Mutations/Megabase [# Ratio] in Tumor");
		assertThat(tmb.getInterpretationFirstRep().getCodingFirstRep()).satisfies(c -> {
			assertThat(c.getSystem()).isEqualTo(MiiMtbRelease.OBSERVATION_INTERPRETATION);
			assertThat(c.getCode()).isEqualTo("L");
			assertThat(c.getDisplay()).isEqualTo("Low");
		});
		assertThat(tmb.getNoteFirstRep().getText()).isEqualTo("Notiz");

		Observation hrd = (Observation) resources.get(8);
		assertThat(hrd.getValueIntegerType().getValue()).isEqualTo(43);
		assertThat(hrd.getComponent())
			.extracting(c -> c.getCode().getCodingFirstRep().getCode() + "=" + c.getValueIntegerType().getValue())
			.containsExactly("C18016=14", "C129774=12", "C120466=17");

		Observation msi = (Observation) resources.get(10);
		assertThat(msi.getValueQuantity().getCode()).isEqualTo("%");
		assertThat(msi.getInterpretationFirstRep().getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.LOINC);
		assertThat(msi.getMethod().getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.MSI_METHOD_CODE_SYSTEM);

		Observation rna = (Observation) resources.get(11);
		assertThat(rna.getIdentifierFirstRep().getValue()).isEqualTo("VAR-1");
		assertThat(rna.getComponent()).extracting(c -> c.getCode().getText())
			.containsExactly("Gen", "Transcript ID", "Transcripts per million",
					"Tissue corrected expression", "Raw counts", "Library size", "Cohort ranking");
		assertThat(rna.getComponent().get(2).getValueRatio().getDenominator().getValue()).isEqualByComparingTo("1000000");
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
		add(b, NgsPartType.NGS_METADATEN, Map.of("artSequenzierungCode", "tngs", "erstellungsdatum", "2026-09-28",
				"referenzgenom", "GRCh38", "fragmentierung", "enzymatisch", "pipeline", "nf-core/sarek 3.4", "bemerkung", "meta"));
		add(b, NgsPartType.SEQUENZIERKIT, Map.of("hersteller", "Illumina", "bezeichnung", "NovaSeq S2 Kit"));
		add(b, NgsPartType.LIBRARY_PRAEPARATIONSKIT, Map.of("hersteller", "Illumina", "bezeichnung", "TSO 500"));
		add(b, NgsPartType.SEQUENZIERGERAET, Map.of("modell", "NovaSeq 6000", "hersteller", "Illumina"));
		add(b, NgsPartType.EINFACHE_VARIANTE, Map.of("bemerkung", "ev"));
		add(b, NgsPartType.RNA_FUSION, Map.of("bemerkung", "keine weitere"));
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
