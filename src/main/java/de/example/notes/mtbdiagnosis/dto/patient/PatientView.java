package de.example.notes.mtbdiagnosis.dto.patient;

import java.time.LocalDate;

/**
 * The stored data of one patient, for the patient page (MTB-123). Coded values are labels; null when not given. The
 * data is entered in the diagnosis form (decision 0006).
 */
public record PatientView(Long pk, String patientId, String gender, LocalDate birthDate, LocalDate dateOfDeath,
		String vitalStatus, String age, String healthInsuranceType, String healthInsuranceId, String municipalityCode,
		String managingSite) {
}
