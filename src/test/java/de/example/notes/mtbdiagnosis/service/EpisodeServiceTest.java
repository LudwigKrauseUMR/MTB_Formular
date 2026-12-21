package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import de.example.notes.mtbdiagnosis.TestData;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;

/** MTB-122: episodes, their simple part forms and the link of diagnoses to episodes, in the in-memory database. */
@SpringBootTest
class EpisodeServiceTest {

	@Autowired
	EpisodeService episodes;

	@Autowired
	MtbDiagnosisService diagnoses;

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

	@Test
	void createsAnEpisodeAndItsPatient() {
		Long pk = episodes.create(new EpisodeForm(" P-1 ", LocalDate.of(2026, 9, 22)));

		assertThat(episodes.get(pk).getPatientId()).isEqualTo("P-1");
		assertThat(episodes.get(pk).getAnmeldedatum()).isEqualTo(LocalDate.of(2026, 9, 22));
		assertThat(patients.findByPatientId("P-1")).isPresent();
		assertThat(episodes.findAll()).singleElement().satisfies(s -> assertThat(s.patientId()).isEqualTo("P-1"));
	}

	@Test
	void everyPartFieldIsAPropertyOfItsEntityAndSurvivesARoundTrip() {
		Long pk = episodes.create(new EpisodeForm("P-2", null));
		for (EpisodePartType type : EpisodePartType.values()) {
			Map<String, String> values = new java.util.LinkedHashMap<>();
			for (PartField field : type.getFields()) {
				values.put(field.key(), switch (field.kind()) {
					case TEXT -> "Text " + field.key();
					case DATE -> "2026-03-04";
					case DECIMAL -> "12.5";
					case COUNT -> "3";
					case CODE -> "code-" + field.key();
					case BOOLEAN -> "true";
				});
			}
			episodes.saveParts(pk, type, List.of(new EpisodePartRow(null, values)));

			assertThat(episodes.getParts(pk, type)).as(type.name()).singleElement()
				.satisfies(row -> assertThat(row.getValues()).isEqualTo(values));
		}
		EpisodeNavigation navigation = episodes.navigation(pk);
		for (EpisodePartType type : EpisodePartType.values()) {
			assertThat(navigation.count(type)).as(type.name()).isEqualTo(1);
		}
	}

	@Test
	void savePartsUpdatesAddsAndRemovesEntries() {
		Long pk = episodes.create(new EpisodeForm("P-3", null));
		episodes.saveParts(pk, EpisodePartType.ECOG,
				List.of(row(null, "datum", "2026-01-01"), row(null, "datum", "2026-02-01")));
		List<EpisodePartRow> stored = episodes.getParts(pk, EpisodePartType.ECOG);
		Long first = stored.get(0).getPk();

		episodes.saveParts(pk, EpisodePartType.ECOG,
				List.of(row(first, "datum", "2026-01-15"), row(null, "datum", "2026-03-01")));

		List<EpisodePartRow> after = episodes.getParts(pk, EpisodePartType.ECOG);
		assertThat(after).extracting(EpisodePartRow::getPk).hasSize(2).contains(first)
			.doesNotContain(stored.get(1).getPk());
		assertThat(after).extracting(r -> r.getValues().get("datum")).containsExactly("2026-01-15", "2026-03-01");
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM mtb_ecog", Long.class))
			.isEqualTo(2L);
	}

	@Test
	void codesWithoutAListAreStoredAsTheCodeOnly() {
		Long pk = episodes.create(new EpisodeForm("P-4", null));
		episodes.saveParts(pk, EpisodePartType.FOLLOWUP, List.of(row(null, "followUpStatus", " active ")));

		assertThat(jdbc.queryForMap("SELECT follow_up_status_code, follow_up_status_system FROM mtb_followup"))
			.containsEntry("FOLLOW_UP_STATUS_CODE", "active").containsEntry("FOLLOW_UP_STATUS_SYSTEM", null);
	}

