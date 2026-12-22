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
				List.of(new EpisodePartRow(bericht, Map.of("cnv", "EGFR-Amplifikation"))));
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
				List.of(new EpisodePartRow(null, Map.of("bezeichnung", "Kit A")), new EpisodePartRow(null, Map.of("bezeichnung", "Kit B"))));

		Map<NgsPartType, List<EpisodePartRow>> parts = service.getAll(episode).get(0).parts();
		assertThat(parts.get(NgsPartType.NGS_METADATEN)).as("created for the kits").singleElement()
			.satisfies(row -> assertThat(row.getValues().values()).containsOnlyNulls());
		assertThat(parts.get(NgsPartType.SEQUENZIERKIT)).extracting(r -> r.getValues().get("bezeichnung"))
			.containsExactly("Kit A", "Kit B");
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
		assertThat(parts.get(NgsPartType.SEQUENZIERKIT)).as("kept").hasSize(2);
		assertThat(parts.get(NgsPartType.SEQUENZIERGERAET)).hasSize(1);

		service.saveParts(episode, bericht, NgsPartType.SEQUENZIERKIT, List.of());
		service.saveParts(episode, bericht, NgsPartType.SEQUENZIERGERAET, List.of());
		service.saveParts(episode, bericht, NgsPartType.NGS_METADATEN, List.of());
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_ngs_metadaten", Long.class)).as("nothing left").isZero();
	}

	/** The simple texts entered with MTB-129 are kept as Bemerkung (NGS-QC: Beschreibung) of the structured parts. */
	@Test
	void storedTextsAreMovedToTheirPartOnce() {
		Long episode = episodeWithBericht(Map.of("cnv", "bleibt"));
		jdbc.update("UPDATE mtb_ngs_bericht SET ngs_qc = 'gut', tmb = '5.1 Mut/Mb', hrd_score = 'hrd', brcaness = 'nein', "
				+ "msi = 'MSS', rna_seq = 'EGFR hoch', ploidie = '2.1', ngs_metadaten = 'Panel'");

		assertThat(service.moveTextsToParts()).isEqualTo(8);
		assertThat(service.moveTextsToParts()).as("done once").isZero();

		Map<NgsPartType, List<EpisodePartRow>> parts = service.getAll(episode).get(0).parts();
		assertThat(parts.get(NgsPartType.NGS_QC).get(0).getValues()).containsEntry("beschreibung", "gut");
		assertThat(parts.get(NgsPartType.TMB).get(0).getValues()).containsEntry("bemerkung", "5.1 Mut/Mb")
			.containsEntry("wert", null);
		assertThat(parts.get(NgsPartType.PLOIDIE).get(0).getValues()).containsEntry("bemerkung", "2.1");
		assertThat(parts.get(NgsPartType.NGS_METADATEN).get(0).getValues()).containsEntry("bemerkung", "Panel");
		assertThat(jdbc.queryForMap("SELECT tmb, cnv FROM mtb_ngs_bericht")).containsEntry("TMB", null)
			.containsEntry("CNV", "bleibt");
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
