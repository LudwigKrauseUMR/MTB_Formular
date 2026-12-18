package de.example.notes.mtbdiagnosis.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import de.example.notes.mtbdiagnosis.dto.search.SearchField;
import de.example.notes.mtbdiagnosis.service.SearchService;

/**
 * MTB-123: search for a value over all stored data. The field is picked from a dropdown (all fields when none is
 * picked); {@code GET /search?field=<key>&q=<text>}. Unknown fields answer 400.
 */
@Controller
public class SearchController {

	private static final int MAX_QUERY = 255;

	private final SearchService search;

	public SearchController(SearchService search) {
		this.search = search;
	}

	@GetMapping("/search")
	String search(@RequestParam(name = "field", required = false) String field,
			@RequestParam(name = "q", required = false) String query, Model model) {
		String key = field == null || field.isBlank() ? null : field.strip();
		String text = query == null ? "" : query.strip();
		if (key != null && !search.isField(key)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown search field '" + key + "'");
		}
		if (text.length() > MAX_QUERY) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search text longer than " + MAX_QUERY);
		}
		Map<String, List<SearchField>> groups = new LinkedHashMap<>();
		for (SearchField f : search.fields()) {
			groups.computeIfAbsent(f.group(), g -> new ArrayList<>()).add(f);
		}
		model.addAttribute("fieldGroups", groups);
		model.addAttribute("field", key);
		model.addAttribute("q", text);
		// Searching all fields for nothing would list every value; ask for text first.
		boolean run = !text.isEmpty() || key != null;
		model.addAttribute("searched", run);
		if (run) {
			model.addAttribute("result", search.search(key, text));
		}
		return "search";
	}
}
