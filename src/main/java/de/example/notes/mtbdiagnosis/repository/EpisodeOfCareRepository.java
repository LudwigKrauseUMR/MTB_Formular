package de.example.notes.mtbdiagnosis.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import de.example.notes.mtbdiagnosis.domain.tumorboard.EpisodeOfCare;

/** MTB-122: episodes of care, the main input of the MII MTB model. */
public interface EpisodeOfCareRepository extends JpaRepository<EpisodeOfCare, Long> {

	/** All episodes, newest first. */
	List<EpisodeOfCare> findAllByOrderByPkDesc();

	/** The patient's first episode (lowest key), if any. */
	Optional<EpisodeOfCare> findFirstByPatient_PatientIdOrderByPkAsc(String patientId);

	/** The patient's episodes, oldest first. */
	List<EpisodeOfCare> findByPatient_PatientIdOrderByPkAsc(String patientId);

	/** Whether any episode belongs to the patient with this ID. */
	boolean existsByPatient_PatientId(String patientId);
}
