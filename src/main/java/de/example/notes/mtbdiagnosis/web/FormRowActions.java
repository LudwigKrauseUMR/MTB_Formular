package de.example.notes.mtbdiagnosis.web;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeHistoryInner;
import dev.pcvolkmer.mv64e.model.Reference;
import dev.pcvolkmer.mv64e.model.TumorGrading;
import dev.pcvolkmer.mv64e.model.TumorStaging;

/**
 * Handles the "add row" / "remove row" buttons of the diagnosis form on the server, so repeatable
 * fields work without JavaScript. Buttons submit {@code action=<verb>-<list>[:i[:j]]}, e.g.
 * {@code add-grading-code:0} or {@code remove-staging:1}.
 *
 * <p>Expects a diagnosis prepared with {@link DiagnosisFormSupport#prepareForForm}; new rows are
 * completed by the next {@code prepareForForm}.
 */
final class FormRowActions {

	static final String SAVE = "save";

	private FormRowActions() {
	}

	/** Applies {@code action} to {@code diagnosis}; throws 400 for unknown actions or indexes. */
	static void apply(MtbDiagnosis diagnosis, String action) {
		String[] parts = action.split(":");
		String verb = parts[0];
		List<MtbDiagnosisTypeHistoryInner> types = diagnosis.getType().getHistory();
		List<TumorGrading> gradings = diagnosis.getGrading().getHistory();
		List<TumorStaging> stagings = diagnosis.getStaging().getHistory();
		switch (verb) {
			case "add-type" -> types.add(new MtbDiagnosisTypeHistoryInner());
			case "remove-type" -> remove(types, parts, 1);
			case "add-germline" -> changeGermlineCodes(diagnosis, codes -> codes.add(new Coding()));
			case "remove-germline" -> changeGermlineCodes(diagnosis, codes -> remove(codes, parts, 1));
			case "add-grading" -> gradings.add(new TumorGrading().codes(new ArrayList<>(List.of(new Coding()))));
			case "remove-grading" -> remove(gradings, parts, 1);
			case "add-grading-code" -> element(gradings, parts, 1).getCodes().add(new Coding());
			case "remove-grading-code" -> remove(element(gradings, parts, 1).getCodes(), parts, 2);
			case "add-staging" -> stagings.add(new TumorStaging());
			case "remove-staging" -> remove(stagings, parts, 1);
			case "add-staging-other" -> element(stagings, parts, 1).getOtherClassifications().add(new Coding());
			case "remove-staging-other" -> remove(element(stagings, parts, 1).getOtherClassifications(), parts, 2);
			case "add-histology" -> diagnosis.getHistology().add(new Reference());
			case "remove-histology" -> remove(diagnosis.getHistology(), parts, 1);
			case "add-note" -> diagnosis.getNotes().add("");
			case "remove-note" -> remove(diagnosis.getNotes(), parts, 1);
			default -> throw badRequest(() -> "Unknown form action '" + action + "'");
		}
	}

	/** Germline codes are a set in the MV64e model: change a list copy, then store it as a set again. */
	private static void changeGermlineCodes(MtbDiagnosis diagnosis, Consumer<List<Coding>> change) {
		List<Coding> codes = GermlineCodesBinding.asList(diagnosis.getGermlineCodes());
		change.accept(codes);
		diagnosis.setGermlineCodes(new LinkedHashSet<>(codes));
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
