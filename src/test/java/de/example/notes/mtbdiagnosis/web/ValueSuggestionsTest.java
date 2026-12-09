package de.example.notes.mtbdiagnosis.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/** The suggestion lists are the MII KDS Onkologie 2026.0.3 value sets (MTB-113). */
class ValueSuggestionsTest {

	private static List<String> codes(String valueSet) {
		return ValueSuggestions.ALL.get(valueSet).stream().map(ValueSuggestions.Suggestion::value).toList();
	}

	@Test
	void tnmListsAreTheMiiTnmCategoryValueSets() {
		assertThat(codes(ValueSuggestions.TNM_T)).hasSize(42)
			.startsWith("TX", "T0", "Ta", "Tis", "Tis(LAMN)")
			.contains("T1mi", "T1c3", "T2d", "T3e")
			.endsWith("T4d", "T4e");
		assertThat(codes(ValueSuggestions.TNM_N)).containsExactly("NX", "N0", "N1", "N1mi", "N1a", "N1b", "N1c", "N2",
				"N2a", "N2b", "N2c", "N3", "N3a", "N3b", "N3c");
		assertThat(codes(ValueSuggestions.TNM_M)).containsExactly("M0", "M1", "M1a", "M1b", "M1c", "M1d", "MX");
	}

	@Test
	void gradingListIsTheMiiGradingValueSet() {
		assertThat(codes(ValueSuggestions.GRADING)).containsExactly("0", "1", "2", "3", "4", "5", "X", "L", "M", "H",
				"B", "U", "T");
	}

	@Test
	void everyListHasDistinctValues() {
		ValueSuggestions.ALL.forEach((name, list) -> assertThat(codes(name)).as(name).doesNotHaveDuplicates().isNotEmpty());
	}
}