	/** MTB-125: a code from a dropdown is stored with its code system and display, as the FHIR profiles need. */
	@Test
	void codesFromAListAreStoredWithSystemAndDisplay() {
		Long pk = episodes.create(new EpisodeForm("P-4", null));
		episodes.saveParts(pk, EpisodePartType.EINWILLIGUNG, List.of(row(null, "status", " 373066001 ")));
		episodes.saveParts(pk, EpisodePartType.ECOG,
				List.of(row(null, "datum", "2026-05-04", "allgemeinerLeistungszustand", "2")));

		assertThat(jdbc.queryForMap("SELECT status_code, status_system, status_display FROM mtb_einwilligung"))
			.containsEntry("STATUS_CODE", "373066001")
			.containsEntry("STATUS_SYSTEM", "http://snomed.info/sct")
			.containsEntry("STATUS_DISPLAY", "Yes");
		assertThat(jdbc.queryForMap("SELECT leistungszustand_code, leistungszustand_system FROM mtb_ecog"))
			.containsEntry("LEISTUNGSZUSTAND_CODE", "2")
			.containsEntry("LEISTUNGSZUSTAND_SYSTEM",
					"https://www.medizininformatik-initiative.de/fhir/ext/modul-onko/CodeSystem/mii-cs-onko-allgemeiner-leistungszustand-ecog");
		assertThat(episodes.getParts(pk, EpisodePartType.ECOG).get(0).getValues())
			.containsEntry("allgemeinerLeistungszustand", "2");
	}

	@Test
	void newDiagnosisGoesToTheRequestedEpisodeOfItsPatient() {
		Long first = episodes.create(new EpisodeForm("P-5", null));
		Long second = episodes.create(new EpisodeForm("P-5", null));
		Long other = episodes.create(new EpisodeForm("P-6", null));

		Long inSecond = create("P-5", second);
		Long notOther = create("P-5", other);
		Long noRequest = create("P-5", null);

		assertThat(episodes.navigationForDiagnosis(inSecond).pk()).isEqualTo(second);
		assertThat(episodes.navigationForDiagnosis(notOther).pk()).as("other patient's episode").isEqualTo(first);
		assertThat(episodes.navigationForDiagnosis(noRequest).pk()).isEqualTo(first);
		assertThat(episodes.navigation(second).diagnoses()).extracting(EpisodeNavigation.DiagnosisLink::pk)
			.containsExactly(inSecond);
	}

	@Test
	void diagnosisWithoutEpisodeGetsOneAndChangingThePatientMovesIt() {
		Long pk = create("P-7", null);
		Long episode = episodes.navigationForDiagnosis(pk).pk();
		assertThat(episodes.get(episode).getPatientId()).isEqualTo("P-7");

		diagnoses.update(pk, TestData.fullPatient("P-8"), diagnoses.get(pk), diagnoses.getTumorausbreitung(pk),
				diagnoses.getWhoGradZns(pk));

		assertThat(episodes.get(episodes.navigationForDiagnosis(pk).pk()).getPatientId()).isEqualTo("P-8");
		assertThat(episodeRepository.findById(episode)).as("empty episode of the old patient").isEmpty();
		assertThat(patients.findByPatientId("P-7")).isEmpty();
	}

	@Test
	void deletingTheLastDiagnosisKeepsAnEpisodeWithData() {
		Long episode = episodes.create(new EpisodeForm("P-9", LocalDate.of(2026, 1, 2)));
		Long pk = create("P-9", episode);

		diagnoses.delete(pk);

		assertThat(episodeRepository.findById(episode)).isPresent();
		assertThat(patients.findByPatientId("P-9")).isPresent();
	}

	@Test
	void diagnosesStoredBeforeAreLinkedToOneEpisodePerPatient() {
		Long a = create("P-10", null);
		Long b = create("P-10", null);
		Long c = create("P-11", null);
		jdbc.update("UPDATE mtb_diagnosis SET episode_of_care_pk = NULL");
		episodeRepository.deleteAll();

		assertThat(episodes.linkDiagnosesWithoutEpisode()).isEqualTo(3);
		assertThat(episodes.linkDiagnosesWithoutEpisode()).as("nothing left").isZero();

		assertThat(episodes.navigationForDiagnosis(a).pk()).isEqualTo(episodes.navigationForDiagnosis(b).pk());
		assertThat(episodes.navigationForDiagnosis(c).patientId()).isEqualTo("P-11");
		assertThat(episodeRepository.count()).isEqualTo(2);
	}

	@Test
	void unknownEpisodeIsNotFound() {
		assertThatThrownBy(() -> episodes.get(404L)).isInstanceOf(EpisodeNotFoundException.class);
		assertThatThrownBy(() -> episodes.getParts(404L, EpisodePartType.ECOG)).isInstanceOf(EpisodeNotFoundException.class);
	}

	private Long create(String patientId, Long episode) {
		return diagnoses.create(TestData.fullPatient(patientId), TestData.fullDiagnosis("x"),
				new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns(), episode);
	}

	private static EpisodePartRow row(Long pk, String key, String value) {
		return new EpisodePartRow(pk, Map.of(key, value));
	}

	private static EpisodePartRow row(Long pk, String key, String value, String key2, String value2) {
		return new EpisodePartRow(pk, Map.of(key, value, key2, value2));
	}
}
