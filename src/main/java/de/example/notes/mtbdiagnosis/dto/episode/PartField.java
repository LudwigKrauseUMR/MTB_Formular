package de.example.notes.mtbdiagnosis.dto.episode;

import java.math.BigDecimal;
import java.util.List;

/**
 * One field of a simple part form (MTB-122): the entity property it is stored in ({@code key}), its label, kind and
 * maximum length. MTB-125: a coded field can have a fixed list of {@code options} from code system {@code system}
 * (shown as a dropdown, other codes are rejected); a field can be {@code required}, required together with another
 * field ({@code requiredWith}), and a number can be limited to {@code min}..{@code max}. These are what the FHIR
 * profiles of the exported parts need. MTB-126: {@code help} is a hint shown next to the field (unit, example), or null.
 * MTB-131: {@code suggestions} are offered as the user types; other text is accepted too.
 */
public record PartField(String key, String label, PartFieldKind kind, int maxLength, boolean required,
		String requiredWith, String system, List<PartOption> options, BigDecimal min, BigDecimal max, String help,
		List<String> suggestions) {

	static final int SHORT = 255;

	static final int LONG = 4000;

	public PartField {
		options = options == null ? List.of() : List.copyOf(options);
		suggestions = suggestions == null ? List.of() : List.copyOf(suggestions);
	}

	private static PartField of(String key, String label, PartFieldKind kind, int maxLength) {
		return new PartField(key, label, kind, maxLength, false, null, null, List.of(), null, null, null, List.of());
	}

	static PartField text(String key, String label) {
		return of(key, label, PartFieldKind.TEXT, SHORT);
	}

	static PartField longText(String key, String label) {
		return of(key, label, PartFieldKind.TEXT, LONG);
	}

	static PartField date(String key, String label) {
		return of(key, label, PartFieldKind.DATE, SHORT);
	}

	static PartField decimal(String key, String label) {
		return of(key, label, PartFieldKind.DECIMAL, SHORT);
	}

	static PartField count(String key, String label) {
		return of(key, label, PartFieldKind.COUNT, SHORT);
	}

	/** MTB-131: a yes/no value, chosen from a dropdown. */
	static PartField yesNo(String key, String label) {
		return of(key, label, PartFieldKind.BOOLEAN, SHORT).withOptions(null, new PartOption("true", "Ja", null),
				new PartOption("false", "Nein", null));
	}

	static PartField code(String key, String label) {
		return of(key, label, PartFieldKind.CODE, SHORT);
	}

	/** This field, required in every entry. */
	PartField asRequired() {
		return new PartField(key, label, kind, maxLength, true, requiredWith, system, options, min, max, help,
				suggestions);
	}

	/** This field, required when field {@code otherKey} of the same entry is filled. */
	PartField requiredTogetherWith(String otherKey) {
		return new PartField(key, label, kind, maxLength, required, otherKey, system, options, min, max, help,
				suggestions);
	}

	/** This coded field, limited to {@code choices} of code system {@code codeSystem}. */
	PartField withOptions(String codeSystem, PartOption... choices) {
		return new PartField(key, label, kind, maxLength, required, requiredWith, codeSystem, List.of(choices), min,
				max, help, suggestions);
	}

	/** This number field, limited to {@code from}..{@code to} (inclusive). */
	PartField withRange(String from, String to) {
		return new PartField(key, label, kind, maxLength, required, requiredWith, system, options,
				new BigDecimal(from), new BigDecimal(to), help, suggestions);
	}

	/** MTB-126: this field, with hint {@code text} next to it. */
	PartField withHelp(String text) {
		return new PartField(key, label, kind, maxLength, required, requiredWith, system, options, min, max, text,
				suggestions);
	}

	/** MTB-131: this text field, offering {@code texts}; any other text can be entered as well. */
	PartField withSuggestions(String... texts) {
		return new PartField(key, label, kind, maxLength, required, requiredWith, system, options, min, max, help,
				List.of(texts));
	}

	/** Whether the field is entered with a dropdown. */
	public boolean hasOptions() {
		return !options.isEmpty();
	}

	/** The option with {@code code}, if there is one. */
	public java.util.Optional<PartOption> option(String code) {
		return options.stream().filter(o -> o.code().equals(code)).findFirst();
	}
}
