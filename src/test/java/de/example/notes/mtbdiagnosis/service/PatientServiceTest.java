package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import de.example.notes.mtbdiagnosis.TestData;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.dto.patient.PatientForm;
import de.example.notes.mtbdiagnosis.dto.patient.PatientNavigation;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;

/** MTB-123: patients as top level, with several episodes. */
@SpringBootTest
class PatientServiceTest {

	@Autowired
	PatientService service;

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

	@BeforeEach
	@AfterEach
	void clean() {
		repository.deleteAll();
		episodeRepository.deleteAll();
		patients.deleteAll();
	}

	@Test
	void patientWithTwoEpisodesAndItsNavigation() {
		Long pk = service.create(new PatientForm(" P-1 "));
		assertThat(service.exists("P-1")).isTrue();
		Long first = episodes.create(new EpisodeForm("P-1", LocalDate.of(2025, 1, 10)));
		Long second = episodes.create(new EpisodeForm("P-1", LocalDate.of(2026, 9, 22)));
		diagnoses.create(TestData.fullPatient("P-1"), TestData.fullDiagnosis("D-1"), new MiiDiagnoseTumorausbreitung(),
				new MiiWhoGradTumorZns(), second);

		assertThat(service.findAll()).singleElement().satisfies(p -> {
			assertThat(p.pk()).isEqualTo(pk);
			assertThat(p.episodes()).isEqualTo(2);
			assertThat(p.diagnoses()).isEqualTo(1);
			assertThat(p.gender()).isNotNull();
		});
		assertThat(service.episodes(pk)).extracting(e -> e.pk()).containsExactly(first, second);
		assertThat(service.get(pk).birthDate()).isNotNull();

		PatientNavigation navigation = episodes.patientNavigation(pk);
		assertThat(navigation.patientId()).isEqualTo("P-1");
		assertThat(navigation.episodes()).extracting(e -> e.pk()).containsExactly(first, second);
		assertThat(navigation.episodes().get(1).diagnoses()).hasSize(1);
		assertThat(episodes.patientNavigation("unknown")).isNull();
	}

	@Test
	void unknownPatientIsNotFound() {
		assertThatThrownBy(() -> service.get(404L)).isInstanceOf(PatientNotFoundException.class);
		assertThatThrownBy(() -> episodes.patientNavigation(404L)).isInstanceOf(PatientNotFoundException.class);
	}
}
