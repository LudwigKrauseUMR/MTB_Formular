package de.example.notes.mtbdiagnosis.dto.episode;

/**
 * How a field of a simple part form is entered and stored (MTB-122). Every field is entered as a string; the kind
 * says which strings are accepted and how they are stored (model type in brackets).
 */
public enum PartFieldKind {

	/** Free text (Zeichenkette). */
	TEXT("text"),
	/** Calendar date {@code yyyy-MM-dd} (Datum). */
	DATE("date"),
	/** Decimal number such as {@code 12.5} (Dezimalzahl). */
	DECIMAL("decimal number"),
	/** Whole number such as {@code 2} (Zähler). */
	COUNT("whole number"),
	/** A code, stored as the code only, without system or display (Kode). */
	CODE("code"),
	/** MTB-131: {@code true} or {@code false} (Bool), entered with a dropdown. */
	BOOLEAN("yes/no");

	private final String hint;

	PartFieldKind(String hint) {
		this.hint = hint;
	}

	/** What the user has to enter, for labels and error messages. */
	public String getHint() {
		return hint;
	}
}
