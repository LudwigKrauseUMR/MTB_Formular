package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import de.example.notes.mtbdiagnosis.TestData;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungWert;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungZeitpunkt;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradZnsWert;
import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeHistoryInner;
import dev.pcvolkmer.mv64e.model.Patient;
import dev.pcvolkmer.mv64e.model.Reference;
import dev.pcvolkmer.mv64e.model.TumorStaging;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;

/** Persists through the real H2 database (no surrounding test transaction, so lazy loading is exercised). */
@SpringBootTest
class MtbDiagnosisServiceTest {

	static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

	@Autowired
	MtbDiagnosisService service;

	@Autowired
	MtbDiagnosisRepository repository;

	@Autowired
	MtbPatientRepository patients;

	@Autowired
	EpisodeOfCareRepository episodeRepository;

	/** Creates the diagnosis with a patient that has only the diagnosis' patient ID. */
	Long create(MtbDiagnosis diagnosis) {
		return service.create(TestData.patientFor(diagnosis), diagnosis, new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());
	}

	@BeforeEach
	void clean() {
		repository.deleteAll();
		episodeRepository.deleteAll();
		patients.deleteAll();
	}

	@Test
	void createAndReadBackAllFields() {
		Long pk = create(TestData.fullDiagnosis("D-1"));

		MtbDiagnosis read = service.get(pk);
		assertThat(read.getId()).as("generated, the given ID is ignored").matches(UUID_PATTERN);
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
			.hasEntrySatisfying(pk, d -> assertThat(d.getId()).isEqualTo(read.getId()));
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

		MtbDiagnosis read = service.get(create(diagnosis));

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
		Long pk = create(TestData.fullDiagnosis("D-3"));
		MtbDiagnosis diagnosis = service.get(pk);
		String generatedId = diagnosis.getId();
		diagnosis.setId("CHANGED");
		diagnosis.getType().getHistory()
			.add(TestData.typeEntry(MtbDiagnosisTypeCoding.CodeEnum.SECONDARY, TestData.date(2026, 4, 1)));
		diagnosis.setGrading(null);
		diagnosis.getNotes().set(0, "Changed");

		service.update(pk, TestData.patientFor(diagnosis), diagnosis, new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());

		MtbDiagnosis read = service.get(pk);
		assertThat(read.getType().getHistory()).extracting(t -> t.getValue().getCode())
			.containsExactly(MtbDiagnosisTypeCoding.CodeEnum.MAIN, MtbDiagnosisTypeCoding.CodeEnum.SECONDARY);
		assertThat(read.getGrading()).isNull();
		assertThat(read.getNotes()).containsExactly("Changed");
		assertThat(read.getId()).as("the diagnosis ID never changes").isEqualTo(generatedId);
	}

	@Test
	void everyDiagnosisGetsItsOwnGeneratedId() {
		MtbDiagnosis first = service.get(create(TestData.fullDiagnosis("SAME")));
		MtbDiagnosis second = service.get(create(TestData.fullDiagnosis("SAME")));

		assertThat(first.getId()).matches(UUID_PATTERN);
		assertThat(second.getId()).matches(UUID_PATTERN).isNotEqualTo(first.getId());
	}

	@Test
	void diagnosisWithOnlyPatientIdIsStored() {
		MtbDiagnosis minimal = new MtbDiagnosis();
		minimal.setPatient(new Reference().id("P-9"));

		MtbDiagnosis read = service.get(create(minimal));

		assertThat(read.getPatient().getId()).isEqualTo("P-9");
		assertThat(read.getRecordedOn()).isNull();
		assertThat(read.getCode()).isNull();
		assertThat(read.getTopography()).isNull();
		assertThat(read.getType().getHistory()).isEmpty();
	}

	@Test
	void rowsWithMissingValuesAreStored() {
		MtbDiagnosis diagnosis = TestData.fullDiagnosis("D-8");
		diagnosis.getType().getHistory().add(new MtbDiagnosisTypeHistoryInner().date(TestData.date(2026, 5, 1)));
		diagnosis.getGrading().getHistory().get(0).setDate(null);
		TumorStaging staging = diagnosis.getStaging().getHistory().get(0);
		staging.setMethod(null);
		staging.setDate(null);
		staging.getTnmClassification().setNodes(null);
		staging.getTnmClassification().setMetastasis(null);

		MtbDiagnosis read = service.get(create(diagnosis));

		assertThat(read.getType().getHistory()).hasSize(2)
			.last()
			.satisfies(t -> assertThat(t.getValue()).isNull());
		assertThat(read.getGrading().getHistory().get(0).getDate()).isNull();
		TumorStaging readStaging = read.getStaging().getHistory().get(0);
		assertThat(readStaging.getMethod()).isNull();
		assertThat(readStaging.getDate()).isNull();
		assertThat(readStaging.getTnmClassification().getTumor().getCode()).isEqualTo("T2");
		assertThat(readStaging.getTnmClassification().getNodes()).isNull();
		assertThat(readStaging.getTnmClassification().getMetastasis()).isNull();
	}

	@Test
	void deleteRemovesDiagnosis() {
		Long pk = create(TestData.fullDiagnosis("D-6"));

		service.delete(pk);

		assertThat(repository.count()).isZero();
		assertThatThrownBy(() -> service.get(pk)).isInstanceOf(MtbDiagnosisNotFoundException.class);
	}

