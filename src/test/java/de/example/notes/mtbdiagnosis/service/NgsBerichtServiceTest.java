package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;

/** MTB-131: the structured parts of an NGS-Bericht are stored in their own tables. */
@SpringBootTest
class NgsBerichtServiceTest {

	@Autowired
	NgsBerichtService service;

	@Autowired
	EpisodeService episodes;

	@Autowired
	MtbDiagnosisRepository repository;

	@Autowired
	EpisodeOfCareRepository episodeRepository;

	@Autowired
	MtbPatientRepository patients;

	@Autowired
	JdbcTemplate jdbc;

	@BeforeEach
	@AfterEach
	void clean() {
		repository.deleteAll();
		episodeRepository.deleteAll();
		patients.deleteAll();
	}

	/** A valid value for every field of the part. */
	static Map<String, String> everyValue(NgsPartType type) {
		Map<String, String> values = new LinkedHashMap<>();
		for (PartField field : type.getFields()) {
			values.put(field.key(), field.hasOptions() ? field.options().get(0).code() : switch (field.kind()) {
				case DECIMAL -> "2.61";
				case DATE -> "2026-09-28";
				case COUNT -> "43";
				default -> "Text " + field.key();
			});
		}
		return values;
	}

	@Test
	void everyFieldIsAPropertyOfItsEntityAndSurvivesARoundTrip() {
		Long episode = episodeWithBericht(Map.of("erstellungsdatum", "2026-09-30"));
		Long bericht = service.getAll(episode).get(0).pk();
		for (NgsPartType type : NgsPartType.values()) {
			service.saveParts(episode, bericht, type, List.of(new EpisodePartRow(null, everyValue(type))));

			assertThat(service.getAll(episode).get(0).parts().get(type)).as(type.name()).singleElement()
				.satisfies(row -> assertThat(row.getValues()).isEqualTo(everyValue(type)));
		}
	}

