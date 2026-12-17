package de.example.notes.mtbdiagnosis.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungZeitpunkt;

/**
 * Builds the FHIR R4 form of a MII Tumorausbreitung, following MII KDS MTB 2026.0.1: an {@code Observation}
 * shaped like profile {@code mii-pr-mtb-tumorausbreitung}, and the {@code Condition.stage} entry (slice
 * {@code ErstdiagnoseZeitpunkt} or {@code MolekularesTumorboardZeitpunkt} of
 * {@code mii-pr-mtb-diagnose-primaertumor}) that references it. The Observation claims the profile (MTB-118):
 * date and value, both 1..1 there, are always entered together (decision 0008).
 */
@Component
public class MiiTumorausbreitungFhirMapper {

	/** Stable resource id: name-based UUID of diagnosis ID and time point. */
	public String observationId(String diagnosisId, MiiTumorausbreitungZeitpunkt zeitpunkt) {
		return UUID.nameUUIDFromBytes(("tumorausbreitung:" + diagnosisId + ":" + zeitpunkt.name())
			.getBytes(StandardCharsets.UTF_8)).toString();
	}

	/** The Observation for {@code dto}, which must not be empty. */
	public Observation toObservation(MiiTumorausbreitung dto, String observationId, String patientReference) {
		MiiTumorausbreitungZeitpunkt zeitpunkt = dto.getZeitpunkt();
		Observation observation = new Observation();
		observation.setId(observationId);
		observation.getMeta().addProfile(MiiMtbRelease.TUMORAUSBREITUNG_PROFILE);
		// Observation.status is 1..1 in R4; the profile does not fix it.
		observation.setStatus(Observation.ObservationStatus.FINAL);
		observation.addCategory()
			.addCoding(new Coding(MiiMtbRelease.SNOMED, zeitpunkt.getCategoryCode(), zeitpunkt.getCategoryDisplay()));
		observation.getCode()
			.addCoding(new Coding(MiiMtbRelease.SNOMED, MiiMtbRelease.TUMOR_STAGE_CODE, MiiMtbRelease.TUMOR_STAGE_DISPLAY));
		observation.setSubject(new Reference(patientReference));
		if (dto.getDatum() != null) {
			observation.setEffective(date(dto.getDatum()));
		}
		if (dto.getWert() != null) {
			observation.setValue(new CodeableConcept().addCoding(
					new Coding(MiiMtbRelease.SNOMED, dto.getWert(),
							dto.getWertAusValueSet() == null ? null : dto.getWertAusValueSet().getDisplay())));
		}
		return observation;
	}

	/** Adds the stage slice for {@code zeitpunkt} to {@code condition}, referencing the Observation. */
	public void addStage(Condition condition, MiiTumorausbreitungZeitpunkt zeitpunkt, String observationReference) {
		Condition.ConditionStageComponent stage = condition.addStage();
		stage.setType(new CodeableConcept().addCoding(
				new Coding(zeitpunkt.getStageTypeSystem(), zeitpunkt.getStageTypeCode(), zeitpunkt.getStageTypeDisplay()))
			.setText(zeitpunkt.getLabel()));
		stage.addAssessment(new Reference(observationReference));
	}

	private static DateTimeType date(LocalDate date) {
		// An ISO date string ("2026-04-02") gives day precision.
		return new DateTimeType(date.toString());
	}
}
