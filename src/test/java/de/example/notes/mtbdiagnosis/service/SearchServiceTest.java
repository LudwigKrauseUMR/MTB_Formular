package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import de.example.notes.mtbdiagnosis.TestData;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;
import de.example.notes.mtbdiagnosis.dto.search.SearchField;
import de.example.notes.mtbdiagnosis.dto.search.SearchHit;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;

/** MTB-123: search over every stored field, in the in-memory database. */
@SpringBootTest
class SearchServiceTest {

	@Autowired
	SearchService search;

	@Autowired
	MtbDiagnosisService diagnoses;

	@Autowired
	EpisodeService episodes;

	@Autowired
	SampleData samples;

	@Autowired
	MtbDiagnosisRepository repository;

	@Autowired
	EpisodeOfCareRepository episodeRepository;

	@Autowired
	MtbPatientRepository patients;

	@BeforeEach
	@AfterEach
	void clean() {
		repository.deleteAll();
		episodeRepository.deleteAll();
		patients.deleteAll();
	}

	@Test
	void everyFieldOfAFullyFilledPatientIsFoundAndOffered() {
		SampleData.SampleCase gbm = SampleData.cases().get(0);
		// The shared full patient is alive; a date of death is set here so that every field holds a value.
		var patient = TestData.fullPatient("P-ALL").dateOfDeath(TestData.date(2026, 11, 30));
		Long diagnosis = diagnoses.create(patient, TestData.fullDiagnosis("D-ALL"),
				gbm.tumorausbreitung(), gbm.whoGradZns());
		Long episode = episodes.navigationForDiagnosis(diagnosis).pk();
		episodes.update(episode, new EpisodeForm("P-ALL", java.time.LocalDate.of(2026, 9, 22)));
		for (EpisodePartType type : EpisodePartType.values()) {
			Map<String, String> values = new LinkedHashMap<>();
			for (PartField field : type.getFields()) {
				values.put(field.key(), switch (field.kind()) {
					case DATE -> "2026-03-04";
					case DECIMAL -> "12.5";
					case COUNT -> "3";
					default -> "x-" + field.key();
				});
			}
			episodes.saveParts(episode, type, List.of(new EpisodePartRow(null, values)));
		}

		List<SearchField> fields = search.fields();
		assertThat(fields).extracting(SearchField::key).doesNotHaveDuplicates();
		assertThat(fields).extracting(SearchField::group).contains("Patient", "Molekulares Tumorboard", "Diagnosis", "Vortherapie",
				"Follow-up");
		Set<String> found = search.search(null, "").hits().stream().map(SearchHit::field).collect(Collectors.toSet());
		List<String> missing = fields.stream()
			.filter(f -> search.search(f.key(), "").hits().isEmpty())
			.map(SearchField::key)
			.toList();
		assertThat(missing).as("fields without a value although every field was filled").isEmpty();
		assertThat(found).isNotEmpty();
	}

	@Test
	void findsSampleValuesInTheirField() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();

		assertThat(search.search("diagnosis.code", "c71").hits()).singleElement().satisfies(hit -> {
			assertThat(hit.patientId()).isEqualTo("SAMPLE-GBM-01");
			assertThat(hit.link()).startsWith("/mtb-diagnoses/");
			assertThat(hit.location()).isEqualTo("Diagnosis C71.1");
		});
		assertThat(search.search("vortherapie.wirkstoffe", "TEMOZOLOMID").hits()).singleElement()
			.satisfies(hit -> {
				assertThat(hit.location()).isEqualTo("Molekulares Tumorboard 22.09.2026 › Vortherapie 1");
				assertThat(hit.field()).isEqualTo("Vortherapie: Wirkstoffe");
				assertThat(hit.link()).matches("/episodes/\\d+/parts/vortherapie");
			});
		assertThat(search.search("diagnosis.code", "temozolomid").hits()).as("other field").isEmpty();
	}

	@Test
	void allFieldsDatesInBothFormsAndCodedValuesByWordStart() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();

		assertThat(search.search(null, "Temozolomid").hits()).extracting(SearchHit::patientId).contains("SAMPLE-GBM-01");
		String birth = search.search("patient.birthDate", "").hits().stream()
			.filter(h -> h.patientId().equals("SAMPLE-GBM-01")).findFirst().orElseThrow().value();
		String iso = birth.substring(6) + "-" + birth.substring(3, 5) + "-" + birth.substring(0, 2);
		assertThat(search.search("patient.birthDate", birth).hits()).extracting(SearchHit::patientId)
			.contains("SAMPLE-GBM-01");
		assertThat(search.search("patient.birthDate", iso).hits()).extracting(SearchHit::patientId)
			.contains("SAMPLE-GBM-01");

		List<SearchHit> male = search.search("patient.gender", "male").hits();
		List<SearchHit> female = search.search("patient.gender", "female").hits();
		assertThat(male).allSatisfy(h -> assertThat(h.value()).startsWith("Male"));
		assertThat(female).allSatisfy(h -> assertThat(h.value()).startsWith("Female"));
		assertThat(male.size() + female.size()).isEqualTo(search.search("patient.gender", "").hits().size());
	}

	@Test
	void patientWithSeveralEpisodesIsSearchedInEach() {
		Long first = episodes.create(new EpisodeForm("P-2", java.time.LocalDate.of(2025, 1, 10)));
		Long second = episodes.create(new EpisodeForm("P-2", java.time.LocalDate.of(2026, 2, 3)));
		episodes.saveParts(first, EpisodePartType.ECOG, List.of(new EpisodePartRow(null, Map.of("datum", "2025-01-11"))));
		episodes.saveParts(second, EpisodePartType.ECOG, List.of(new EpisodePartRow(null, Map.of("datum", "2026-02-04"))));

		assertThat(search.search("ecog.datum", "").hits()).extracting(SearchHit::location)
			.containsExactly("Molekulares Tumorboard 10.01.2025 › ECOG 1", "Molekulares Tumorboard 03.02.2026 › ECOG 1");
		assertThat(search.search("episode.anmeldedatum", "2026").hits()).extracting(SearchHit::link)
			.containsExactly("/episodes/" + second);
	}
}
