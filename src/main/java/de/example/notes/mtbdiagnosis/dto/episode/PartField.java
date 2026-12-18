package de.example.notes.mtbdiagnosis.dto.episode;

/**
 * One field of a simple part form (MTB-122).
 *
 * @param key the property of the part's entity, also the form parameter {@code rows[i].values[key]}
 * @param label the model attribute, as shown in the form
 * @param kind how the field is entered and stored
 * @param maxLength the most characters the column holds (decision 0014: 4000 for free text, else 255)
 */
public record PartField(String key, String label, PartFieldKind kind, int maxLength) {

	static final int SHORT = 255;

	static final int LONG = 4000;

	static PartField text(String key, String label) {
		return new PartField(key, label, PartFieldKind.TEXT, SHORT);
	}

	static PartField longText(String key, String label) {
		return new PartField(key, label, PartFieldKind.TEXT, LONG);
	}

	static PartField date(String key, String label) {
		return new PartField(key, label, PartFieldKind.DATE, SHORT);
	}

	static PartField decimal(String key, String label) {
		return new PartField(key, label, PartFieldKind.DECIMAL, SHORT);
	}

	static PartField count(String key, String label) {
		return new PartField(key, label, PartFieldKind.COUNT, SHORT);
	}

	static PartField code(String key, String label) {
		return new PartField(key, label, PartFieldKind.CODE, SHORT);
	}
}
