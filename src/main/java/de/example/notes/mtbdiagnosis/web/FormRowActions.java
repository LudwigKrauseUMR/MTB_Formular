package de.example.notes.mtbdiagnosis.web;

import java.util.List;
import java.util.function.Supplier;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import de.example.notes.mtbdiagnosis.dto.CodingForm;
import de.example.notes.mtbdiagnosis.dto.GradingEntryForm;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisForm;
import de.example.notes.mtbdiagnosis.dto.ReferenceForm;
import de.example.notes.mtbdiagnosis.dto.StagingEntryForm;
import de.example.notes.mtbdiagnosis.dto.TypeEntryForm;

/**
 * Handles the "add row" / "remove row" buttons of the diagnosis form on the server, so repeatable
 * fields work without JavaScript. Buttons submit {@code action=<verb>-<list>[:i[:j]]}, e.g.
 * {@code add-grading-code:0} or {@code remove-staging:1}.
 */
final class FormRowActions {

	static final String SAVE = "save";

	private FormRowActions() {
	}

	/** Applies {@code action} to {@code form}; throws 400 for unknown actions or indexes. */
	static void apply(MtbDiagnosisForm form, String action) {
		String[] parts = action.split(":");
		String verb = parts[0];
		switch (verb) {
			case "add-type" -> form.getTypeHistory().add(new TypeEntryForm());
			case "remove-type" -> remove(form.getTypeHistory(), parts, 1);
			case "add-germline" -> form.getGermlineCodes().add(new CodingForm());
			case "remove-germline" -> remove(form.getGermlineCodes(), parts, 1);
			case "add-grading" -> {
				GradingEntryForm grading = new GradingEntryForm();
				grading.getCodes().add(new CodingForm());
				form.getGradingHistory().add(grading);
			}
			case "remove-grading" -> remove(form.getGradingHistory(), parts, 1);
			case "add-grading-code" -> element(form.getGradingHistory(), parts, 1).getCodes().add(new CodingForm());
			case "remove-grading-code" -> remove(element(form.getGradingHistory(), parts, 1).getCodes(), parts, 2);
			case "add-staging" -> form.getStagingHistory().add(new StagingEntryForm());
			case "remove-staging" -> remove(form.getStagingHistory(), parts, 1);
			case "add-staging-other" ->
				element(form.getStagingHistory(), parts, 1).getOtherClassifications().add(new CodingForm());
			case "remove-staging-other" ->
				remove(element(form.getStagingHistory(), parts, 1).getOtherClassifications(), parts, 2);
			case "add-histology" -> form.getHistology().add(new ReferenceForm());
			case "remove-histology" -> remove(form.getHistology(), parts, 1);
			case "add-note" -> form.getNotes().add("");
			case "remove-note" -> remove(form.getNotes(), parts, 1);
			default -> throw badRequest(() -> "Unknown form action '" + action + "'");
		}
	}

	private static <T> T element(List<T> list, String[] parts, int position) {
		return list.get(index(list, parts, position));
	}

	private static void remove(List<?> list, String[] parts, int position) {
		list.remove(index(list, parts, position));
	}

	private static int index(List<?> list, String[] parts, int position) {
		if (parts.length <= position) {
			throw badRequest(() -> "Missing row index in form action");
		}
		try {
			int index = Integer.parseInt(parts[position]);
			if (index < 0 || index >= list.size()) {
				throw badRequest(() -> "Row index " + index + " out of range");
			}
			return index;
		}
		catch (NumberFormatException ex) {
			throw badRequest(() -> "Invalid row index '" + parts[position] + "'");
		}
	}

	private static ResponseStatusException badRequest(Supplier<String> reason) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason.get());
	}
}
