package de.example.notes.mtbdiagnosis.dto.episode;

import java.time.LocalDate;

/** One line of the episode list (MTB-122). */
public record EpisodeSummary(Long pk, String patientId, LocalDate anmeldedatum, int diagnoses, int parts) {
}
