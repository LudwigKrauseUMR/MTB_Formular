package de.example.notes.mtbdiagnosis.web;

import java.util.List;
import java.util.function.Supplier;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * The input sections of the diagnosis form, by their HTML id, and the per-section save buttons (MTB-114).
 * A section's button submits {@code action=save:<section>}: it saves the whole form like the main save
 * button, but then returns to the edit form at that section instead of the detail page.
 */
final class FormSections {

	/** Action of the main save button: save and show the detail page. */
	static final String SAVE = "save";

	private static final String SAVE_SECTION_PREFIX = SAVE + ":";

	/** Ids of the form's sections ({@code <section id>}) that have a save button, in page order. */
	static final List<String> IDS = List.of("patient", "patient-insurance", "patient-address", "diagnosis",
			"diagnosis-code", "topography", "type-history", "grading", "staging", "tumorausbreitung", "who-grad-zns",
			"germline", "histology", "notes");

	private FormSections() {
	}

	/** Whether {@code action} saves the form: the main save button or a section's save button. */
	static boolean isSave(String action) {
		return SAVE.equals(action) || action.startsWith(SAVE_SECTION_PREFIX);
	}

	/**
	 * The section whose save button submitted {@code action}, or {@code null} for the main save button.
	 * Throws 400 for a section the form does not have, so the redirect target is always one of {@link #IDS}.
	 */
	static String savedSection(String action) {
		if (!action.startsWith(SAVE_SECTION_PREFIX)) {
			return null;
		}
		String section = action.substring(SAVE_SECTION_PREFIX.length());
		if (!IDS.contains(section)) {
			throw badRequest(() -> "Unknown form section '" + section + "'");
		}
		return section;
	}

	private static ResponseStatusException badRequest(Supplier<String> reason) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason.get());
	}
}
