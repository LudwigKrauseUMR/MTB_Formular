package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;

/** MTB-139: Einfache_Variante as mii-pr-mtb-einfache-variante, and RNA_Seq referring to it. */
@Tag("fhir")
class EinfacheVarianteFhirMapperTest {

	private static final String PATIENT = "urn:uuid:patient";

	private final NgsBerichtFhirMapper mapper = new NgsBerichtFhirMapper();

	private static final Map<String, String> BRAF = Map.ofEntries(Map.entry("chromosom", "LA21260-7"),
			Map.entry("dnaChange", "NM_004333.6:c.1799T>A"), Map.entry("proteinChange", "p.(Val600Glu)"),
			Map.entry("transcriptId", "NM_004333.6"), Map.entry("refAllele", "A"), Map.entry("altAllele", "T"),
			Map.entry("allelicFrequency", "30.25"), Map.entry("readDepth", "702"), Map.entry("dbsnpId", "rs113488022"),
			Map.entry("cosmicId", "COSV56056643"), Map.entry("dnaRegion", "Exon 15"), Map.entry("interpretation", "pathogen"),
			Map.entry("variantenId", "CRC-SNV-1"), Map.entry("bemerkung", "BRAF p.V600E"), Map.entry("genHgncId", "HGNC:1097"),
			Map.entry("genSymbol", "BRAF"), Map.entry("genEnsemblId", "ENSG00000157764"),
			Map.entry("genName", "B-Raf proto-oncogene, serine/threonine kinase"), Map.entry("positionStart", "140753336"),
			Map.entry("positionEnde", "140753337"));

	@Test
	void everyFieldBecomesAComponentOfTheProfile() {
		NgsBericht bericht = new NgsBericht();
		add(bericht, NgsPartType.EINFACHE_VARIANTE, BRAF);

		List<Resource> resources = mapper.resources(bericht, PATIENT);
		Observation variant = variant(resources);

		assertThat(variant.getCode().getCodingFirstRep().getCode()).isEqualTo("69548-6");
		assertThat(variant.getValueCodeableConcept().getCodingFirstRep().getCode()).isEqualTo("LA9633-4");
		assertThat(variant.getMethod().getCodingFirstRep().getCode()).isEqualTo("LA26398-0");
		assertThat(variant.getIdentifierFirstRep().getValue()).isEqualTo("CRC-SNV-1");
		assertThat(variant.getSubject().getReference()).isEqualTo(PATIENT);
		assertThat(variant.getComponent()).extracting(c -> c.getCode().getCodingFirstRep().getCode())
			.containsExactly("48000-4", "48018-6", "51958-7", "47999-8", "81254-5", "48004-6", "48005-3", "69547-8",
					"69551-0", "81258-6", "82121-5", "81252-9", "81252-9");
		assertThat(coding(variant, 0)).extracting(Coding::getSystem, Coding::getCode, Coding::getDisplay)
			.containsExactly(MiiMtbRelease.LOINC, "LA21260-7", "Chromosome 7");
		CodeableConcept gene = variant.getComponent().get(1).getValueCodeableConcept();
		assertThat(gene.getCoding()).extracting(c -> c.getSystem() + "|" + c.getCode() + "|" + c.getDisplay())
			.containsExactly(MiiMtbRelease.HGNC + "|HGNC:1097|BRAF", MiiMtbRelease.ENSEMBL + "|ENSG00000157764|BRAF");
		assertThat(gene.getText()).isEqualTo("B-Raf proto-oncogene, serine/threonine kinase");
		assertThat(coding(variant, 2).getSystem()).isEqualTo(MiiMtbRelease.REFSEQ);
		assertThat(variant.getComponent().get(3).getValueStringType().getValue()).isEqualTo("Exon 15");
		assertThat(variant.getComponent().get(4).getValueRange().getLow().getValue()).isEqualByComparingTo("140753336");
		assertThat(variant.getComponent().get(4).getValueRange().getHigh().getValue()).isEqualByComparingTo("140753337");
		assertThat(coding(variant, 5)).extracting(Coding::getSystem, Coding::getCode)
			.containsExactly(MiiMtbRelease.HGVS, "NM_004333.6:c.1799T>A");
		assertThat(coding(variant, 6).getCode()).isEqualTo("p.(Val600Glu)");
		assertThat(variant.getComponent().get(7).getValueStringType().getValue()).isEqualTo("A");
		assertThat(variant.getComponent().get(8).getValueStringType().getValue()).isEqualTo("T");
		assertThat(variant.getComponent().get(9).getValueQuantity()).satisfies(q -> {
			assertThat(q.getValue()).isEqualByComparingTo("30.25");
			assertThat(q.getCode()).isEqualTo("%");
		});
		assertThat(variant.getComponent().get(10).getValueQuantity().getValue()).isEqualByComparingTo("702");
		assertThat(coding(variant, 11)).extracting(Coding::getSystem, Coding::getCode)
			.containsExactly(MiiMtbRelease.DBSNP, "rs113488022");
		assertThat(coding(variant, 12)).extracting(Coding::getSystem, Coding::getCode)
			.containsExactly(MiiMtbRelease.COSMIC, "COSV56056643");
		assertThat(variant.getInterpretationFirstRep().getText()).isEqualTo("pathogen");
		assertThat(variant.getInterpretationFirstRep().hasCoding()).isFalse();
		assertThat(variant.getNote()).extracting(n -> n.getText()).containsExactly("BRAF p.V600E");
		assertThat(results(resources).getHasMember()).extracting(Reference::getReference)
			.contains("urn:uuid:" + variant.getIdElement().getIdPart());
	}

