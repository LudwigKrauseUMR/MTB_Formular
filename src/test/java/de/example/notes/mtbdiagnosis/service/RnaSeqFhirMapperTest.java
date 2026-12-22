package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Resource;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;

/** MTB-140: the gene of an RNA_Seq entry is coded in the gene-studied component (validator: "No code provided"). */
@Tag("fhir")
class RnaSeqFhirMapperTest {

	private final NgsBerichtFhirMapper mapper = new NgsBerichtFhirMapper();

	@Test
	void geneStudiedHoldsHgncEnsemblAndEntrezCodings() {
		Observation rna = rnaSeq(Map.of("gen", "HGNC:3236 EGFR", "ensemblId", "ENSG00000146648", "entrezId", "1956"));

		CodeableConcept gene = gene(rna);
		assertThat(gene.getCoding()).extracting(c -> c.getSystem() + "|" + c.getCode()).containsExactly(
				MiiMtbRelease.HGNC + "|HGNC:3236", MiiMtbRelease.ENSEMBL + "|ENSG00000146648",
				MiiMtbRelease.NCBI_GENE + "|1956");
		assertThat(gene.getCodingFirstRep().getDisplay()).isEqualTo("EGFR");
		assertThat(gene.getText()).isEqualTo("EGFR");
		assertThat(rna.getComponent()).as("no gene ID coded as a variant (81252-9)")
			.noneMatch(c -> c.getCode().getCoding().stream().anyMatch(x -> "81252-9".equals(x.getCode())));
	}

	@Test
	void aSymbolAloneStaysTextAndIdsAloneAreCoded() {
		CodeableConcept symbol = gene(rnaSeq(Map.of("gen", "EGFR")));
		assertThat(symbol.hasCoding()).isFalse();
		assertThat(symbol.getText()).isEqualTo("EGFR");

		CodeableConcept ensembl = gene(rnaSeq(Map.of("ensemblId", "ENSG00000146648")));
		assertThat(ensembl.getCoding()).singleElement()
			.satisfies(c -> assertThat(c.getSystem()).isEqualTo(MiiMtbRelease.ENSEMBL));
	}

	private Observation rnaSeq(Map<String, String> values) {
		NgsBericht bericht = new NgsBericht();
		NgsBerichtService.write(bericht, NgsPartType.RNA_SEQ, List.of(new EpisodePartRow(null, values)));
		List<Resource> resources = mapper.resources(bericht, "urn:uuid:patient");
		return resources.stream().filter(r -> r.getMeta().hasProfile(MiiMtbRelease.VARIANT_PROFILE))
			.map(Observation.class::cast).findFirst().orElseThrow();
	}

	private static CodeableConcept gene(Observation rna) {
		return rna.getComponent().stream().filter(c -> "48018-6".equals(c.getCode().getCodingFirstRep().getCode()))
			.findFirst().orElseThrow().getValueCodeableConcept();
	}
}
