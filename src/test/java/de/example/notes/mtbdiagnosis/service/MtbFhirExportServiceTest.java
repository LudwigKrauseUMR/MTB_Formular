package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Patient;
import org.hl7.fhir.r4.model.Observation;
import org.junit.jupiter.api.BeforeEach;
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
}
