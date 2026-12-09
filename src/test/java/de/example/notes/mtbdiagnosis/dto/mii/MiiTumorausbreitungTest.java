package de.example.notes.mtbdiagnosis.dto.mii;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class MiiTumorausbreitungTest {

	@Test
	void valueSetHasTheFourSnomedCodesOfRelease2026_0_1() {
		assertThat(MiiTumorausbreitungWert.values()).extracting(MiiTumorausbreitungWert::getSnomedCode)
			.containsExactly("58899004", "255127006", "128462008", "261665006");
		assertThat(MiiTumorausbreitungWert.fromSnomedCode("128462008")).isEqualTo(MiiTumorausbreitungWert.METASTASES);
		assertThatThrownBy(() -> MiiTumorausbreitungWert.fromSnomedCode("1")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void timePointsCarryTheSliceCodesOfTheProfiles() {
		assertThat(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE.getCategoryCode()).isEqualTo("473302008");
		assertThat(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE.getStageTypeCode()).isEqualTo("C19251");
		assertThat(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD.getCategoryCode()).isEqualTo("93771000119109");
		assertThat(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD.getStageTypeSystem()).isEqualTo(MiiMtbRelease.SNOMED);
	}

	@Test
	void completeMeansBothOrNeither() {
		MiiTumorausbreitung t = new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE);
		assertThat(t.isEmpty()).isTrue();
		assertThat(t.isComplete()).isTrue();
		t.setWert(MiiTumorausbreitungWert.UNKNOWN.getSnomedCode());
		assertThat(t.isComplete()).isFalse();
		t.setDatum(LocalDate.of(2026, 1, 1));
		assertThat(t.isComplete()).isTrue();
		assertThat(t.isEmpty()).isFalse();
	}

	@Test
	void slotsMustMatchTheirTimePoint() {
		MiiTumorausbreitung mtb = new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD);
		assertThatThrownBy(() -> new MiiDiagnoseTumorausbreitung(mtb, mtb)).isInstanceOf(IllegalArgumentException.class);
	}
}
