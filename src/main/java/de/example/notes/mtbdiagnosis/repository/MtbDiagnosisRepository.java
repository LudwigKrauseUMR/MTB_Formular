package de.example.notes.mtbdiagnosis.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;

public interface MtbDiagnosisRepository extends JpaRepository<MtbDiagnosis, Long> {

	/** Whether any diagnosis refers to the patient with this ID. */
	boolean existsByPatient_Id(String patientId);
}
