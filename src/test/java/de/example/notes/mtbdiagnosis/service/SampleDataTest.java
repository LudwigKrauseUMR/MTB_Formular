package de.example.notes.mtbdiagnosis.service;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import java.util.List;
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
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;

/** Sample cases in the real (in-memory) database; tests disable the start-up loading, so they load explicitly. */
@SpringBootTest
class SampleDataTest {

	@Autowired
	SampleData samples;

	@Autowired
	EpisodeService episodes;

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
	@Test
	void sampleEpisodesGetExampleDataForEveryPartOnce() {
		samples.loadMissing();
		assertThat(samples.loadMissingEpisodeData()).isEqualTo(SampleData.cases().size());
		assertThat(samples.loadMissingEpisodeData()).as("already filled").isZero();

		assertThat(episodes.findAll()).hasSize(SampleData.cases().size()).allSatisfy(summary -> {
			assertThat(summary.anmeldedatum()).isNotNull();
			assertThat(summary.diagnoses()).isEqualTo(1);
			EpisodeNavigation navigation = episodes.navigation(summary.pk());
			for (EpisodePartType type : EpisodePartType.values()) {
				assertThat(navigation.count(type)).as(summary.patientId() + " " + type).isPositive();
			}
		});
	}

	@Test
	void editedSampleEpisodeIsLeftAlone() {
		samples.loadMissing();
		Long episode = episodes.findAll().get(0).pk();
		episodes.update(episode, new EpisodeForm(null, java.time.LocalDate.of(2020, 1, 1)));

		assertThat(samples.loadMissingEpisodeData()).isEqualTo(SampleData.cases().size() - 1);
		assertThat(episodes.get(episode).getAnmeldedatum()).isEqualTo(java.time.LocalDate.of(2020, 1, 1));
		assertThat(episodes.getParts(episode, EpisodePartType.VORTHERAPIE)).isEmpty();
	}

	/** MTB-125: the sample episodes have valid Einwilligung, ECOG and Probe entries, all in the FHIR export. */
	@Test
	void sampleEpisodesHaveExportableConsentEcogAndProbe() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();

		service.findAll().keySet().forEach(pk -> {
			List<String> profiles = export.toBundle(pk).getEntry().stream()
				.flatMap(e -> e.getResource().getMeta().getProfile().stream())
				.map(p -> p.getValue())
				.toList();
			assertThat(profiles).contains(MiiMtbRelease.CONSENT_GIVEN_PROFILE, MiiMtbRelease.ECOG_PROFILE,
					MiiMtbRelease.SPECIMEN_PROFILE, MiiMtbRelease.TUMORZELLGEHALT_PROFILE,
					MiiMtbRelease.NGS_BERICHT_PROFILE);
		});
		episodes.findAll().forEach(summary -> {
			for (EpisodePartType type : List.of(EpisodePartType.EINWILLIGUNG, EpisodePartType.ECOG, EpisodePartType.PROBE)) {
				assertThat(episodes.getParts(summary.pk(), type)).as(summary.patientId() + " " + type)
					.isNotEmpty()
					.allSatisfy(row -> assertThat(PartValues.isComplete(type, row.getValues())).isTrue());
			}
		});
		assertThat(samples.upgradeExportedExampleParts()).as("nothing outdated").isZero();
	}

	/** MTB-125: MTB-122 sample entries that do not fit the FHIR profiles are replaced; other parts stay. */
	@Test
	void outdatedSampleEntriesAreReplaced() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();
		Long episode = episodes.findAll().get(0).pk();
		episodes.saveParts(episode, EpisodePartType.ECOG,
				List.of(new EpisodePartRow(null, java.util.Map.of("datum", "2026-01-01"))));
		episodes.saveParts(episode, EpisodePartType.PROBE, List.of(new EpisodePartRow(null,
				java.util.Map.of("tumorzellgehaltMethode", "histologic", "tumorzellgehaltWert", "0.7"))));
		List<EpisodePartRow> vortherapie = episodes.getParts(episode, EpisodePartType.VORTHERAPIE);

		assertThat(samples.upgradeExportedExampleParts()).isEqualTo(1);

		assertThat(episodes.getParts(episode, EpisodePartType.ECOG))
			.allSatisfy(row -> assertThat(row.getValues()).containsKey("allgemeinerLeistungszustand"));
		assertThat(episodes.getParts(episode, EpisodePartType.PROBE)).as("0.7 % is a valid percent, kept")
			.hasSize(1);
		assertThat(episodes.getParts(episode, EpisodePartType.VORTHERAPIE)).hasSameSizeAs(vortherapie);
	}

	/** MTB-130: every sample NGS-Bericht has a text for each direct part of the model. */
	@Test
	void everySampleNgsBerichtHasAllTexts() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();

		assertThat(episodes.findAll()).allSatisfy(summary -> assertThat(
				episodes.getParts(summary.pk(), EpisodePartType.NGS_BERICHT)).isNotEmpty()
			.allSatisfy(row -> EpisodePartType.NGS_BERICHT.getFields()
				.forEach(field -> assertThat(row.getValues().get(field.key())).as(summary.patientId() + " " + field.key())
					.isNotBlank())));
		assertThat(samples.completeNgsBerichte()).as("nothing missing").isZero();
	}

	/** MTB-130: samples stored before get the missing texts; an edited NGS-Bericht stays as it is. */
	@Test
	void storedSampleNgsBerichteAreCompletedUnlessEdited() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();
		Long dateOnly = episodes.episodeOfPatient("SAMPLE-GBM-01");
		Long someTexts = episodes.episodeOfPatient("SAMPLE-CRC-01");
		Long edited = episodes.episodeOfPatient("SAMPLE-BC-01");
		saveNgsBericht(dateOnly, java.util.Map.of("erstellungsdatum", "2026-09-30"));
		saveNgsBericht(someTexts, java.util.Map.of("erstellungsdatum", "2026-04-01", "msi", "MSS"));
		saveNgsBericht(edited, java.util.Map.of("erstellungsdatum", "2025-11-28", "tmb", "my own value"));

		assertThat(samples.completeNgsBerichte()).isEqualTo(2);

		assertThat(ngsBericht(dateOnly)).containsEntry("tmb", "3.2 Mut/Mb, niedrig").containsKey("cnv");
		assertThat(ngsBericht(someTexts)).containsEntry("einfacheVariante", "BRAF p.V600E").containsEntry("msi", "MSS");
		assertThat(ngsBericht(edited)).containsEntry("tmb", "my own value");
		assertThat(ngsBericht(edited).get("cnv")).isNull();
		assertThat(samples.completeNgsBerichte()).as("done once").isZero();
	}

	private void saveNgsBericht(Long episode, java.util.Map<String, String> values) {
		episodes.saveParts(episode, EpisodePartType.NGS_BERICHT, List.of(new EpisodePartRow(null, values)));
	}

	private java.util.Map<String, String> ngsBericht(Long episode) {
		List<EpisodePartRow> rows = episodes.getParts(episode, EpisodePartType.NGS_BERICHT);
		assertThat(rows).hasSize(1);
		return rows.get(0).getValues();
	}
}
