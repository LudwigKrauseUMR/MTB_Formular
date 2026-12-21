package de.example.notes.mtbdiagnosis.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

import de.example.notes.mtbdiagnosis.domain.CodingValue;
import de.example.notes.mtbdiagnosis.dto.episode.PartDefinition;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;
import de.example.notes.mtbdiagnosis.dto.episode.PartFieldKind;
import de.example.notes.mtbdiagnosis.dto.episode.PartOption;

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

	/**
	 * MTB-125: what is wrong with {@code text} as a value of {@code field} (kind, length, dropdown choice, range), or
	 * null when it can be stored. Blank text is never wrong here; required fields are checked by the form.
	 */
	public static String problem(PartField field, String text) {
		if (text == null || text.isBlank()) {
			return null;
		}
		String value = text.strip();
		if (value.length() > field.maxLength()) {
			return field.label() + ": at most " + field.maxLength() + " characters.";
		}
		if (!isValid(field.kind(), value)) {
			return field.label() + ": enter a " + field.kind().getHint() + ".";
		}
		if (field.hasOptions() && field.option(value).isEmpty()) {
			return field.label() + ": choose one of the list.";
		}
		if (field.min() != null && (field.kind() == PartFieldKind.DECIMAL || field.kind() == PartFieldKind.COUNT)) {
			BigDecimal number = new BigDecimal(value);
			if (number.compareTo(field.min()) < 0 || number.compareTo(field.max()) > 0) {
				return field.label() + ": enter a number from " + field.min().toPlainString() + " to "
						+ field.max().toPlainString() + ".";
			}
		}
		return null;
	}

	/**
	 * MTB-125: what is wrong with field {@code field} in an entry with {@code values} (key → form string): missing
	 * although required (always, or together with another field of the entry), or {@link #problem}; null when fine.
	 */
	public static String problem(PartDefinition type, PartField field, Map<String, String> values) {
		String value = values.get(field.key());
		boolean blank = value == null || value.isBlank();
		String other = field.requiredWith() == null ? null : values.get(field.requiredWith());
		if (blank && field.required()) {
			return field.label() + " is required.";
		}
		if (blank && other != null && !other.isBlank()) {
			return field.label() + " is required with "
					+ type.field(field.requiredWith()).map(PartField::label).orElse(field.requiredWith()) + ".";
		}
		return problem(field, value);
	}

	/** MTB-125: whether every field of the entry passes {@link #problem(PartDefinition, PartField, Map)}. */
	static boolean isComplete(PartDefinition type, Map<String, String> values) {
		return type.getFields().stream().allMatch(field -> problem(type, field, values) == null);
	}

	/**
	 * The stored value of {@code text} for {@code field}; MTB-125: a code of a field with a code system is stored with
	 * that system and the option's display.
	 */
	static Object parse(PartField field, String text) {
		Object value = parse(field.kind(), text);
		if (value instanceof CodingValue coding && field.system() != null) {
			String display = field.option(coding.getCode()).map(PartOption::display).orElse(null);
			return new CodingValue(coding.getCode(), display, field.system(), null);
		}
		return value;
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
			case BOOLEAN -> parseBoolean(value);
		};
	}

	private static Boolean parseBoolean(String value) {
		return switch (value) {
			case "true" -> Boolean.TRUE;
			case "false" -> Boolean.FALSE;
			default -> throw new IllegalArgumentException("Not a yes/no value: " + value);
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
