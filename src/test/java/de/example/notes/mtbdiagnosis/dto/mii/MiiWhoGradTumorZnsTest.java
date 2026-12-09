package de.example.notes.mtbdiagnosis.dto.mii;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MiiWhoGradTumorZnsTest {

	@Test
	void valueSetHasTheFourSnomedCodesOfRelease2026_0_1() {
		assertThat(MiiWhoGradZnsWert.values()).extracting(MiiWhoGradZnsWert::getSnomedCode)
			.containsExactly("396922003", "396923008", "396924002", "396925001");
		assertThat(MiiWhoGradZnsWert.fromSnomedCode("396924002")).isEqualTo(MiiWhoGradZnsWert.GRADE_III);
		assertThatThrownBy(() -> MiiWhoGradZnsWert.fromSnomedCode("1")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void emptyWithoutGrade() {
		assertThat(new MiiWhoGradTumorZns().isEmpty()).isTrue();
		assertThat(new MiiWhoGradTumorZns(MiiWhoGradZnsWert.GRADE_I).isEmpty()).isFalse();
	}
}
