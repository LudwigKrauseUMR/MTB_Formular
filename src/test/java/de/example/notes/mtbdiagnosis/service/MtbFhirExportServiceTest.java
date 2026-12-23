package de.example.notes.mtbdiagnosis.service;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import org.hl7.fhir.r4.model.Specimen;
import java.util.Map;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Observation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import ca.uhn.fhir.context.FhirContext;
import de.example.notes.mtbdiagnosis.TestData;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungWert;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungZeitpunkt;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradZnsWert;

/** Export from the real H2 database; the XML is parsed back with HAPI FHIR. */
@Tag("fhir")
@SpringBootTest
class MtbFhirExportServiceTest {

	@Autowired
	MtbFhirExportService export;

	@Autowired
	MtbDiagnosisService service;

	@Autowired
	FhirContext fhirContext;

	@Autowired
	MtbDiagnosisRepository repository;

	@Autowired
	MtbPatientRepository patients;

	@Autowired
	EpisodeOfCareRepository episodeRepository;

	@Autowired
	EpisodeService episodes;

	@Autowired
	NgsBerichtService ngsBerichte;

	@BeforeEach
	void clean() {
		repository.deleteAll();
		episodeRepository.deleteAll();
		patients.deleteAll();
	}

	@Test
	void exportsPatientAndDiagnosisAsCollectionBundle() {
		Long pk = service.create(TestData.fullPatient("P-1"), TestData.fullDiagnosis("ignored"),
				new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());
		String diagnosisId = service.get(pk).getId();

		FhirXmlExport result = export.exportXml(pk);

		assertThat(result.fileName()).isEqualTo("MTB-diagnosis-" + diagnosisId + ".xml");
		String xml = new String(result.content(), StandardCharsets.UTF_8);
		assertThat(xml).startsWith("<Bundle xmlns=\"http://hl7.org/fhir\">");

		Bundle bundle = fhirContext.newXmlParser().parseResource(Bundle.class, xml);
		assertThat(bundle.getType()).isEqualTo(Bundle.BundleType.COLLECTION);
		assertThat(bundle.getEntry()).hasSize(2);
		Patient patient = (Patient) bundle.getEntry().get(0).getResource();
		Condition condition = (Condition) bundle.getEntry().get(1).getResource();
		// HAPI gives resources parsed from a Bundle their entry's fullUrl as id.
		assertThat(patient.getIdElement().getValue()).isEqualTo(bundle.getEntry().get(0).getFullUrl());
		assertThat(xml).as("resource id matches the urn:uuid fullUrl")
			.contains("<id value=\"" + bundle.getEntry().get(0).getFullUrl().substring("urn:uuid:".length()) + "\"");
		assertThat(bundle.getEntry().get(1).getFullUrl()).isEqualTo("urn:uuid:" + diagnosisId);
		assertThat(patient.getIdentifierFirstRep().getValue()).isEqualTo("P-1");
		assertThat(patient.getBirthDateElement().getValueAsString()).isEqualTo("1960-05-17");
		assertThat(condition.getSubject().getReference()).isEqualTo(bundle.getEntry().get(0).getFullUrl());
		assertThat(condition.getCode().getCodingFirstRep().getCode()).isEqualTo("C34.1");
		assertThat(condition.getRecordedDateElement().getValueAsString()).isEqualTo("2026-03-01");
	}

	@Test
	void diagnosisWithoutStoredPatientDataStillExports() {
		Long pk = service.create(new dev.pcvolkmer.mv64e.model.Patient().id("P-2"), new dev.pcvolkmer.mv64e.model.MtbDiagnosis(),
				new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());

		Bundle bundle = export.toBundle(pk);

		Patient patient = (Patient) bundle.getEntry().get(0).getResource();
		assertThat(patient.getIdentifierFirstRep().getValue()).isEqualTo("P-2");
		assertThat(((Condition) bundle.getEntry().get(1).getResource()).hasCode()).isFalse();
	}

	@Test
	void claimsMiiProfilesForPatientAndPrimaryTumour() {
		Long pk = service.create(TestData.fullPatient("P-5"), TestData.fullDiagnosis("x"), new MiiDiagnoseTumorausbreitung(),
				new MiiWhoGradTumorZns(MiiWhoGradZnsWert.GRADE_III));

		Bundle bundle = export.toBundle(pk);

		assertThat(bundle.getEntry()).extracting(e -> e.getResource().getMeta().getProfile().get(0).getValue())
			.containsExactly(MtbFhirMapper.PATIENT_PROFILE, MiiMtbRelease.DIAGNOSE_PRIMAERTUMOR_PROFILE,
					MiiMtbRelease.WHO_GRAD_ZNS_PROFILE);
	}

