package de.example.notes.mtbdiagnosis.web;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungWert;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradZnsWert;

/**
 * Value sets offered as input suggestions in the form (MTB-112; MII value sets since MTB-113). A suggestion is only a help: the text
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
		// MII KDS Onkologie 2026.0.3 ValueSets, which the MII KDS MTB 2026.0.1 builds on (MTB-113):
		// mii-vs-onko-tnm-t-kategorie-werte, -n-kategorie-werte, -m-kategorie-werte (system UICC TNM).
		all.put(TNM_T, plain("TX", "T0", "Ta", "Tis", "Tis(LAMN)", "Tis(DCIS)", "Tis(LCIS)", "Tis(Paget)", "Tis(pu)",
				"Tis(pd)", "T1", "T1mi", "T1a", "T1a1", "T1a2", "T1b", "T1b1", "T1b2", "T1c", "T1c1", "T1c2", "T1c3", "T1d",
				"T2", "T2a", "T2a1", "T2a2", "T2b", "T2c", "T2d", "T3", "T3a", "T3b", "T3c", "T3d", "T3e", "T4", "T4a",
				"T4b", "T4c", "T4d", "T4e"));
		all.put(TNM_N, List.of(new Suggestion("NX", "NX"), new Suggestion("N0", "N0"), new Suggestion("N1", "N1"),
				new Suggestion("N1mi", "N1mi – N1(mi)"), new Suggestion("N1a", "N1a"), new Suggestion("N1b", "N1b"),
				new Suggestion("N1c", "N1c"), new Suggestion("N2", "N2"), new Suggestion("N2a", "N2a"),
				new Suggestion("N2b", "N2b"), new Suggestion("N2c", "N2c"), new Suggestion("N3", "N3"),
				new Suggestion("N3a", "N3a"), new Suggestion("N3b", "N3b"), new Suggestion("N3c", "N3c")));
		all.put(TNM_M, plain("M0", "M1", "M1a", "M1b", "M1c", "M1d", "MX"));
		// MII KDS Onkologie 2026.0.3 ValueSet mii-vs-onko-grading (CodeSystem mii-cs-onko-grading).
		all.put(GRADING, List.of(
				new Suggestion("0", "0 – primär erworbene Melanose ohne zelluläre Atypien (nur Melanom der Konjunktiva)"),
				new Suggestion("1", "1 – gut differenziert"), new Suggestion("2", "2 – mäßig differenziert"),
				new Suggestion("3", "3 – schlecht differenziert"), new Suggestion("4", "4 – undifferenziert"),
				new Suggestion("5", "5 – nur für C61, TNM8"), new Suggestion("X", "X – nicht bestimmbar"),
				new Suggestion("L", "L – low grade (G1 oder G2)"), new Suggestion("M", "M – intermediate grade (G2 oder G3)"),
				new Suggestion("H", "H – high grade (G3 oder G4)"), new Suggestion("B", "B – Borderline"),
				new Suggestion("U", "U – unbekannt"), new Suggestion("T", "T – trifft nicht zu")));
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
