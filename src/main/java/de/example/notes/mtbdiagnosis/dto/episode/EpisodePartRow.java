package de.example.notes.mtbdiagnosis.dto.episode;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One stored or new entry of a simple part form (MTB-122): the entered strings by field key; {@code pk} is null for
 * a new entry.
 */
public class EpisodePartRow {

	private Long pk;

	private Map<String, String> values = new LinkedHashMap<>();

	public EpisodePartRow() {
	}

	public EpisodePartRow(Long pk, Map<String, String> values) {
		this.pk = pk;
		this.values = new LinkedHashMap<>(values);
	}

	public Long getPk() {
		return pk;
	}

	public void setPk(Long pk) {
		this.pk = pk;
	}

	public Map<String, String> getValues() {
		return values;
	}

	public void setValues(Map<String, String> values) {
		this.values = values;
	}
}