	@Test
	void unknownDiagnosisIsNotFound() {
		assertThatThrownBy(() -> export.exportXml(-1L)).isInstanceOf(MtbDiagnosisNotFoundException.class);
	}

	@Test
	void exportsTumorausbreitungAsObservationsReferencedFromConditionStage() {
		MiiDiagnoseTumorausbreitung given = new MiiDiagnoseTumorausbreitung(
				new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, java.time.LocalDate.of(2025, 6, 1),
						MiiTumorausbreitungWert.LOCAL_TUMOR_SPREAD),
				new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD));
		Long pk = service.create(TestData.fullPatient("P-3"), TestData.fullDiagnosis("x"), given, new MiiWhoGradTumorZns());

		String xml = new String(export.exportXml(pk).content(), StandardCharsets.UTF_8);
		Bundle bundle = fhirContext.newXmlParser().parseResource(Bundle.class, xml);

		assertThat(bundle.getEntry()).as("patient, condition, one observation (MTB time point is empty)").hasSize(3);
		Condition condition = (Condition) bundle.getEntry().get(1).getResource();
		Observation observation = (Observation) bundle.getEntry().get(2).getResource();
		String observationUrl = bundle.getEntry().get(2).getFullUrl();
		assertThat(condition.getStage()).filteredOn(s -> "C19251".equals(s.getType().getCodingFirstRep().getCode()))
			.singleElement()
			.satisfies(s -> assertThat(s.getAssessmentFirstRep().getReference()).isEqualTo(observationUrl));
		assertThat(observation.getSubject().getReference()).isEqualTo(bundle.getEntry().get(0).getFullUrl());
		assertThat(observation.getCategoryFirstRep().getCodingFirstRep().getCode()).isEqualTo("473302008");
		assertThat(observation.getValueCodeableConcept().getCodingFirstRep().getCode()).isEqualTo("255127006");
		assertThat(observation.getEffectiveDateTimeType().getValueAsString()).isEqualTo("2025-06-01");
	}

	@Test
	void exportsWhoGradZnsAsObservationReferencedFromConditionStage() {
		Long pk = service.create(TestData.fullPatient("P-4"), TestData.fullDiagnosis("x"), new MiiDiagnoseTumorausbreitung(),
				new MiiWhoGradTumorZns(MiiWhoGradZnsWert.GRADE_III));

		String xml = new String(export.exportXml(pk).content(), StandardCharsets.UTF_8);
		Bundle bundle = fhirContext.newXmlParser().parseResource(Bundle.class, xml);

		assertThat(bundle.getEntry()).as("patient, condition, WHO grade observation").hasSize(3);
		Condition condition = (Condition) bundle.getEntry().get(1).getResource();
		Observation observation = (Observation) bundle.getEntry().get(2).getResource();
		String observationUrl = bundle.getEntry().get(2).getFullUrl();
		assertThat(condition.getStage()).filteredOn(s -> "396920006".equals(s.getType().getCodingFirstRep().getCode()))
			.singleElement()
			.satisfies(s -> assertThat(s.getAssessmentFirstRep().getReference()).isEqualTo(observationUrl));
		assertThat(observation.getCode().getCodingFirstRep().getCode()).isEqualTo("396921005");
		assertThat(observation.getValueCodeableConcept().getCodingFirstRep().getCode()).isEqualTo("396924002");
		assertThat(observation.getSubject().getReference()).isEqualTo(bundle.getEntry().get(0).getFullUrl());
	}

	/** MTB-125: the episode's Einwilligung, ECOG and Probe entries are exported with their MII profiles. */
	@Test
	void exportsTheEpisodesConsentEcogAndProbe() {
		Long pk = service.create(TestData.fullPatient("P-9"), TestData.fullDiagnosis("x"),
				new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());
		Long episode = episodes.episodeOfPatient("P-9");
		episodes.saveParts(episode, EpisodePartType.EINWILLIGUNG,
				List.of(new EpisodePartRow(null, Map.of("status", "373066001"))));
		episodes.saveParts(episode, EpisodePartType.ECOG,
				List.of(new EpisodePartRow(null, Map.of("datum", "2026-05-04", "allgemeinerLeistungszustand", "1"))));
		episodes.saveParts(episode, EpisodePartType.PROBE, List.of(
				new EpisodePartRow(null, Map.of("tumorzellgehaltMethode", "histologic", "tumorzellgehaltWert", "70")),
				new EpisodePartRow(null, Map.of())));

		String xml = new String(export.exportXml(pk).content(), StandardCharsets.UTF_8);
		Bundle bundle = fhirContext.newXmlParser().parseResource(Bundle.class, xml);
		String patientUrl = bundle.getEntry().get(0).getFullUrl();

		Observation consent = resource(bundle, MiiMtbRelease.CONSENT_GIVEN_PROFILE, Observation.class);
		assertThat(consent.getStatus()).isEqualTo(Observation.ObservationStatus.FINAL);
		assertThat(consent.getCode().getCodingFirstRep().getSystem()).isEqualTo("http://loinc.org");
		assertThat(consent.getCode().getCodingFirstRep().getCode()).isEqualTo("105511-0");
		assertThat(consent.getValueCodeableConcept().getCoding()).singleElement()
			.satisfies(c -> assertThat(c.getSystem() + "|" + c.getCode()).isEqualTo("http://snomed.info/sct|373066001"));
		assertThat(consent.getSubject().getReference()).isEqualTo(patientUrl);

		Observation ecog = resource(bundle, MiiMtbRelease.ECOG_PROFILE, Observation.class);
		assertThat(ecog.getCode().getCoding()).extracting(c -> c.getCode()).containsExactly("423740007", "89262-0");
		assertThat(ecog.getValueCodeableConcept().getCodingFirstRep().getSystem()).isEqualTo(MiiMtbRelease.ECOG_CODE_SYSTEM);
		assertThat(ecog.getValueCodeableConcept().getCodingFirstRep().getCode()).isEqualTo("1");
		assertThat(ecog.getEffectiveDateTimeType().getValueAsString()).isEqualTo("2026-05-04");

		List<Specimen> specimens = bundle.getEntry().stream().map(e -> e.getResource())
			.filter(Specimen.class::isInstance).map(Specimen.class::cast).toList();
		assertThat(specimens).as("one per Probe, also without Tumorzellgehalt").hasSize(2)
			.allSatisfy(s -> assertThat(s.getSubject().getReference()).isEqualTo(patientUrl));
		Observation tzg = resource(bundle, MiiMtbRelease.TUMORZELLGEHALT_PROFILE, Observation.class);
		assertThat(tzg.getValueQuantity().getValue()).isEqualByComparingTo("70");
		assertThat(tzg.getValueQuantity().getSystem() + "|" + tzg.getValueQuantity().getCode())
			.isEqualTo("http://unitsofmeasure.org|%");
		assertThat(tzg.getMethod().getCodingFirstRep().getCode()).isEqualTo("histologic");
		assertThat(tzg.getCode().getCodingFirstRep().getCode()).isEqualTo("93356-4");
		assertThat(tzg.getCategoryFirstRep().getCodingFirstRep().getCode()).isEqualTo("laboratory");
		assertThat(tzg.getSpecimen().getReference()).isIn(bundle.getEntry().stream().map(e -> e.getFullUrl()).toList());

		assertThat(export.toBundle(pk).getEntry()).as("stable ids").extracting(e -> e.getFullUrl())
			.isEqualTo(bundle.getEntry().stream().map(e -> e.getFullUrl()).toList());
	}

	/** MTB-129: the NGS-Berichte of the episode are in the diagnosis and the Tumorboard export, with stable ids. */
	@Test
	void exportsTheEpisodesNgsBerichte() {
		Long pk = service.create(TestData.fullPatient("P-129"), TestData.fullDiagnosis("x"),
				new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());
		Long episode = episodes.episodeOfPatient("P-129");
		episodes.saveParts(episode, EpisodePartType.NGS_BERICHT, List.of(
				new EpisodePartRow(null, Map.of("erstellungsdatum", "2026-05-20")),
				new EpisodePartRow(null, Map.of("erstellungsdatum", "2026-05-21"))));
		ngsBerichte.saveParts(episode, ngsBerichte.getAll(episode).get(0).pk(), NgsPartType.TMB,
				List.of(new EpisodePartRow(null, Map.of("wert", "5.1", "interpretation", "L"))));
		// MTB-139: a text-only Einfache_Variante (before: the simple text of the report) is a note of the results.
		ngsBerichte.saveParts(episode, ngsBerichte.getAll(episode).get(1).pk(), NgsPartType.EINFACHE_VARIANTE,
				List.of(new EpisodePartRow(null, Map.of("bemerkung", "keine"))));

		Bundle bundle = fhirContext.newXmlParser()
			.parseResource(Bundle.class, new String(export.exportEpisodeXml(episode).content(), StandardCharsets.UTF_8));

		assertThat(bundle.getEntry()).extracting(e -> e.getResource().fhirType())
			.containsExactly("Patient", "Condition", "DiagnosticReport", "Observation", "Observation",
					"DiagnosticReport", "Observation");
		List<String> urls = bundle.getEntry().stream().map(e -> e.getFullUrl()).toList();
		assertThat(urls).doesNotHaveDuplicates()
			.isEqualTo(export.toBundle(pk).getEntry().stream().map(e -> e.getFullUrl()).toList());
		var report = resource(bundle, MiiMtbRelease.NGS_BERICHT_PROFILE, org.hl7.fhir.r4.model.DiagnosticReport.class);
		assertThat(report.getSubject().getReference()).isEqualTo(urls.get(0));
		assertThat(report.getResult()).extracting(r -> r.getReference()).containsExactly(urls.get(3));
	}

	private static <T> T resource(Bundle bundle, String profile, Class<T> type) {
		return bundle.getEntry().stream().map(e -> e.getResource())
			.filter(r -> r.getMeta().hasProfile(profile))
			.map(type::cast)
			.findFirst()
			.orElseThrow();
	}

	/**
	 * MTB-128: the Molekulares Tumorboard export holds the patient once, every diagnosis of the Tumorboard with its
	 * observations, and the Einwilligung, ECOG and Probe entries once; the same ids as the diagnosis exports.
	 */
	@Test
	void exportsTheWholeTumorboard() {
		Long first = service.create(TestData.fullPatient("P-8"), TestData.fullDiagnosis("x"),
				new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());
		Long episode = episodes.episodeOfPatient("P-8");
		Long second = service.create(TestData.fullPatient("P-8"), TestData.fullDiagnosis("y"),
				new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns(), episode);
		episodes.saveParts(episode, EpisodePartType.EINWILLIGUNG,
				List.of(new EpisodePartRow(null, Map.of("status", "373066001"))));
		episodes.saveParts(episode, EpisodePartType.ECOG,
				List.of(new EpisodePartRow(null, Map.of("datum", "2026-05-04", "allgemeinerLeistungszustand", "1"))));
		episodes.saveParts(episode, EpisodePartType.VORTHERAPIE,
				List.of(new EpisodePartRow(null, Map.of("wirkstoffe", "Temozolomid"))));

		FhirXmlExport result = export.exportEpisodeXml(episode);
		Bundle bundle = fhirContext.newXmlParser()
			.parseResource(Bundle.class, new String(result.content(), StandardCharsets.UTF_8));

		assertThat(result.fileName()).isEqualTo("MTB-tumorboard-" + episode + ".xml");
		assertThat(bundle.getType()).isEqualTo(Bundle.BundleType.COLLECTION);
		List<String> types = bundle.getEntry().stream().map(e -> e.getResource().fhirType()).toList();
		assertThat(types).as("patient once, two diagnoses, consent and ECOG; no Vortherapie")
			.containsExactly("Patient", "Condition", "Condition", "Observation", "Observation");
		List<String> urls = bundle.getEntry().stream().map(e -> e.getFullUrl()).toList();
		assertThat(urls).as("same ids as the diagnosis exports")
			.contains(export.toBundle(first).getEntry().get(1).getFullUrl(),
					export.toBundle(second).getEntry().get(1).getFullUrl())
			.doesNotHaveDuplicates();
		assertThat(bundle.getEntry()).allSatisfy(e -> {
			if (e.getResource() instanceof org.hl7.fhir.r4.model.Condition c) {
				assertThat(c.getSubject().getReference()).isEqualTo(urls.get(0));
			}
		});
	}

	@Test
	void exportOfUnknownTumorboardThrows() {
		org.assertj.core.api.Assertions.assertThatThrownBy(() -> export.exportEpisodeXml(999_999L))
			.isInstanceOf(EpisodeNotFoundException.class);
	}
}
