package de.example.notes.mtbdiagnosis.domain.tumorboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;

import jakarta.persistence.EntityManager;

import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.domain.MtbPatient;
import de.example.notes.mtbdiagnosis.domain.ReferenceValue;

/** MTB-121: the tables of the MII MTB logical model exist, start empty, and every new column is optional. */
@DataJpaTest
class TumorboardSchemaTest {

	/** One table per class of the logical model (MII_MTB_LM_wo_cardinalities.svg), except Diagnose. */
	static final List<String> MODEL_TABLES = List.of(
			"mtb_antrag_kostenuebernahme",
			"mtb_antwort_kostenuebernahme",
			"mtb_beschluss_therapieplan",
			"mtb_brcaness",
			"mtb_copy_number_variante",
			"mtb_dna_fusion",
			"mtb_dna_fusion_partner",
			"mtb_ecog",
			"mtb_einfache_variante",
			"mtb_einwilligung",
			"mtb_episode_of_care",
			"mtb_evidenz_level",
			"mtb_followup",
			"mtb_gen_kodierung",
			"mtb_histologie_reevaluation_auftrag",
			"mtb_hrd_score",
			"mtb_humangenetische_beratung_auftrag",
			"mtb_ihc_befund",
			"mtb_ihc_ergebnis",
			"mtb_ish_befund",
			"mtb_ish_ergebnis",
			"mtb_library_praeparationskit",
			"mtb_molekular_pathologie_befund",
			"mtb_msi",
			"mtb_msi_mmr_ergebnis",
			"mtb_ngs_bericht",
			"mtb_ngs_metadaten",
			"mtb_ngs_qc",
			"mtb_ploidie",
			"mtb_positionsbereich",
			"mtb_probe",
			"mtb_protein_befund",
			"mtb_publikation",
			"mtb_rebiopsie_auftrag",
			"mtb_response_befund",
			"mtb_rna_fusion",
			"mtb_rna_fusion_partner",
			"mtb_rna_seq",
			"mtb_sequenziergeraet",
			"mtb_sequenzierkit",
			"mtb_studien_einschluss_empfehlung",
			"mtb_systemische_therapie",
			"mtb_therapie_empfehlung",
			"mtb_tmb",
			"mtb_vortherapie");

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@Test
	void everyModelClassHasAnEmptyTable() {
		assertThat(MODEL_TABLES).hasSize(45);
		for (String table : MODEL_TABLES) {
			assertThat(jdbc.queryForObject(
					"SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE LOWER(TABLE_NAME) = ?", Integer.class, table))
				.as(table).isEqualTo(1);
			assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class)).as(table).isZero();
		}
	}

	@Test
	void everyNewColumnIsOptional() {
		for (String table : MODEL_TABLES) {
			List<Map<String, Object>> columns = jdbc.queryForList(
					"SELECT COLUMN_NAME, IS_NULLABLE FROM INFORMATION_SCHEMA.COLUMNS WHERE LOWER(TABLE_NAME) = ?",
					table);
			assertThat(columns).as(table).isNotEmpty();
			for (Map<String, Object> column : columns) {
				if (!"PK".equals(column.get("COLUMN_NAME"))) {
					assertThat(column.get("IS_NULLABLE")).as(table + "." + column.get("COLUMN_NAME")).isEqualTo("YES");
				}
			}
		}
		assertThat(jdbc.queryForObject("SELECT IS_NULLABLE FROM INFORMATION_SCHEMA.COLUMNS "
				+ "WHERE LOWER(TABLE_NAME) = 'mtb_diagnosis' AND LOWER(COLUMN_NAME) = 'episode_of_care_pk'", String.class))
			.isEqualTo("YES");
	}

	@Test
	void aggregationsAreStoredAsLinksToTheOwner() {
		MtbPatient patient = new MtbPatient("P-121");
		entityManager.persist(patient);
		EpisodeOfCare episode = new EpisodeOfCare();
		episode.setPatient(patient);
		entityManager.persist(episode);
		NgsBericht bericht = new NgsBericht();
		bericht.setEpisodeOfCare(episode);
		entityManager.persist(bericht);
		EinfacheVariante variante = new EinfacheVariante();
		variante.setNgsBericht(bericht);
		entityManager.persist(variante);
		GenKodierung gen = new GenKodierung();
		gen.setEinfacheVariante(variante);
		gen.setSymbol("BRAF");
		entityManager.persist(gen);
		MtbDiagnosis diagnosis = new MtbDiagnosis();
		diagnosis.setDiagnosisId("D-121");
		diagnosis.setPatient(new ReferenceValue("P-121", null, null, "Patient"));
		diagnosis.setEpisodeOfCare(episode);
		entityManager.persist(diagnosis);
		entityManager.flush();
		entityManager.clear();

		GenKodierung loaded = entityManager.find(GenKodierung.class, gen.getPk());
		assertThat(loaded.getEinfacheVariante().getNgsBericht().getEpisodeOfCare().getPatient().getPatientId())
			.isEqualTo("P-121");
		assertThat(loaded.getCopyNumberVariante()).isNull();
		assertThat(entityManager.find(MtbDiagnosis.class, diagnosis.getPk()).getEpisodeOfCare().getPk())
			.isEqualTo(episode.getPk());
	}

	/** MTB-139: the columns of mii-pr-mtb-einfache-variante that the logical model lacks. */
	@Test
	void einfacheVarianteHasTheColumnsOfItsProfile() {
		List<String> columns = jdbc.queryForList("SELECT LOWER(COLUMN_NAME) FROM INFORMATION_SCHEMA.COLUMNS "
				+ "WHERE LOWER(TABLE_NAME) = 'mtb_einfache_variante'", String.class);
		assertThat(columns).contains("interpretation", "chromosom", "dna_change", "protein_change", "transcript_id",
				"ref_allele", "alt_allele", "allelic_frequency", "read_depth", "dbsnp_id", "cosmic_id", "dna_region",
				"varianten_id", "bemerkung", "ngs_bericht_pk");
		assertThat(jdbc.queryForList("SELECT LOWER(COLUMN_NAME) FROM INFORMATION_SCHEMA.COLUMNS "
				+ "WHERE LOWER(TABLE_NAME) IN ('mtb_gen_kodierung', 'mtb_positionsbereich')", String.class))
			.contains("einfache_variante_pk", "hgnc_id", "symbol", "ensembl_id", "name_gen", "start", "ende");
	}

}
