package de.example.notes.mtbdiagnosis.dto.search;

import java.util.List;

/** The hits of one search (MTB-123), at most {@code limit}; {@code truncated} when there were more. */
public record SearchResult(List<SearchHit> hits, boolean truncated, int limit) {
}
