package de.example.notes.mtbdiagnosis.service;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

import org.hl7.fhir.r4.model.Bundle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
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
	NgsBerichtService ngsBerichte;

	@Autowired
	org.springframework.jdbc.core.JdbcTemplate jdbc;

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

	@Tag("fhir")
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
	@Tag("fhir")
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

	/** MTB-130/MTB-131: every sample NGS-Bericht has all its texts and an entry for every structured part. */
	@Test
	void everySampleNgsBerichtIsComplete() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();

		assertThat(episodes.findAll()).allSatisfy(summary -> {
			assertThat(episodes.getParts(summary.pk(), EpisodePartType.NGS_BERICHT)).isNotEmpty()
				.allSatisfy(row -> assertThat(row.getValues().values()).as(summary.patientId()).doesNotContainNull());
			assertThat(ngsBerichte.getAll(summary.pk())).allSatisfy(bericht -> bericht.parts().forEach((type, rows) ->
				assertThat(rows).as(summary.patientId() + " " + type).isNotEmpty()
					.allSatisfy(row -> assertThat(PartValues.isComplete(type, row.getValues())).isTrue())));
		});
		assertThat(samples.completeNgsBerichte()).as("nothing missing").isZero();
	}

	/** MTB-137: every sample NGS-Bericht has one entry of each structured part, with every field filled. */
	@Test
	void everySampleNgsBerichtHasExampleDataInEveryFieldOfEveryPart() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();

		List<String> gaps = new java.util.ArrayList<>();
		for (var summary : episodes.findAll()) {
			for (var bericht : ngsBerichte.getAll(summary.pk())) {
				for (NgsPartType type : NgsPartType.values()) {
					List<EpisodePartRow> rows = bericht.parts().getOrDefault(type, List.of());
					if (rows.isEmpty()) {
						gaps.add(summary.patientId() + " " + bericht.erstellungsdatum() + " " + type + ": no entry");
					}
					for (EpisodePartRow row : rows) {
						List<String> empty = type.getFields().stream().map(field -> field.key())
							.filter(key -> row.getValues().get(key) == null || row.getValues().get(key).isBlank())
							.toList();
						if (!empty.isEmpty()) {
							gaps.add(summary.patientId() + " " + bericht.erstellungsdatum() + " " + type + ": " + empty);
						}
					}
				}
			}
		}
		assertThat(gaps).isEmpty();
	}

	/**
	 * MTB-138: every form of every sample has at least one entry with every field filled: patient, diagnosis sections
	 * (staging only outside the CNS, WHO grade ZNS only for the CNS tumor) and every tumor-board part.
	 */
	@Test
	void everySampleFillsEveryForm() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();

		List<String> gaps = new java.util.ArrayList<>();
		for (var entry : service.findAll().entrySet()) {
			var d = entry.getValue();
			String id = d.getPatient().getId();
			boolean cns = d.getCode().getCode().startsWith("C71");
			check(gaps, id + " type", d.getType() != null && !d.getType().getHistory().isEmpty());
			check(gaps, id + " grading", d.getGrading() != null && !d.getGrading().getHistory().isEmpty());
			check(gaps, id + " germline", d.getGermlineCodes() != null && !d.getGermlineCodes().isEmpty());
			check(gaps, id + " histology", d.getHistology() != null && !d.getHistology().isEmpty());
			check(gaps, id + " notes", d.getNotes() != null && !d.getNotes().isEmpty());
			check(gaps, id + " guideline status", d.getGuidelineTreatmentStatus() != null);
			if (!cns) {
				check(gaps, id + " staging", d.getStaging() != null && !d.getStaging().getHistory().isEmpty()
						&& d.getStaging().getHistory().stream().allMatch(s -> s.getOtherClassifications() != null
								&& !s.getOtherClassifications().isEmpty()));
			}
			check(gaps, id + " WHO grade ZNS", cns == !isBlank(service.getWhoGradZns(entry.getKey()).getGrad()));
			var ausbreitung = service.getTumorausbreitung(entry.getKey());
			check(gaps, id + " Tumorausbreitung", ausbreitung.getErstdiagnose().isComplete()
					&& ausbreitung.getMolekularesTumorboard().isComplete());
			var patient = service.getPatient(id);
			check(gaps, id + " insurance", patient.getHealthInsurance().getReference() != null);
			Long episode = episodes.episodeOfPatient(id);
			for (EpisodePartType type : EpisodePartType.values()) {
				List<EpisodePartRow> rows = episodes.getParts(episode, type);
				check(gaps, id + " " + type, !rows.isEmpty());
				rows.forEach(row -> type.getFields().stream()
					.filter(field -> !List.of("systemischeTherapie", "grundNichtUmsetzung").contains(field.key()))
					.forEach(field -> check(gaps, id + " " + type + "." + field.key(),
							!isBlank(row.getValues().get(field.key())))));
				if (type == EpisodePartType.FOLLOWUP) {
					rows.forEach(row -> check(gaps, id + " FOLLOWUP: therapy or reason, exactly one",
							isBlank(row.getValues().get("systemischeTherapie"))
									!= isBlank(row.getValues().get("grundNichtUmsetzung"))));
				}
			}
		}
		assertThat(gaps).isEmpty();
	}

	/** MTB-138: stored samples get the examples of empty sections and lists; sections with other values stay. */
	@Test
	void storedSamplesGetTheExamplesOfEmptySections() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();
		var entry = service.findAll().entrySet().stream()
			.filter(e -> "SAMPLE-NSCLC-01".equals(e.getValue().getPatient().getId())).findFirst().orElseThrow();
		Long pk = entry.getKey();
		var d = entry.getValue();
		d.setGermlineCodes(new java.util.LinkedHashSet<>());
		d.getStaging().getHistory().forEach(s -> s.setOtherClassifications(new java.util.ArrayList<>()));
		d.setNotes(new java.util.ArrayList<>(List.of("my own note")));
		service.update(pk, service.getPatient("SAMPLE-NSCLC-01"), d, service.getTumorausbreitung(pk),
				service.getWhoGradZns(pk));
		Long episode = episodes.episodeOfPatient("SAMPLE-NSCLC-01");
		episodes.saveParts(episode, EpisodePartType.ECOG, List.of());
		var therapy = episodes.getParts(episode, EpisodePartType.VORTHERAPIE).get(0);
		therapy.getValues().put("enddatum", null);
		episodes.saveParts(episode, EpisodePartType.VORTHERAPIE, List.of(therapy));
		var followup = episodes.getParts(episode, EpisodePartType.FOLLOWUP).get(0);
		followup.getValues().put("followUpStatus", "my-own-status");
		episodes.saveParts(episode, EpisodePartType.FOLLOWUP, List.of(followup));

		assertThat(samples.completeSampleDiagnoses()).isEqualTo(1);
		assertThat(samples.completeEpisodeParts()).isEqualTo(2);

		var completed = service.get(pk);
		assertThat(completed.getGermlineCodes()).extracting(c -> c.getCode()).containsExactly("Z80.1");
		assertThat(completed.getStaging().getHistory()).extracting(s -> s.getOtherClassifications().get(0).getCode())
			.containsExactly("IIIA", "IVA");
		assertThat(completed.getNotes()).as("kept").containsExactly("my own note");
		assertThat(episodes.getParts(episode, EpisodePartType.ECOG)).isNotEmpty();
		assertThat(episodes.getParts(episode, EpisodePartType.VORTHERAPIE).get(0).getValues())
			.containsEntry("enddatum", "2026-03-30");
		assertThat(episodes.getParts(episode, EpisodePartType.FOLLOWUP).get(0).getValues())
			.as("kept").containsEntry("followUpStatus", "my-own-status");
		assertThat(samples.completeSampleDiagnoses()).as("done once").isZero();
		assertThat(samples.completeEpisodeParts()).as("done once").isZero();
	}

	/** MTB-138: NGS parts that only hold a remark of an earlier example version get the current example. */
	@Test
	void earlierExampleRemarksAreReplacedByTheCurrentExample() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();
		Long episode = episodes.episodeOfPatient("SAMPLE-GBM-01");
		Long bericht = ngsBerichte.getAll(episode).get(0).pk();
		ngsBerichte.saveParts(episode, bericht, NgsPartType.COPY_NUMBER_VARIANTE,
				List.of(new EpisodePartRow(null, new java.util.HashMap<>(java.util.Map.of("bemerkung",
						"EGFR-Amplifikation; CDKN2A/B-Deletion")))));
		ngsBerichte.saveParts(episode, bericht, NgsPartType.SEQUENZIERKIT, List.of());
		var metadaten = ngsBerichte.getAll(episode).get(0).parts().get(NgsPartType.NGS_METADATEN).get(0);
		ngsBerichte.saveParts(episode, bericht, NgsPartType.NGS_METADATEN, List.of(new EpisodePartRow(metadaten.getPk(),
				new java.util.HashMap<>(java.util.Map.of("bemerkung", metadaten.getValues().get("bemerkung"))))));
		ngsBerichte.saveParts(episode, bericht, NgsPartType.SEQUENZIERGERAET, List.of(new EpisodePartRow(null,
				new java.util.HashMap<>(java.util.Map.of("modell", "Mein Gerät")))));

		assertThat(samples.completeNgsBerichte()).isEqualTo(1);

		var parts = ngsBerichte.getAll(episode).get(0).parts();
		assertThat(parts.get(NgsPartType.COPY_NUMBER_VARIANTE)).hasSize(2)
			.allSatisfy(row -> assertThat(row.getValues().get("chromosom")).isNotBlank());
		assertThat(parts.get(NgsPartType.SEQUENZIERKIT)).hasSize(1);
		assertThat(parts.get(NgsPartType.NGS_METADATEN).get(0).getValues().get("referenzgenom")).isNotBlank();
		assertThat(parts.get(NgsPartType.SEQUENZIERGERAET)).as("own sequencer kept, also when NGS_Metadaten is completed")
			.singleElement().satisfies(row -> assertThat(row.getValues()).containsEntry("modell", "Mein Gerät"));
		assertThat(samples.completeNgsBerichte()).as("done once").isZero();
	}

	private static void check(List<String> gaps, String what, boolean ok) {
		if (!ok) {
			gaps.add(what);
		}
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	/** MTB-130/MTB-131: samples stored before are completed; MTB-138: edited parts of an NGS-Bericht stay as they are. */
	@Test
	void storedSampleNgsBerichteAreCompletedUnlessEdited() {
		samples.loadMissing();
		samples.loadMissingEpisodeData();
		Long dateOnly = episodes.episodeOfPatient("SAMPLE-GBM-01");
		Long texts = episodes.episodeOfPatient("SAMPLE-CRC-01");
		Long edited = episodes.episodeOfPatient("SAMPLE-BC-01");
		saveNgsBericht(dateOnly, java.util.Map.of("erstellungsdatum", "2026-09-30"));
		saveNgsBericht(texts, java.util.Map.of("erstellungsdatum", "2026-04-01"));
		saveNgsBericht(edited, java.util.Map.of("erstellungsdatum", "2025-11-28"));
		jdbc.update("UPDATE mtb_ngs_bericht SET tmb = '4.4 Mut/Mb, niedrig' WHERE episode_of_care_pk = ?", texts);
		jdbc.update("UPDATE mtb_ngs_bericht SET tmb = 'my own value' WHERE episode_of_care_pk = ?", edited);
		ngsBerichte.moveTextsToParts();

		assertThat(samples.completeNgsBerichte()).as("MTB-138: also the edited one, part by part").isEqualTo(3);

		assertThat(part(dateOnly, NgsPartType.EINFACHE_VARIANTE)).containsEntry("dnaChange", "NM_198253.3:c.-124C>T");
		assertThat(part(dateOnly, NgsPartType.TMB)).containsEntry("wert", "3.2");
		assertThat(part(texts, NgsPartType.TMB)).containsEntry("wert", "4.4").containsEntry("bemerkung", "4.4 Mut/Mb, niedrig");
		assertThat(part(texts, NgsPartType.MSI)).containsEntry("interpretation", "LA14122-8");
		assertThat(part(edited, NgsPartType.TMB)).containsEntry("bemerkung", "my own value").containsEntry("wert", null);
		// MTB-138: the edited TMB stays; the empty MSI (MTB-139: and Einfache_Variante) get the example.
		assertThat(part(edited, NgsPartType.EINFACHE_VARIANTE)).as("MTB-139").containsEntry("genSymbol", "PIK3CA");
		assertThat(part(edited, NgsPartType.MSI)).containsEntry("interpretation", "LA14122-8");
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

	private java.util.Map<String, String> part(Long episode, NgsPartType type) {
		return ngsBerichte.getAll(episode).get(0).parts().get(type).get(0).getValues();
	}
}