	// --- MTB-108: patients ---------------------------------------------------------------------------

	@Test
	void createStoresPatientAndLinksDiagnosis() {
		MtbDiagnosis diagnosis = TestData.fullDiagnosis("D-10");
		diagnosis.setPatient(null);
		Long pk = service.create(TestData.fullPatient("P-10"), diagnosis, new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());

		assertThat(service.get(pk).getPatient().getId()).isEqualTo("P-10");
		assertThat(service.get(pk).getPatient().getType()).isEqualTo("Patient");
		Patient read = service.getPatient("P-10");
		assertThat(read).usingRecursiveComparison().isEqualTo(TestData.fullPatient("P-10"));
	}

	@Test
	void patientIsSharedByDiagnosesAndUpdatedBySave() {
		Long first = service.create(TestData.fullPatient("P-11"), TestData.fullDiagnosis("A"), new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());
		Patient changed = TestData.fullPatient("P-11");
		changed.setAddress(null);
		changed.getAge().setValue(new java.math.BigDecimal("66.5"));
		Long second = service.create(changed, TestData.fullDiagnosis("B"), new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());

		assertThat(patients.count()).isEqualTo(1);
		Patient read = service.getPatient("P-11");
		assertThat(read.getAddress()).isNull();
		assertThat(read.getAge().getValue()).isEqualByComparingTo("66.5");

		service.delete(first);
		assertThat(patients.findByPatientId("P-11")).as("still used by the second diagnosis").isPresent();
		service.delete(second);
		assertThat(patients.findByPatientId("P-11")).as("no diagnosis left").isEmpty();
	}

	@Test
	void changingThePatientIdMovesTheDiagnosisAndRemovesTheUnusedPatient() {
		Long pk = service.create(TestData.fullPatient("OLD"), TestData.fullDiagnosis("D-12"), new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());

		service.update(pk, TestData.fullPatient("NEW"), service.get(pk), service.getTumorausbreitung(pk), service.getWhoGradZns(pk));

		assertThat(service.get(pk).getPatient().getId()).isEqualTo("NEW");
		assertThat(patients.findByPatientId("OLD")).isEmpty();
		assertThat(patients.findByPatientId("NEW")).isPresent();
	}

	@Test
	void patientWithoutStoredDataHasOnlyItsId() {
		assertThat(service.getPatient("UNKNOWN")).usingRecursiveComparison().isEqualTo(new Patient().id("UNKNOWN"));
		assertThat(service.getPatient(null).getId()).isNull();
	}

	@Test
	void storesAndReplacesTumorausbreitung() {
		MiiDiagnoseTumorausbreitung given = new MiiDiagnoseTumorausbreitung(
				new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, java.time.LocalDate.of(2025, 6, 1),
						MiiTumorausbreitungWert.LOCAL_TUMOR_SPREAD),
				new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD, java.time.LocalDate.of(2026, 2, 1),
						MiiTumorausbreitungWert.METASTASES));
		Long pk = service.create(TestData.fullPatient("P-20"), TestData.fullDiagnosis("x"), given, new MiiWhoGradTumorZns());

		MiiDiagnoseTumorausbreitung stored = service.getTumorausbreitung(pk);
		assertThat(stored.getErstdiagnose().getWert()).isEqualTo("255127006");
		assertThat(stored.getErstdiagnose().getDatum()).isEqualTo(java.time.LocalDate.of(2025, 6, 1));
		assertThat(stored.getMolekularesTumorboard().getWert()).isEqualTo("128462008");

		service.update(pk, TestData.fullPatient("P-20"), service.get(pk), new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());

		assertThat(service.getTumorausbreitung(pk).getErstdiagnose().isEmpty()).isTrue();
		assertThat(service.getTumorausbreitung(pk).getMolekularesTumorboard().isEmpty()).isTrue();
	}

	@Test
	void storesAndClearsWhoGradZns() {
		Long pk = service.create(TestData.fullPatient("P-30"), TestData.fullDiagnosis("x"), new MiiDiagnoseTumorausbreitung(),
				new MiiWhoGradTumorZns(MiiWhoGradZnsWert.GRADE_II));

		assertThat(service.getWhoGradZns(pk).getGrad()).isEqualTo("396923008");

		service.update(pk, TestData.fullPatient("P-30"), service.get(pk), service.getTumorausbreitung(pk),
				new MiiWhoGradTumorZns());

		assertThat(service.getWhoGradZns(pk).isEmpty()).isTrue();
	}

	@Test
	void storesCodesOutsideTheValueSetsAsEntered() {
		MiiDiagnoseTumorausbreitung given = new MiiDiagnoseTumorausbreitung(
				new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, java.time.LocalDate.of(2025, 6, 1),
						"399537006"),
				new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD));
		Long pk = service.create(TestData.fullPatient("P-40"), TestData.fullDiagnosis("x"), given,
				new MiiWhoGradTumorZns("grade 2-3"));

		assertThat(service.getTumorausbreitung(pk).getErstdiagnose().getWert()).isEqualTo("399537006");
		assertThat(service.getTumorausbreitung(pk).getErstdiagnose().getWertAusValueSet()).isNull();
		assertThat(service.getWhoGradZns(pk).getGrad()).isEqualTo("grade 2-3");
	}
}
