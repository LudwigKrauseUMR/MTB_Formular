package de.example.notes.mtbdiagnosis.dto.patient;

import java.time.LocalDate;

/**
 * One diagnosis of a patient, for the patient page (MTB-124): its key, ICD-10 code (or ID) and the episode of care it
 * belongs to (null when none).
 */
public record PatientDiagnosis(Long pk, String label, LocalDate recordedOn, Long episodePk, LocalDate anmeldedatum) {
}
