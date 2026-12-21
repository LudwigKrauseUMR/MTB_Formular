package de.example.notes.mtbdiagnosis.dto.episode;

import java.util.List;
import java.util.Optional;

/** MTB-131: a class of the MII MTB logical model with a form: its name, URL segment and fields. */
public interface PartDefinition {

	/** URL segment and anchor, e.g. {@code hrd-score}. */
	String getSlug();

	String getLabel();

	List<PartField> getFields();

	/** The field with {@code key}, if there is one. */
	default Optional<PartField> field(String key) {
		return getFields().stream().filter(f -> f.key().equals(key)).findFirst();
	}
}
