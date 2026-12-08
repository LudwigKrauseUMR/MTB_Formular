package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import de.example.notes.mtbdiagnosis.TestData;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;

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
		Long pk = service.create(TestData.fullDiagnosis("D-1"));

		MtbDiagnosis read = service.get(pk);
		assertThat(read.getId()).isEqualTo("D-1");
		assertThat(read.getPatient().getId()).isEqualTo("P-1");
		assertThat(read.getPatient().getType()).isEqualTo("Patient");
		assertThat(read.getRecordedOn()).isEqualTo(TestData.date(2026, 3, 1));
		assertThat(read.getCode().getCode()).isEqualTo("C34.1");
		assertThat(read.getCode().getVersion()).isEqualTo("2026");
		assertThat(read.getTopography().getSystem()).isEqualTo(TestData.ICDO3_SYSTEM);
		assertThat(read.getType().getHistory()).singleElement().satisfies(t -> {
			assertThat(t.getValue().getCode()).isEqualTo(MtbDiagnosisTypeCoding.CodeEnum.MAIN);
			assertThat(t.getDate()).isEqualTo(TestData.date(2026, 3, 1));
		});
		assertThat(read.getGermlineCodes()).extracting(Coding::getCode).containsExactly("Z80.1");
		assertThat(read.getGrading().getHistory()).singleElement().satisfies(g -> {
			assertThat(g.getDate()).isEqualTo(TestData.date(2026, 3, 2));
			assertThat(g.getCodes()).extracting(Coding::getCode).containsExactly("G3");
		});
		assertThat(read.getStaging().getHistory()).singleElement().satisfies(s -> {
			assertThat(s.getMethod().getCode()).isEqualTo(TumorStagingMethodCoding.CodeEnum.PATHOLOGIC);
			assertThat(s.getTnmClassification().getTumor().getCode()).isEqualTo("T2");
			assertThat(s.getTnmClassification().getNodes().getCode()).isEqualTo("N1");
			assertThat(s.getTnmClassification().getMetastasis().getCode()).isEqualTo("M0");
			assertThat(s.getOtherClassifications()).extracting(Coding::getCode).containsExactly("IIB");
		});
		assertThat(read.getHistology()).singleElement().satisfies(h -> assertThat(h.getId()).isEqualTo("H-1"));
		assertThat(read.getGuidelineTreatmentStatus().getCode())
			.isEqualTo(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum.EXHAUSTED);
		assertThat(read.getNotes()).containsExactly("First note");

		assertThat(service.findAll()).containsOnlyKeys(pk)
			.hasEntrySatisfying(pk, d -> assertThat(d.getId()).isEqualTo("D-1"));
	}

	@Test
	void absentOptionalValuesReadBackAsNull() {
		MtbDiagnosis diagnosis = TestData.fullDiagnosis("D-2");
		diagnosis.getStaging().getHistory().get(0).setTnmClassification(null);
		diagnosis.getStaging().getHistory().get(0).setOtherClassifications(null);
		diagnosis.setGrading(null);
		diagnosis.setGermlineCodes(null);
		diagnosis.setHistology(null);
		diagnosis.setGuidelineTreatmentStatus(null);
		diagnosis.getNotes().add("   ");
		diagnosis.getNotes().add(null);

		MtbDiagnosis read = service.get(service.create(diagnosis));

		assertThat(read.getStaging().getHistory().get(0).getTnmClassification()).isNull();
		assertThat(read.getStaging().getHistory().get(0).getOtherClassifications()).isNull();
		assertThat(read.getGrading()).isNull();
		assertThat(read.getGermlineCodes()).isNull();
		assertThat(read.getHistology()).isNull();
		assertThat(read.getGuidelineTreatmentStatus()).isNull();
		assertThat(read.getNotes()).containsExactly("First note");
	}

	@Test
	void updateReplacesValuesAndLists() {
		Long pk = service.create(TestData.fullDiagnosis("D-3"));
		MtbDiagnosis diagnosis = service.get(pk);
		diagnosis.getType().getHistory()
			.add(TestData.typeEntry(MtbDiagnosisTypeCoding.CodeEnum.SECONDARY, TestData.date(2026, 4, 1)));
		diagnosis.setGrading(null);
		diagnosis.getNotes().set(0, "Changed");

		service.update(pk, diagnosis);

		MtbDiagnosis read = service.get(pk);
		assertThat(read.getType().getHistory()).extracting(t -> t.getValue().getCode())
			.containsExactly(MtbDiagnosisTypeCoding.CodeEnum.MAIN, MtbDiagnosisTypeCoding.CodeEnum.SECONDARY);
		assertThat(read.getGrading()).isNull();
		assertThat(read.getNotes()).containsExactly("Changed");
	}

	@Test
	void duplicateDiagnosisIdIsRejected() {
		Long first = service.create(TestData.fullDiagnosis("D-4"));
		Long second = service.create(TestData.fullDiagnosis("D-5"));

		assertThatThrownBy(() -> service.create(TestData.fullDiagnosis("D-4")))
			.isInstanceOf(DuplicateDiagnosisIdException.class);
		assertThatThrownBy(() -> service.update(second, TestData.fullDiagnosis("D-4")))
			.isInstanceOf(DuplicateDiagnosisIdException.class);
		// Keeping one's own ID on update is fine.
		service.update(first, TestData.fullDiagnosis("D-4"));
	}

	@Test
	void deleteRemovesDiagnosis() {
		Long pk = service.create(TestData.fullDiagnosis("D-6"));

		service.delete(pk);

		assertThat(repository.count()).isZero();
		assertThatThrownBy(() -> service.get(pk)).isInstanceOf(MtbDiagnosisNotFoundException.class);
	}
}
