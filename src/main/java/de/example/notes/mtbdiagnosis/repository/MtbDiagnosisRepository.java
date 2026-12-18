package de.example.notes.mtbdiagnosis.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;

public interface MtbDiagnosisRepository extends JpaRepository<MtbDiagnosis, Long> {

	/** Whether any diagnosis refers to the patient with this ID. */
	boolean existsByPatient_Id(String patientId);

	/** MTB-123: the diagnoses of the patient with this ID, oldest first. */
	List<MtbDiagnosis> findByPatient_IdOrderByPkAsc(String patientId);

	/** MTB-122: diagnoses not linked to an episode of care (stored before MTB-122). */
	List<MtbDiagnosis> findByEpisodeOfCareIsNull();

	/** MTB-122: the diagnoses of an episode of care, oldest first. */
	List<MtbDiagnosis> findByEpisodeOfCare_PkOrderByPkAsc(Long episodePk);
}