	@Test
	void emptyFieldsAreLeftOutAndATextOnlyEntryIsANote() {
		NgsBericht bericht = new NgsBericht();
		add(bericht, NgsPartType.EINFACHE_VARIANTE, Map.of("bemerkung", "keine nachgewiesen"));
		NgsBerichtService.write(bericht, NgsPartType.EINFACHE_VARIANTE, List.of(
				new EpisodePartRow(null, Map.of("bemerkung", "keine nachgewiesen")),
				new EpisodePartRow(null, Map.of("genSymbol", "TP53", "positionStart", "7673802"))));

		List<Resource> resources = mapper.resources(bericht, PATIENT);
		Observation variant = variant(resources);

		assertThat(resources.stream().filter(r -> r.getMeta().hasProfile(MiiMtbRelease.EINFACHE_VARIANTE_PROFILE)))
			.as("the text-only entry has no Observation").hasSize(1);
		assertThat(results(resources).getNote()).extracting(n -> n.getText())
			.containsExactly("Einfache Variante: keine nachgewiesen");
		assertThat(variant.getComponent()).extracting(c -> c.getCode().getCodingFirstRep().getCode())
			.containsExactly("48018-6", "81254-5");
		CodeableConcept gene = variant.getComponent().get(0).getValueCodeableConcept();
		assertThat(gene.hasCoding()).as("a symbol alone is text").isFalse();
		assertThat(gene.getText()).isEqualTo("TP53");
		assertThat(variant.getComponent().get(1).getValueRange().hasHigh()).isFalse();
		assertThat(variant.hasIdentifier()).isFalse();
		assertThat(variant.hasInterpretation()).isFalse();
		assertThat(variant.hasNote()).isFalse();
	}

	@Test
	void rnaSeqRefersToTheEinfacheVarianteWithItsVariantenId() {
		NgsBericht bericht = new NgsBericht();
		add(bericht, NgsPartType.EINFACHE_VARIANTE, BRAF);
		NgsBerichtService.write(bericht, NgsPartType.RNA_SEQ, List.of(
				new EpisodePartRow(null, Map.of("gen", "BRAF", "variantenId", "CRC-SNV-1")),
				new EpisodePartRow(null, Map.of("gen", "ESR1", "variantenId", "RNA-BC-1"))));

		List<Resource> resources = mapper.resources(bericht, PATIENT);
		Observation variant = variant(resources);
		List<Observation> rnaSeqs = resources.stream().filter(r -> r.getMeta().hasProfile(MiiMtbRelease.VARIANT_PROFILE))
			.map(Observation.class::cast).toList();

		assertThat(rnaSeqs).hasSize(2);
		assertThat(rnaSeqs.get(0).getDerivedFrom()).extracting(Reference::getReference)
			.containsExactly("urn:uuid:" + variant.getIdElement().getIdPart());
		assertThat(rnaSeqs.get(1).hasDerivedFrom()).as("no variant with that ID").isFalse();
		assertThat(rnaSeqs.get(1).getIdentifierFirstRep().getValue()).isEqualTo("RNA-BC-1");
		assertThat(rnaSeqs.get(0).getMeta().hasProfile(MiiMtbRelease.VARIANT_PROFILE)).as("HL7 profile kept").isTrue();
	}

	private static Observation variant(List<Resource> resources) {
		return resources.stream().filter(r -> r.getMeta().hasProfile(MiiMtbRelease.EINFACHE_VARIANTE_PROFILE))
			.map(Observation.class::cast).findFirst().orElseThrow();
	}

	private static Observation results(List<Resource> resources) {
		return resources.stream().filter(Observation.class::isInstance).map(Observation.class::cast)
			.filter(o -> "NGS-Ergebnisse".equals(o.getCode().getText())).findFirst().orElseThrow();
	}

	private static Coding coding(Observation observation, int component) {
		return observation.getComponent().get(component).getValueCodeableConcept().getCodingFirstRep();
	}

	private static void add(NgsBericht bericht, NgsPartType type, Map<String, String> values) {
		NgsBerichtService.write(bericht, type, List.of(new EpisodePartRow(null, values)));
	}
}
