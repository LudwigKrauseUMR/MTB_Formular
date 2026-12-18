package de.example.notes.mtbdiagnosis.dto.patient;

import java.util.List;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;

/**
 * The root of the navigation tree (MTB-123): the patient and all its episodes of care, oldest first, each with its
 * own subtree ({@link EpisodeNavigation}).
 */
public record PatientNavigation(Long pk, String patientId, List<EpisodeNavigation> episodes) {
}
