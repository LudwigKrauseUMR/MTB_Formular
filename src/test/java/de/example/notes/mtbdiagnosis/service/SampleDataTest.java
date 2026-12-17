package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.hl7.fhir.r4.model.Bundle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;

/** Sample cases in the real (in-memory) database; tests disable the start-up loading, so they load explicitly. */
@SpringBootTest
class SampleDataTest {

	@Autowired
	SampleData samples;

	@Autowired
	MtbDiagnosisService service;

	@Autowired
	MtbFhirExportService export;

	@Autowired
	MtbDiagnosisRepository repository;

	@Autowired
	MtbPatientRepository patients;

	@Autowired
	EpisodeOfCareRepository episodeRepository;

	@BeforeEach
	@AfterEach
	void clean() {
		repository.deleteAll();
		episodeRepository.deleteAll();
		patients.deleteAll();
	}

	@Test
	void startUpLoadingIsOffInTests() {
		samples.run(new DefaultApplicationArguments());

		assertThat(repository.count()).isZero();
	}

	@Test
	void storesEachSampleOnceWithItsPatient() {
		assertThat(samples.loadMissing()).isEqualTo(SampleData.cases().size()).isGreaterThanOrEqualTo(3);
		assertThat(samples.loadMissing()).as("already there").isZero();

		assertThat(repository.count()).isEqualTo(SampleData.cases().size());
		SampleData.cases().forEach(c -> {
			assertThat(c.patient().getId()).startsWith(SampleData.ID_PREFIX);
			assertThat(service.hasPatient(c.patient().getId())).isTrue();
		});
	}

	@Test
	void missingSampleComesBack() {
		samples.loadMissing();
		Long pk = service.findAll().keySet().iterator().next();
		service.delete(pk);

		assertThat(samples.loadMissing()).isEqualTo(1);
		assertThat(repository.count()).isEqualTo(SampleData.cases().size());
	}

	@Test
	void everySampleExportsWithTheMiiPrimaryTumourProfile() {
		samples.loadMissing();

		service.findAll().keySet().forEach(pk -> {
			Bundle bundle = export.toBundle(pk);
			assertThat(bundle.getEntry().get(1).getResource().getMeta().getProfile())
				.extracting(p -> p.getValue())
				.containsExactly(MiiMtbRelease.DIAGNOSE_PRIMAERTUMOR_PROFILE);
		});
	}
}
