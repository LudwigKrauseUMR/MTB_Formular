package de.example.notes.mtbdiagnosis.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import de.example.notes.mtbdiagnosis.domain.MtbPatient;

public interface MtbPatientRepository extends JpaRepository<MtbPatient, Long> {

	Optional<MtbPatient> findByPatientId(String patientId);
}
