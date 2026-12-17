package de.example.notes.mtbdiagnosis.service;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;

/**
 * Builds the FHIR R4 form of a MII WHO grade ZNS, following MII KDS MTB 2026.0.1: an {@code Observation}
 * shaped like profile {@code mii-pr-mtb-who-grad-tumor-zns}, and the {@code Condition.stage} entry (slice
 * {@code WHOGradZNS} of {@code mii-pr-mtb-diagnose-primaertumor}) that references it. The Observation claims
 * the profile (MTB-118).
 */
@Component
public class MiiWhoGradZnsFhirMapper {

	/** Stable resource id: name-based UUID of the diagnosis ID. */
	public String observationId(String diagnosisId) {
		return UUID.nameUUIDFromBytes(("who-grad-zns:" + diagnosisId).getBytes(StandardCharsets.UTF_8)).toString();
	}

	/** The Observation for {@code dto}, which must not be empty. */
	public Observation toObservation(MiiWhoGradTumorZns dto, String observationId, String patientReference) {
		Observation observation = new Observation();
		observation.setId(observationId);
		observation.getMeta().addProfile(MiiMtbRelease.WHO_GRAD_ZNS_PROFILE);
		// Observation.status is 1..1 in R4; the profile does not fix it.
		observation.setStatus(Observation.ObservationStatus.FINAL);
		observation.getCode()
			.addCoding(new Coding(MiiMtbRelease.SNOMED, MiiMtbRelease.WHO_GRAD_ZNS_CODE, MiiMtbRelease.WHO_GRAD_ZNS_DISPLAY));
		observation.setSubject(new Reference(patientReference));
		observation.setValue(new CodeableConcept()
			.addCoding(new Coding(MiiMtbRelease.SNOMED, dto.getGrad(),
					dto.getGradAusValueSet() == null ? null : dto.getGradAusValueSet().getDisplay())));
		return observation;
	}

	/** Adds the {@code WHOGradZNS} stage slice to {@code condition}, referencing the Observation. */
	public void addStage(Condition condition, String observationReference) {
		Condition.ConditionStageComponent stage = condition.addStage();
		stage.setType(new CodeableConcept()
			.addCoding(new Coding(MiiMtbRelease.SNOMED, MiiMtbRelease.WHO_GRAD_ZNS_STAGE_TYPE_CODE,
					MiiMtbRelease.WHO_GRAD_ZNS_STAGE_TYPE_DISPLAY))
			.setText("WHO grade ZNS"));
		stage.addAssessment(new Reference(observationReference));
	}
}
