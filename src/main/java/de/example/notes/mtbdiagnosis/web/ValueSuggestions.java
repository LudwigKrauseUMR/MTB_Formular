package de.example.notes.mtbdiagnosis.web;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungWert;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradZnsWert;

/**
 * Value sets offered as input suggestions in the form (MTB-112). A suggestion is only a help: the text
 * fields accept any value. Each list is rendered once as a {@code <datalist id="vs-<name>">} and next to its
 * fields as a picker that copies the chosen value into the field.
 */
final class ValueSuggestions {

	/** A value to insert and the text shown for it. */
	record Suggestion(String value, String label) {
	}

	static final String TNM_T = "tnm-t";

	static final String TNM_N = "tnm-n";

	static final String TNM_M = "tnm-m";

	static final String GRADING = "grading";

	static final String TUMORAUSBREITUNG = "tumorausbreitung";

	static final String WHO_GRAD_ZNS = "who-grad-zns";

	/** All lists by name, in display order. */
	static final Map<String, List<Suggestion>> ALL = build();

	private ValueSuggestions() {
	}

	private static Map<String, List<Suggestion>> build() {
		Map<String, List<Suggestion>> all = new LinkedHashMap<>();
		// UICC TNM categories (8th edition): the codes the form's TNM system "UICC" is used with.
		all.put(TNM_T, plain("TX", "T0", "Tis", "T1", "T1a", "T1b", "T1c", "T2", "T2a", "T2b", "T3", "T3a", "T3b",
				"T4", "T4a", "T4b"));
		all.put(TNM_N, plain("NX", "N0", "N1", "N1a", "N1b", "N1c", "N2", "N2a", "N2b", "N2c", "N3", "N3a", "N3b",
				"N3c"));
		all.put(TNM_M, plain("M0", "M1", "M1a", "M1b", "M1c"));
		// General histopathological grading (UICC).
		all.put(GRADING, List.of(new Suggestion("GX", "GX – grade cannot be assessed"),
				new Suggestion("G1", "G1 – well differentiated"), new Suggestion("G2", "G2 – moderately differentiated"),
				new Suggestion("G3", "G3 – poorly differentiated"), new Suggestion("G4", "G4 – undifferentiated")));
		// MII KDS MTB 2026.0.1 ValueSets (SNOMED CT).
		all.put(TUMORAUSBREITUNG, Arrays.stream(MiiTumorausbreitungWert.values())
			.map(v -> new Suggestion(v.getSnomedCode(), v.getSnomedCode() + " – " + v.getDisplay()))
			.toList());
		all.put(WHO_GRAD_ZNS, Arrays.stream(MiiWhoGradZnsWert.values())
			.map(v -> new Suggestion(v.getSnomedCode(), v.getSnomedCode() + " – " + v.getLabel()))
			.toList());
		return all;
	}

	private static List<Suggestion> plain(String... codes) {
		return Arrays.stream(codes).map(c -> new Suggestion(c, c)).toList();
	}
}
