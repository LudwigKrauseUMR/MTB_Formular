package de.example.notes.mtbdiagnosis.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;
import org.springframework.web.server.ResponseStatusException;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.PartDefinition;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;
import de.example.notes.mtbdiagnosis.service.PartValues;

/** What the part forms share (MTB-122; own class since MTB-131): row actions and the checks before saving. */
final class PartForms {

	private PartForms() {
	}

	/**
	 * Applies {@code action} to the posted rows: {@code add} adds an empty entry, {@code remove:<i>} removes entry
	 * {@code i}; returns true for them (the form is shown again, nothing is saved) and false for {@code save}. 400 for
	 * any other action.
	 */
	static boolean changeRows(List<EpisodePartRow> rows, String action) {
		if ("add".equals(action)) {
			rows.add(new EpisodePartRow());
			return true;
		}
		if (action.startsWith("remove:")) {
			rows.remove(rowIndex(rows, action.substring("remove:".length())));
			return true;
		}
		if (!"save".equals(action)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown form action '" + action + "'");
		}
		return false;
	}

	/**
	 * Checks every value against its field (kind, length, dropdown choice, range: {@link PartValues#problem}) and,
	 * MTB-125, the required fields: always required, or required together with another field of the entry.
	 */
	static void validate(PartDefinition type, List<EpisodePartRow> rows, BindingResult result) {
		for (int i = 0; i < rows.size(); i++) {
			for (PartField field : type.getFields()) {
				String problem = PartValues.problem(type, field, rows.get(i).getValues());
				if (problem != null) {
					result.rejectValue("rows[" + i + "].values[" + field.key() + "]", "invalid", problem);
				}
			}
		}
	}

	private static int rowIndex(List<EpisodePartRow> rows, String text) {
		try {
			int index = Integer.parseInt(text);
			if (index >= 0 && index < rows.size()) {
				return index;
			}
		}
		catch (NumberFormatException ex) {
			// answered below
		}
		throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Row index '" + text + "' out of range");
	}
}
