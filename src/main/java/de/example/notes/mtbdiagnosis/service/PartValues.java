package de.example.notes.mtbdiagnosis.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import de.example.notes.mtbdiagnosis.domain.CodingValue;
import de.example.notes.mtbdiagnosis.dto.episode.PartFieldKind;

/**
 * Converts between the strings of the simple part forms and the stored values (MTB-122). {@link #isValid} is what
 * the form validator checks, so {@link #parse} never fails for a validated form.
 */
public final class PartValues {

	private PartValues() {
	}

	/** Whether {@code text} (trimmed, non-blank) can be stored as a value of {@code kind}. */
	public static boolean isValid(PartFieldKind kind, String text) {
		try {
			parse(kind, text);
			return true;
		}
		catch (IllegalArgumentException | DateTimeParseException ex) {
			return false;
		}
	}

	/** The stored value for {@code text}; null for null or blank text. */
	static Object parse(PartFieldKind kind, String text) {
		if (text == null || text.isBlank()) {
			return null;
		}
		String value = text.strip();
		return switch (kind) {
			case TEXT -> value;
			case DATE -> LocalDate.parse(value);
			case DECIMAL -> new BigDecimal(value);
			case COUNT -> Long.valueOf(value);
			case CODE -> new CodingValue(value, null, null, null);
		};
	}

	/** The form string of a stored value; null for null (and for a code without code). */
	static String format(Object value) {
		if (value instanceof CodingValue coding) {
			return coding.getCode();
		}
		if (value instanceof BigDecimal decimal) {
			return decimal.stripTrailingZeros().toPlainString();
		}
		return value == null ? null : value.toString();
	}
}
