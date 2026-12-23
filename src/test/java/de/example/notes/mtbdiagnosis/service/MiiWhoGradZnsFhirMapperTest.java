package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Observation;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradZnsWert;

@Tag("fhir")
class MiiWhoGradZnsFhirMapperTest {

	private final MiiWhoGradZnsFhirMapper mapper = new MiiWhoGradZnsFhirMapper();

	@Test
	void observationFollowsTheWhoGradProfile() {
		Observation o = mapper.toObservation(new MiiWhoGradTumorZns(MiiWhoGradZnsWert.GRADE_IV), "obs-1", "urn:uuid:p");

		assertThat(o.getIdElement().getIdPart()).isEqualTo("obs-1");
		assertThat(o.getStatus()).isEqualTo(Observation.ObservationStatus.FINAL);
		assertThat(o.getCode().getCodingFirstRep().getSystem()).isEqualTo("http://snomed.info/sct");
		assertThat(o.getCode().getCodingFirstRep().getCode()).isEqualTo("396921005");
		assertThat(o.getSubject().getReference()).isEqualTo("urn:uuid:p");
		assertThat(o.getValueCodeableConcept().getCoding()).singleElement().satisfies(c -> {
			assertThat(c.getSystem()).isEqualTo("http://snomed.info/sct");
			assertThat(c.getCode()).isEqualTo("396925001");
			assertThat(c.getDisplay()).isEqualTo("World Health Organization grade IV central nervous system tumor (finding)");
		});
		assertThat(o.getMeta().getProfile()).extracting(p -> p.getValue()).containsExactly(MiiMtbRelease.WHO_GRAD_ZNS_PROFILE);
	}

	@Test
	void stageSliceUsesTheWhoGradTypeCode() {
		Condition condition = new Condition();

		mapper.addStage(condition, "urn:uuid:a");

		assertThat(condition.getStageFirstRep().getType().getCodingFirstRep().getCode()).isEqualTo("396920006");
		assertThat(condition.getStageFirstRep().getAssessmentFirstRep().getReference()).isEqualTo("urn:uuid:a");
	}

	@Test
	void observationIdIsStablePerDiagnosis() {
		assertThat(mapper.observationId("D-1")).isEqualTo(mapper.observationId("D-1"))
			.isNotEqualTo(mapper.observationId("D-2"));
	}
}
