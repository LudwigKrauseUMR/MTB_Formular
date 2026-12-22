package de.example.notes.mtbdiagnosis.dto.episode;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * What the navigation tree shows for one episode (MTB-122): the episode, its diagnoses and the number of entries of
 * each first-degree part.
 */
public record EpisodeNavigation(Long pk, String patientId, LocalDate anmeldedatum, List<DiagnosisLink> diagnoses,
		Map<EpisodePartType, Integer> partCounts, List<NgsBerichtLink> ngsBerichte) {

	/** Without NGS-Berichte. */
	public EpisodeNavigation(Long pk, String patientId, LocalDate anmeldedatum, List<DiagnosisLink> diagnoses,
			Map<EpisodePartType, Integer> partCounts) {
		this(pk, patientId, anmeldedatum, diagnoses, partCounts, List.of());
	}

	/** MTB-136: an NGS-Bericht of the episode; the navigation lists them when there are several. */
	public record NgsBerichtLink(Long pk, String label) {
	}

	/** A diagnosis of the episode: its key (URL) and a short label. */
	public record DiagnosisLink(Long pk, String label) {
	}

	/** The first-degree part types, in the model's order (for the tree). */
	public List<EpisodePartType> partTypes() {
		return List.of(EpisodePartType.values());
	}

	/** Number of stored entries of {@code type}. */
	public int count(EpisodePartType type) {
		return partCounts.getOrDefault(type, 0);
	}
}
