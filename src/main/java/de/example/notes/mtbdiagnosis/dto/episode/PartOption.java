package de.example.notes.mtbdiagnosis.dto.episode;

/**
 * One choice of a coded part field (MTB-125): the code, the label shown in the dropdown, and the code's display in its
 * code system (stored with the code, may be null).
 */
public record PartOption(String code, String label, String display) {
}
