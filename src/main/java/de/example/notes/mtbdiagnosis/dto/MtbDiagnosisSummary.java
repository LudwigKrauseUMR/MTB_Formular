package de.example.notes.mtbdiagnosis.dto;

import java.time.LocalDate;

/** Row of the diagnosis overview table. */
public record MtbDiagnosisSummary(Long pk, String diagnosisId, String patientId, String icd10Code,
		String icd10Display, LocalDate recordedOn) {
}
