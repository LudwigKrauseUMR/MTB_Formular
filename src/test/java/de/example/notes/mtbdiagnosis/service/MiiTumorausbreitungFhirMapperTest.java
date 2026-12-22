package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Observation;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungWert;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungZeitpunkt;

@Tag("fhir")
class MiiTumorausbreitungFhirMapperTest {

	private final MiiTumorausbreitungFhirMapper mapper = new MiiTumorausbreitungFhirMapper();

	@Test
	void observationFollowsTheTumorausbreitungProfile() {
		MiiTumorausbreitung dto = new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD,
				LocalDate.of(2026, 4, 2), MiiTumorausbreitungWert.METASTASES);

		Observation o = mapper.toObservation(dto, "obs-1", "urn:uuid:p");

		assertThat(o.getIdElement().getIdPart()).isEqualTo("obs-1");
		assertThat(o.getStatus()).isEqualTo(Observation.ObservationStatus.FINAL);
		assertThat(o.getCategoryFirstRep().getCodingFirstRep().getSystem()).isEqualTo("http://snomed.info/sct");
		assertThat(o.getCategoryFirstRep().getCodingFirstRep().getCode()).isEqualTo("93771000119109");
		assertThat(o.getCode().getCodingFirstRep().getCode()).isEqualTo("371508000");
		assertThat(o.getSubject().getReference()).isEqualTo("urn:uuid:p");
		assertThat(o.getEffectiveDateTimeType().getValueAsString()).isEqualTo("2026-04-02");
		CodeableConcept value = o.getValueCodeableConcept();
		assertThat(value.getCodingFirstRep().getSystem()).isEqualTo("http://snomed.info/sct");
		assertThat(value.getCodingFirstRep().getCode()).isEqualTo("128462008");
		assertThat(value.getCodingFirstRep().getDisplay()).isEqualTo("Metastases");
		assertThat(o.getMeta().getProfile()).extracting(p -> p.getValue())
			.containsExactly(MiiMtbRelease.TUMORAUSBREITUNG_PROFILE);
	}

	@Test
	void stageSlicesUseTheTypeCodesOfTheDiagnosisProfile() {
		Condition condition = new Condition();

		mapper.addStage(condition, MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, "urn:uuid:a");
		mapper.addStage(condition, MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD, "urn:uuid:b");

		Condition.ConditionStageComponent ed = condition.getStage().get(0);
		assertThat(ed.getType().getCodingFirstRep().getSystem()).isEqualTo("https://nih-ncpi.github.io/ncpi-fhir-ig/CodeSystem-ncit.html");
		assertThat(ed.getType().getCodingFirstRep().getCode()).isEqualTo("C19251");
		assertThat(ed.getAssessmentFirstRep().getReference()).isEqualTo("urn:uuid:a");
		Condition.ConditionStageComponent mtb = condition.getStage().get(1);
		assertThat(mtb.getType().getCodingFirstRep().getCode()).isEqualTo("93771000119109");
		assertThat(mtb.getAssessmentFirstRep().getReference()).isEqualTo("urn:uuid:b");
	}

	@Test
	void observationIdsAreStablePerDiagnosisAndTimePoint() {
		String a = mapper.observationId("D-1", MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE);
		assertThat(mapper.observationId("D-1", MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE)).isEqualTo(a);
		assertThat(mapper.observationId("D-1", MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD)).isNotEqualTo(a);
		assertThat(mapper.observationId("D-2", MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE)).isNotEqualTo(a);
	}
}
