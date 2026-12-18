package de.example.notes.mtbdiagnosis.dto.patient;

import java.time.LocalDate;

/** One row of the patient list (MTB-123). {@code gender} is the label, null when not given. */
public record PatientSummary(Long pk, String patientId, String gender, LocalDate birthDate, int episodes,
		int diagnoses) {
}
