package de.example.notes.mtbdiagnosis.dto.search;

/**
 * A searchable data field (MTB-123), one option of the search page's dropdown: {@code key} is the request value,
 * {@code group} the dropdown group (Patient, Episode, Diagnosis or a part of the episode).
 */
public record SearchField(String key, String group, String label) {
}
