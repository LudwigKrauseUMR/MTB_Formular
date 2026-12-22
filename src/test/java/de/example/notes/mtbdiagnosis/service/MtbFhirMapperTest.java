package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Enumerations.AdministrativeGender;
import org.hl7.fhir.r4.model.Patient;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import de.example.notes.mtbdiagnosis.TestData;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.VitalStatusCoding;

@Tag("fhir")
class MtbFhirMapperTest {

	final MtbFhirMapper mapper = new MtbFhirMapper();

	@Test
	void fullPatient() {
		Patient patient = mapper.toFhirPatient(TestData.fullPatient("P-1"));

		assertThat(patient.getIdElement().getIdPart()).isEqualTo(mapper.patientResourceId("P-1"));
		assertThat(patient.getIdentifierFirstRep().getSystem()).isEqualTo(MtbFhirMapper.PATIENT_ID_SYSTEM);
		assertThat(patient.getIdentifierFirstRep().getValue()).isEqualTo("P-1");
		assertThat(patient.getIdentifierFirstRep().getType().getCodingFirstRep().getCode()).as("MII Person slice pid")
			.isEqualTo("MR");
		assertThat(patient.getMeta().getProfile()).extracting(p -> p.getValue()).containsExactly(MtbFhirMapper.PATIENT_PROFILE);
		assertThat(patient.getGender()).isEqualTo(AdministrativeGender.FEMALE);
		assertThat(patient.getBirthDateElement().getValueAsString()).isEqualTo("1960-05-17");
		assertThat(patient.getDeceasedBooleanType().booleanValue()).as("vital status alive").isFalse();
		assertThat(patient.getAddressFirstRep().hasExtension()).as("AGS belongs on Address.city").isFalse();
		assertThat(patient.getAddressFirstRep().getCityElement().getExtensionByUrl(MtbFhirMapper.AGS_EXTENSION).getValue())
			.isInstanceOfSatisfying(org.hl7.fhir.r4.model.Coding.class, c -> {
				assertThat(c.getSystem()).isEqualTo(MtbFhirMapper.AGS_SYSTEM);
				assertThat(c.getCode()).isEqualTo("13003000");
			});
		assertThat(patient.getManagingOrganization().getIdentifier().getValue()).isEqualTo("UKR");
		assertThat(patient.getManagingOrganization().getDisplay()).isEqualTo("Universitätsmedizin Rostock");
	}

	@Test
	void dateOfDeathWinsOverVitalStatus() {
		dev.pcvolkmer.mv64e.model.Patient dto = TestData.fullPatient("P-2");
		dto.setVitalStatus(new VitalStatusCoding().code(VitalStatusCoding.CodeEnum.DECEASED));
		dto.setDateOfDeath(TestData.date(2026, 2, 1));

		assertThat(mapper.toFhirPatient(dto).getDeceasedDateTimeType().getValueAsString()).isEqualTo("2026-02-01");
	}

	@Test
	void patientWithOnlyAnIdHasNoEmptyElements() {
		Patient patient = mapper.toFhirPatient(new dev.pcvolkmer.mv64e.model.Patient().id("P-3"));

		assertThat(patient.hasGender()).isFalse();
		assertThat(patient.hasBirthDate()).isFalse();
		assertThat(patient.hasDeceased()).isFalse();
		assertThat(patient.hasAddress()).isFalse();
		assertThat(patient.hasManagingOrganization()).isFalse();
		assertThat(mapper.patientResourceId("P-3")).as("stable per patient ID").isEqualTo(mapper.patientResourceId("P-3"))
			.isNotEqualTo(mapper.patientResourceId("P-4"));
	}

	@Test
	void fullDiagnosis() {
		String id = "0b8c1f4e-1111-4a2b-9c3d-123456789abc";
		Condition condition = mapper.toFhirCondition(TestData.fullDiagnosis(id), "urn:uuid:patient");

		assertThat(condition.getIdElement().getIdPart()).isEqualTo(id);
		assertThat(condition.getIdentifierFirstRep().getValue()).isEqualTo(id);
		assertThat(condition.getCategoryFirstRep().getCodingFirstRep().getCode()).isEqualTo("55342001");
		assertThat(condition.getCode().getCodingFirstRep().getSystem()).isEqualTo(MtbFhirMapper.ICD10_GM);
		assertThat(condition.getCode().getCodingFirstRep().getVersion()).isEqualTo("2026");
		assertThat(condition.getCode().getCodingFirstRep().getCode()).isEqualTo("C34.1");
		assertThat(condition.getCode().getCodingFirstRep().getDisplay()).isEqualTo("Bronchialkarzinom Oberlappen");
		assertThat(condition.getBodySiteFirstRep().getCodingFirstRep().getSystem()).isEqualTo(MtbFhirMapper.ICD_O_3);
		assertThat(condition.getSubject().getReference()).isEqualTo("urn:uuid:patient");
		assertThat(condition.getSubject().getDisplay()).isEqualTo("Patient One");
		assertThat(condition.getRecordedDateElement().getValueAsString()).isEqualTo("2026-03-01");
		assertThat(condition.getExtensionByUrl(MtbFhirMapper.ASSERTED_DATE_EXTENSION).getValue())
			.isInstanceOfSatisfying(DateTimeType.class, d -> assertThat(d.getValueAsString()).isEqualTo("2026-03-01"));
		assertThat(condition.getMeta().getProfile()).extracting(p -> p.getValue())
			.containsExactly(MiiMtbRelease.DIAGNOSE_PRIMAERTUMOR_PROFILE);
		assertThat(condition.getStage()).hasSize(2);
		Condition.ConditionStageComponent staging = condition.getStage().get(0);
		assertThat(staging.getType().getText()).isEqualTo("TNM pathologic");
		assertThat(staging.getSummary().getCoding()).extracting(c -> c.getCode()).containsExactly("T2", "N1", "M0", "IIB");
		assertThat(staging.getSummary().getCoding()).as("form system UICC becomes the MII UICC TNM URL")
			.allSatisfy(c -> assertThat(c.getSystem()).isEqualTo(MtbFhirMapper.TNM_SYSTEM))
			.as("the TNM edition is no CodeSystem version").allSatisfy(c -> assertThat(c.hasVersion()).isFalse());
		assertThat(staging.getSummary().getText()).isEqualTo("Staging (pathologic) 2026-03-03: T2 N1 M0 (version 8)");
		Condition.ConditionStageComponent grading = condition.getStage().get(1);
		assertThat(grading.getType().getText()).isEqualTo("Grading");
		assertThat(grading.getSummary().getCodingFirstRep().getCode()).isEqualTo("G3");
		assertThat(condition.getEvidenceFirstRep().getDetailFirstRep().getIdentifier().getValue()).isEqualTo("H-1");
		assertThat(condition.getNoteFirstRep().getText()).isEqualTo("First note");
	}

