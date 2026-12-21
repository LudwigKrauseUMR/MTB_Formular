package de.example.notes.mtbdiagnosis.dto.episode;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** MTB-131: the structured parts of one stored NGS-Bericht, as form strings; every {@link NgsPartType} has a list. */
public record NgsBerichtParts(Long pk, LocalDate erstellungsdatum, Map<NgsPartType, List<EpisodePartRow>> parts) {
}