	@Test
	void entriesAreUpdatedAddedAndRemovedAndEmptyOnesNotStored() {
		Long episode = episodeWithBericht(Map.of("erstellungsdatum", "2026-09-30"));
		Long bericht = service.getAll(episode).get(0).pk();
		service.saveParts(episode, bericht, NgsPartType.RNA_SEQ,
				List.of(gen(null, "EGFR"), gen(null, "BRAF"), new EpisodePartRow()));
		List<EpisodePartRow> stored = service.getAll(episode).get(0).parts().get(NgsPartType.RNA_SEQ);
		assertThat(stored).extracting(r -> r.getValues().get("gen")).containsExactly("EGFR", "BRAF");

		service.saveParts(episode, bericht, NgsPartType.RNA_SEQ, List.of(gen(stored.get(1).getPk(), "KRAS")));

		assertThat(service.getAll(episode).get(0).parts().get(NgsPartType.RNA_SEQ)).singleElement().satisfies(row -> {
			assertThat(row.getPk()).isEqualTo(stored.get(1).getPk());
			assertThat(row.getValues()).containsEntry("gen", "KRAS");
		});
		assertThatThrownBy(() -> service.saveParts(episode, bericht, NgsPartType.TMB,
				List.of(new EpisodePartRow(null, Map.of("wert", "1")), new EpisodePartRow(null, Map.of("wert", "2")))))
			.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void partsAreDeletedWithTheirNgsBerichtAndKeptWhenItIsSaved() {
		Long episode = episodeWithBericht(Map.of("erstellungsdatum", "2026-09-30"));
		Long bericht = service.getAll(episode).get(0).pk();
		service.saveParts(episode, bericht, NgsPartType.TMB, List.of(new EpisodePartRow(null, Map.of("wert", "5.1"))));

		episodes.saveParts(episode, EpisodePartType.NGS_BERICHT,
				List.of(new EpisodePartRow(bericht, Map.of("erstellungsdatum", "2026-10-01"))));
		assertThat(service.getAll(episode).get(0).parts().get(NgsPartType.TMB)).hasSize(1);

		episodes.saveParts(episode, EpisodePartType.NGS_BERICHT, List.of());
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_tmb", Long.class)).isZero();
	}

	@Test
	void ngsBerichtOfAnotherEpisodeIsNotFound() {
		Long episode = episodeWithBericht(Map.of("erstellungsdatum", "2026-09-30"));
		Long bericht = service.getAll(episode).get(0).pk();
		Long other = episodes.create(new EpisodeForm("P-132", null));

		assertThatThrownBy(() -> service.saveParts(other, bericht, NgsPartType.TMB, List.of()))
			.isInstanceOf(NgsBerichtNotFoundException.class);
		assertThatThrownBy(() -> service.getAll(999_999L)).isInstanceOf(EpisodeNotFoundException.class);
	}

	/** MTB-135: kits and the sequencer belong to the NGS_Metadaten, which are created for them and keep them. */
	@Test
	void kitsAndSequencerBelongToTheNgsMetadaten() {
		Long episode = episodeWithBericht(Map.of("erstellungsdatum", "2026-09-30"));
		Long bericht = service.getAll(episode).get(0).pk();
		service.saveParts(episode, bericht, NgsPartType.SEQUENZIERGERAET,
				List.of(new EpisodePartRow(null, Map.of("modell", "NovaSeq 6000", "hersteller", "Illumina"))));
		service.saveParts(episode, bericht, NgsPartType.SEQUENZIERKIT,
				List.of(new EpisodePartRow(null, Map.of("bezeichnung", "Kit A"))));
		assertThatThrownBy(() -> service.saveParts(episode, bericht, NgsPartType.SEQUENZIERKIT,
				List.of(new EpisodePartRow(null, Map.of("bezeichnung", "Kit A")), new EpisodePartRow(null, Map.of("bezeichnung", "Kit B")))))
			.as("MTB-137: one per NGS_Metadaten").isInstanceOf(IllegalArgumentException.class);

		Map<NgsPartType, List<EpisodePartRow>> parts = service.getAll(episode).get(0).parts();
		assertThat(parts.get(NgsPartType.NGS_METADATEN)).as("created for the kits").singleElement()
			.satisfies(row -> assertThat(row.getValues().values()).containsOnlyNulls());
		assertThat(parts.get(NgsPartType.SEQUENZIERKIT)).extracting(r -> r.getValues().get("bezeichnung"))
			.containsExactly("Kit A");
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_ngs_metadaten", Long.class)).isOne();

		Long metadaten = parts.get(NgsPartType.NGS_METADATEN).get(0).getPk();
		service.saveParts(episode, bericht, NgsPartType.NGS_METADATEN,
				List.of(new EpisodePartRow(metadaten, Map.of("artSequenzierungCode", "tngs", "referenzgenom", "GRCh38"))));
		assertThat(service.getAll(episode).get(0).parts().get(NgsPartType.NGS_METADATEN).get(0).getValues())
			.containsEntry("artSequenzierungCode", "tngs").containsEntry("referenzgenom", "GRCh38");
		assertThat(jdbc.queryForObject("SELECT art_sequenzierung_code FROM mtb_ngs_metadaten", String.class)).isEqualTo("tngs");

		service.saveParts(episode, bericht, NgsPartType.NGS_METADATEN, List.of(new EpisodePartRow(metadaten, Map.of())));
		parts = service.getAll(episode).get(0).parts();
		assertThat(parts.get(NgsPartType.NGS_METADATEN).get(0).getValues()).as("emptied").containsEntry("referenzgenom", null);
		assertThat(parts.get(NgsPartType.SEQUENZIERKIT)).as("kept").hasSize(1);
		assertThat(parts.get(NgsPartType.SEQUENZIERGERAET)).hasSize(1);

		service.saveParts(episode, bericht, NgsPartType.SEQUENZIERKIT, List.of());
		service.saveParts(episode, bericht, NgsPartType.SEQUENZIERGERAET, List.of());
		service.saveParts(episode, bericht, NgsPartType.NGS_METADATEN, List.of());
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_ngs_metadaten", Long.class)).as("nothing left").isZero();
	}

	/** MTB-136: the partners of a fusion and the range of a CNV exist only with values, each partner on its side. */
	@Test
	void fusionPartnersAndCnvRangesAreStoredWithTheirValues() {
		Long episode = episodeWithBericht(Map.of("erstellungsdatum", "2026-09-30"));
		Long bericht = service.getAll(episode).get(0).pk();
		service.saveParts(episode, bericht, NgsPartType.RNA_FUSION, List.of(new EpisodePartRow(null,
				Map.of("fusionPartner5", "EML4", "partner5Gen", "HGNC:1316 EML4", "partner5Strand", "SO:0002262",
						"partner3Gen", "HGNC:427 ALK", "partner3TranscriptPosition", "29446394"))));
		service.saveParts(episode, bericht, NgsPartType.COPY_NUMBER_VARIANTE, List.of(new EpisodePartRow(null,
				Map.of("chromosom", "LA21260-7", "positionStart", "55019017", "positionEnde", "55211628",
						"betroffeneGene", "HGNC:3236 EGFR, MYC", "cna", "22"))));

		EpisodePartRow fusion = service.getAll(episode).get(0).parts().get(NgsPartType.RNA_FUSION).get(0);
		assertThat(fusion.getValues()).containsEntry("partner5Gen", "HGNC:1316 EML4")
			.containsEntry("partner5Strand", "SO:0002262")
			.containsEntry("partner3TranscriptPosition", "29446394")
			.containsEntry("partner3Strand", null);
		assertThat(jdbc.queryForList("SELECT seite, gen, strand_code FROM mtb_rna_fusion_partner ORDER BY seite DESC"))
			.extracting(row -> row.get("SEITE") + " " + row.get("GEN") + " " + row.get("STRAND_CODE"))
			.containsExactly("5 HGNC:1316 EML4 SO:0002262", "3 HGNC:427 ALK null");
		EpisodePartRow cnv = service.getAll(episode).get(0).parts().get(NgsPartType.COPY_NUMBER_VARIANTE).get(0);
		assertThat(cnv.getValues()).containsEntry("betroffeneGene", "HGNC:3236 EGFR, MYC")
			.containsEntry("positionEnde", "55211628")
			.containsEntry("cna", "22");
		assertThat(jdbc.queryForList("SELECT hgnc_id, symbol FROM mtb_gen_kodierung ORDER BY pk"))
			.extracting(row -> row.get("HGNC_ID") + " " + row.get("SYMBOL")).containsExactly("HGNC:3236 EGFR", "null MYC");

		Map<String, String> without3 = new java.util.HashMap<>(fusion.getValues());
		without3.put("partner3Gen", "");
		without3.put("partner3TranscriptPosition", "");
		service.saveParts(episode, bericht, NgsPartType.RNA_FUSION, List.of(new EpisodePartRow(fusion.getPk(), without3)));
		Map<String, String> noRange = new java.util.HashMap<>(cnv.getValues());
		noRange.put("positionStart", "");
		noRange.put("positionEnde", "");
		service.saveParts(episode, bericht, NgsPartType.COPY_NUMBER_VARIANTE, List.of(new EpisodePartRow(cnv.getPk(), noRange)));

		assertThat(jdbc.queryForList("SELECT seite FROM mtb_rna_fusion_partner", String.class)).as("empty 3' removed")
			.containsExactly("5");
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_positionsbereich", Long.class)).isZero();
	}

	/**
	 * MTB-136: an NGS-Bericht has at most one NGS-Metadaten and one of each complex biomarker; MTB-137: and one
	 * Sequenzierkit, Library-Präparationskit and Sequenziergerät.
	 */
	@Test
	void ngsMetadatenAndEachComplexBiomarkerOccurOncePerBericht() {
		Long episode = episodeWithBericht(Map.of("erstellungsdatum", "2026-09-30"));
		Long bericht = service.getAll(episode).get(0).pk();
		for (NgsPartType type : List.of(NgsPartType.NGS_METADATEN, NgsPartType.SEQUENZIERKIT,
				NgsPartType.LIBRARY_PRAEPARATIONSKIT, NgsPartType.SEQUENZIERGERAET, NgsPartType.TMB, NgsPartType.HRD_SCORE,
				NgsPartType.BRCANESS, NgsPartType.MSI)) {
			assertThat(type.isMultiple()).as(type.name()).isFalse();
			List<EpisodePartRow> two = List.of(new EpisodePartRow(null, Map.of(remarkOf(type), "a")),
					new EpisodePartRow(null, Map.of(remarkOf(type), "b")));
			assertThatThrownBy(() -> service.saveParts(episode, bericht, type, two)).as(type.name())
				.isInstanceOf(IllegalArgumentException.class);
		}
		for (NgsPartType type : List.of(NgsPartType.DNA_FUSION, NgsPartType.RNA_FUSION, NgsPartType.COPY_NUMBER_VARIANTE)) {
			assertThat(type.isMultiple()).as(type.name()).isTrue();
		}
	}

	private static String remarkOf(NgsPartType type) {
		return type.getFields().get(type.getFields().size() - 1).key();
	}

	/** The simple texts entered with MTB-129 are kept as Bemerkung (NGS-QC: Beschreibung) of the structured parts. */
	@Test
	void storedTextsAreMovedToTheirPartOnce() {
		Long episode = episodeWithBericht(Map.of("erstellungsdatum", "2026-09-30"));
		jdbc.update("UPDATE mtb_ngs_bericht SET ngs_qc = 'gut', tmb = '5.1 Mut/Mb', hrd_score = 'hrd', brcaness = 'nein', "
				+ "msi = 'MSS', rna_seq = 'EGFR hoch', ploidie = '2.1', ngs_metadaten = 'Panel', "
				+ "rna_fusion = 'keine nachgewiesen', dna_fusion = 'nicht bestimmt', cnv = 'EGFR-Amplifikation', "
				+ "einfache_variante = 'BRAF p.V600E'");

		assertThat(service.moveTextsToParts()).isEqualTo(12);
		assertThat(service.moveTextsToParts()).as("done once").isZero();

		Map<NgsPartType, List<EpisodePartRow>> parts = service.getAll(episode).get(0).parts();
		assertThat(parts.get(NgsPartType.NGS_QC).get(0).getValues()).containsEntry("beschreibung", "gut");
		assertThat(parts.get(NgsPartType.EINFACHE_VARIANTE)).as("MTB-139: no values parsed from the text").singleElement()
			.satisfies(row -> assertThat(row.getValues()).containsEntry("bemerkung", "BRAF p.V600E")
				.containsEntry("genSymbol", null).containsEntry("dnaChange", null));
		assertThat(parts.get(NgsPartType.TMB).get(0).getValues()).containsEntry("bemerkung", "5.1 Mut/Mb")
			.containsEntry("wert", null);
		assertThat(parts.get(NgsPartType.PLOIDIE).get(0).getValues()).containsEntry("bemerkung", "2.1");
		assertThat(parts.get(NgsPartType.NGS_METADATEN).get(0).getValues()).containsEntry("bemerkung", "Panel");
		assertThat(parts.get(NgsPartType.RNA_FUSION).get(0).getValues()).containsEntry("bemerkung", "keine nachgewiesen")
			.containsEntry("partner5Gen", null);
		assertThat(parts.get(NgsPartType.COPY_NUMBER_VARIANTE).get(0).getValues())
			.containsEntry("bemerkung", "EGFR-Amplifikation");
		assertThat(jdbc.queryForMap("SELECT tmb, cnv, einfache_variante FROM mtb_ngs_bericht")).containsEntry("TMB", null)
			.containsEntry("CNV", null)
			.containsEntry("EINFACHE_VARIANTE", null);
	}

	/** MTB-139: Gen and Positionsbereich of an Einfache_Variante are stored in their tables, and only with values. */
	@Test
	void einfacheVarianteStoresGeneAndPositionOnlyWithValues() {
		Long episode = episodeWithBericht(Map.of("erstellungsdatum", "2026-09-30"));
		Long bericht = service.getAll(episode).get(0).pk();
		Map<String, String> values = new java.util.HashMap<>(Map.of("chromosom", "LA21260-7", "dnaChange",
				"NM_004333.6:c.1799T>A", "allelicFrequency", "30.25", "readDepth", "702", "genHgncId", "HGNC:1097",
				"genSymbol", "BRAF", "genEnsemblId", "ENSG00000157764", "genName", "B-Raf proto-oncogene",
				"positionStart", "140753336", "positionEnde", "140753336"));
		service.saveParts(episode, bericht, NgsPartType.EINFACHE_VARIANTE,
				List.of(new EpisodePartRow(null, values), new EpisodePartRow(null, Map.of("bemerkung", "nur Text"))));

		List<EpisodePartRow> stored = service.getAll(episode).get(0).parts().get(NgsPartType.EINFACHE_VARIANTE);
		assertThat(stored).hasSize(2);
		assertThat(stored.get(0).getValues()).containsAllEntriesOf(Map.of("genSymbol", "BRAF", "genHgncId", "HGNC:1097",
				"positionStart", "140753336", "allelicFrequency", "30.25", "readDepth", "702"));
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_gen_kodierung WHERE einfache_variante_pk IS NOT NULL",
				Long.class)).as("none for the text-only entry").isEqualTo(1);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_positionsbereich WHERE einfache_variante_pk IS NOT NULL",
				Long.class)).isEqualTo(1);

		values.keySet().removeIf(key -> key.startsWith("gen") || key.startsWith("position"));
		service.saveParts(episode, bericht, NgsPartType.EINFACHE_VARIANTE,
				List.of(new EpisodePartRow(stored.get(0).getPk(), values)));
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_gen_kodierung", Long.class)).isZero();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_positionsbereich", Long.class)).isZero();
		assertThat(service.getAll(episode).get(0).parts().get(NgsPartType.EINFACHE_VARIANTE)).singleElement()
			.satisfies(row -> assertThat(row.getValues()).containsEntry("dnaChange", "NM_004333.6:c.1799T>A"));
	}

	private Long episodeWithBericht(Map<String, String> values) {
		Long episode = episodes.create(new EpisodeForm("P-131", null));
		episodes.saveParts(episode, EpisodePartType.NGS_BERICHT, List.of(new EpisodePartRow(null, values)));
		return episode;
	}

	private static EpisodePartRow gen(Long pk, String gen) {
		return new EpisodePartRow(pk, Map.of("gen", gen));
	}
}