	@Test
	void gradingWithoutSystemUsesMiiGradingAndKeepsItsVersionInTheText() {
		MtbDiagnosis dto = TestData.fullDiagnosis("0b8c1f4e-1111-4a2b-9c3d-123456789abc");
		dto.getGrading().getHistory().get(0).setCodes(new ArrayList<>(List.of(TestData.coding("3", null, null, "2021"))));

		Condition.ConditionStageComponent grading = mapper.toFhirCondition(dto, "urn:uuid:patient").getStage().get(1);

		assertThat(grading.getSummary().getCodingFirstRep().getSystem()).isEqualTo(MtbFhirMapper.GRADING_SYSTEM);
		assertThat(grading.getSummary().getCodingFirstRep().hasVersion()).isFalse();
		assertThat(grading.getSummary().getText()).isEqualTo("Grading 2026-03-02 (version 2021)");
	}

	@Test
	void allHistologyReportsShareOneEvidence() {
		MtbDiagnosis dto = TestData.fullDiagnosis("0b8c1f4e-1111-4a2b-9c3d-123456789abc");
		dto.getHistology().add(new dev.pcvolkmer.mv64e.model.Reference().id("H-2").type("HistologyReport"));

		Condition condition = mapper.toFhirCondition(dto, "urn:uuid:patient");

		assertThat(condition.getEvidence()).as("the primary tumour profile allows evidence 0..1").hasSize(1);
		assertThat(condition.getEvidenceFirstRep().getDetail()).extracting(r -> r.getIdentifier().getValue())
			.containsExactly("H-1", "H-2");
	}

	@Test
	void primaryTumourProfileOnlyWithIcdVersionAndDate() {
		MtbDiagnosis withoutVersion = TestData.fullDiagnosis("0b8c1f4e-1111-4a2b-9c3d-123456789abc");
		withoutVersion.getCode().setVersion(null);
		MtbDiagnosis withoutDate = TestData.fullDiagnosis("0b8c1f4e-1111-4a2b-9c3d-123456789abc");
		withoutDate.setRecordedOn(null);

		assertThat(mapper.toFhirCondition(withoutVersion, "urn:uuid:patient").getMeta().hasProfile()).isFalse();
		Condition undated = mapper.toFhirCondition(withoutDate, "urn:uuid:patient");
		assertThat(undated.getMeta().hasProfile()).isFalse();
		assertThat(undated.hasExtension(MtbFhirMapper.ASSERTED_DATE_EXTENSION)).isFalse();
	}

	@Test
	void conditionResourceIdIsAlwaysALowercaseUuid() {
		String uuid = "0b8c1f4e-1111-4a2b-9c3d-123456789abc";

		assertThat(mapper.conditionResourceId(uuid)).isEqualTo(uuid);
		assertThat(mapper.conditionResourceId("234")).as("older IDs: stable name-based UUID")
			.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
			.isEqualTo(mapper.conditionResourceId("234"));
		Condition condition = mapper.toFhirCondition(TestData.fullDiagnosis("234"), "urn:uuid:patient");
		assertThat(condition.getIdElement().getIdPart()).isEqualTo(mapper.conditionResourceId("234"));
		assertThat(condition.getIdentifierFirstRep().getValue()).isEqualTo("234");
	}

	@Test
	void diagnosisWithOnlyAPatientHasNoEmptyElements() {
		MtbDiagnosis dto = new MtbDiagnosis().id("D-1");
		dto.setNotes(new ArrayList<>(List.of(" ")));
		Condition condition = mapper.toFhirCondition(dto, "urn:uuid:patient");

		assertThat(condition.hasCode()).isFalse();
		assertThat(condition.hasBodySite()).isFalse();
		assertThat(condition.hasRecordedDate()).isFalse();
		assertThat(condition.hasStage()).isFalse();
		assertThat(condition.hasNote()).isFalse();
		assertThat(condition.getSubject().getReference()).isEqualTo("urn:uuid:patient");
	}
}
