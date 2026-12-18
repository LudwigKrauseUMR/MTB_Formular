package de.example.notes.mtbdiagnosis.dto.search;

/**
 * One found value (MTB-123): the patient it belongs to, where it is stored ({@code location}, a page at
 * {@code link}), the field and the value as shown.
 */
public record SearchHit(Long patientPk, String patientId, String location, String link, String field, String value) {
}
