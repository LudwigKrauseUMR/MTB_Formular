package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import de.example.notes.mtbdiagnosis.TestData;
import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import de.example.notes.mtbdiagnosis.dto.CodingForm;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisForm;
import de.example.notes.mtbdiagnosis.dto.TypeEntryForm;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;

/** Persists through the real H2 database (no surrounding test transaction, so lazy loading is exercised). */
@SpringBootTest
class MtbDiagnosisServiceTest {

	@Autowired
	MtbDiagnosisService service;

	@Autowired
	MtbDiagnosisRepository repository;

	@BeforeEach
	void clean() {
		repository.deleteAll();
	}

	@Test
	void createAndReadBackAllFields() {
		Long pk = service.create(TestData.fullForm("D-1"));

		MtbDiagnosisForm read = service.get(pk);
		assertThat(read.getId()).isEqualTo("D-1");
		assertThat(read.getPatient().getId()).isEqualTo("P-1");
		assertThat(read.getPatient().getType()).isEqualTo("Patient");
		assertThat(read.getRecordedOn()).isEqualTo(LocalDate.of(2026, 3, 1));
		assertThat(read.getCode().getCode()).isEqualTo("C34.1");
		assertThat(read.getCode().getVersion()).isEqualTo("2026");
		assertThat(read.getTopography().getSystem()).isEqualTo(MtbDiagnosisForm.ICDO3_SYSTEM);
		assertThat(read.getTypeHistory()).singleElement()
			.satisfies(t -> assertThat(t.getValue()).isEqualTo(DiagnosisTypeCode.MAIN));
		assertThat(read.getGermlineCodes()).extracting(CodingForm::getCode).containsExactly("Z80.1");
		assertThat(read.getGradingHistory()).singleElement().satisfies(g -> {
			assertThat(g.getDate()).isEqualTo(LocalDate.of(2026, 3, 2));
			assertThat(g.getCodes()).extracting(CodingForm::getCode).containsExactly("G3");
		});
		assertThat(read.getStagingHistory()).singleElement().satisfies(s -> {
			assertThat(s.getMethod()).isEqualTo(StagingMethodCode.PATHOLOGIC);
			assertThat(s.getTnmClassification().getTumor().getCode()).isEqualTo("T2");
			assertThat(s.getTnmClassification().getNodes().getCode()).isEqualTo("N1");
			assertThat(s.getTnmClassification().getMetastasis().getCode()).isEqualTo("M0");
			assertThat(s.getOtherClassifications()).extracting(CodingForm::getCode).containsExactly("IIB");
		});
		assertThat(read.getHistology()).singleElement().satisfies(h -> assertThat(h.getId()).isEqualTo("H-1"));
		assertThat(read.getGuidelineTreatmentStatus()).isEqualTo(GuidelineTreatmentStatusCode.EXHAUSTED);
		assertThat(read.getNotes()).containsExactly("First note");

		assertThat(service.findAll()).singleElement()
			.satisfies(s -> assertThat(s.diagnosisId()).isEqualTo("D-1"));
	}

	@Test
	void blankOptionalValuesAreNotStored() {
		MtbDiagnosisForm form = TestData.fullForm("D-2");
		form.getStagingHistory().get(0).getTnmClassification().getTumor().setCode(null);
		form.getStagingHistory().get(0).getTnmClassification().getNodes().setCode(null);
		form.getStagingHistory().get(0).getTnmClassification().getMetastasis().setCode(null);
		form.getNotes().add("   ");

		MtbDiagnosisForm read = service.get(service.create(form));

		assertThat(read.getStagingHistory().get(0).getTnmClassification().isBlank()).isTrue();
		assertThat(read.getNotes()).containsExactly("First note");
	}

	@Test
	void updateReplacesValuesAndLists() {
		Long pk = service.create(TestData.fullForm("D-3"));
		MtbDiagnosisForm form = service.get(pk);
		form.getTypeHistory().add(new TypeEntryForm(DiagnosisTypeCode.SECONDARY, LocalDate.of(2026, 4, 1)));
		form.getGradingHistory().clear();
		form.getNotes().set(0, "Changed");

		service.update(pk, form);

		MtbDiagnosisForm read = service.get(pk);
		assertThat(read.getTypeHistory()).extracting(TypeEntryForm::getValue)
			.containsExactly(DiagnosisTypeCode.MAIN, DiagnosisTypeCode.SECONDARY);
		assertThat(read.getGradingHistory()).isEmpty();
		assertThat(read.getNotes()).containsExactly("Changed");
	}

	@Test
	void duplicateDiagnosisIdIsRejected() {
		Long first = service.create(TestData.fullForm("D-4"));
		Long second = service.create(TestData.fullForm("D-5"));

		assertThatThrownBy(() -> service.create(TestData.fullForm("D-4")))
			.isInstanceOf(DuplicateDiagnosisIdException.class);
		assertThatThrownBy(() -> service.update(second, TestData.fullForm("D-4")))
			.isInstanceOf(DuplicateDiagnosisIdException.class);
		// Keeping one's own ID on update is fine.
		service.update(first, TestData.fullForm("D-4"));
	}

	@Test
	void deleteRemovesDiagnosis() {
		Long pk = service.create(TestData.fullForm("D-6"));

		service.delete(pk);

		assertThat(repository.count()).isZero();
		assertThatThrownBy(() -> service.get(pk)).isInstanceOf(MtbDiagnosisNotFoundException.class);
	}
}
