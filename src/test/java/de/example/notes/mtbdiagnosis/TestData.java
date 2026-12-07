package de.example.notes.mtbdiagnosis;

import java.time.LocalDate;

import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import de.example.notes.mtbdiagnosis.dto.CodingForm;
import de.example.notes.mtbdiagnosis.dto.GradingEntryForm;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisForm;
import de.example.notes.mtbdiagnosis.dto.ReferenceForm;
import de.example.notes.mtbdiagnosis.dto.StagingEntryForm;
import de.example.notes.mtbdiagnosis.dto.TypeEntryForm;

public final class TestData {

	private TestData() {
	}

	/** A form with every field of MtbDiagnosis filled in. */
	public static MtbDiagnosisForm fullForm(String id) {
		MtbDiagnosisForm form = new MtbDiagnosisForm();
		form.setId(id);
		form.setPatient(new ReferenceForm("P-1", "Patient One", "urn:patients", "Patient"));
		form.setRecordedOn(LocalDate.of(2026, 3, 1));
		form.setCode(new CodingForm("C34.1", "Bronchialkarzinom Oberlappen", MtbDiagnosisForm.ICD10_SYSTEM, "2026"));
		form.setTopography(new CodingForm("C34.1", "Oberlappen", MtbDiagnosisForm.ICDO3_SYSTEM, null));
		form.getTypeHistory().add(new TypeEntryForm(DiagnosisTypeCode.MAIN, LocalDate.of(2026, 3, 1)));
		form.getGermlineCodes().add(new CodingForm("Z80.1", null, MtbDiagnosisForm.ICD10_SYSTEM, null));

		GradingEntryForm grading = new GradingEntryForm();
		grading.setDate(LocalDate.of(2026, 3, 2));
		grading.getCodes().add(new CodingForm("G3", "poorly differentiated", "grading", null));
		form.getGradingHistory().add(grading);

		StagingEntryForm staging = new StagingEntryForm();
		staging.setDate(LocalDate.of(2026, 3, 3));
		staging.setMethod(StagingMethodCode.PATHOLOGIC);
		staging.getTnmClassification().getTumor().setCode("T2");
		staging.getTnmClassification().getNodes().setCode("N1");
		staging.getTnmClassification().getMetastasis().setCode("M0");
		staging.getOtherClassifications().add(new CodingForm("IIB", "UICC stage", "UICC", "8"));
		form.getStagingHistory().add(staging);

		form.getHistology().add(new ReferenceForm("H-1", "Histology report", null, "HistologyReport"));
		form.setGuidelineTreatmentStatus(GuidelineTreatmentStatusCode.EXHAUSTED);
		form.getNotes().add("First note");
		return form;
	}
}
