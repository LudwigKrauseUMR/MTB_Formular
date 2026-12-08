package de.example.notes.mtbdiagnosis.web;

import java.util.ArrayList;
import java.util.LinkedHashSet;

import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGrading;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisStaging;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisType;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeHistoryInner;
import dev.pcvolkmer.mv64e.model.Reference;
import dev.pcvolkmer.mv64e.model.TumorGrading;
import dev.pcvolkmer.mv64e.model.TumorStaging;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;
import dev.pcvolkmer.mv64e.model.TumorStagingTnmClassification;

/**
 * Adapts the MV64e DTO {@link MtbDiagnosis} for use as the object behind the diagnosis form.
 *
 * <p>The DTO leaves optional parts {@code null}; the form needs every nested object to exist so each
 * input has a value to show ({@link #prepareForForm}). Before validation and storage, parts the user
 * left empty go back to {@code null} ({@link #normalize}).
 */
final class DiagnosisFormSupport {

	static final String ICD10_SYSTEM = "http://fhir.de/CodeSystem/bfarm/icd-10-gm";
	static final String ICDO3_SYSTEM = "urn:oid:2.16.840.1.113883.6.43.1";
	static final String TNM_SYSTEM = "UICC";
	static final String PATIENT_TYPE = "Patient";

	private DiagnosisFormSupport() {
	}

	/** A new, empty diagnosis with one diagnosis-type row, so the required section is visible. */
	static MtbDiagnosis newDiagnosis() {
		MtbDiagnosis diagnosis = new MtbDiagnosis();
		diagnosis.setType(new MtbDiagnosisType().history(new ArrayList<>()));
		diagnosis.getType().getHistory().add(new MtbDiagnosisTypeHistoryInner());
		return prepareForForm(diagnosis);
	}

	/** Creates every nested object the form shows, with the default code systems prefilled. */
	static MtbDiagnosis prepareForForm(MtbDiagnosis d) {
		if (d.getPatient() == null) {
			d.setPatient(new Reference().type(PATIENT_TYPE));
		}
		if (d.getCode() == null) {
			d.setCode(new Coding().system(ICD10_SYSTEM));
		}
		if (d.getTopography() == null) {
			d.setTopography(new Coding().system(ICDO3_SYSTEM));
		}
		if (d.getGuidelineTreatmentStatus() == null) {
			d.setGuidelineTreatmentStatus(new MtbDiagnosisGuidelineTreatmentStatusCoding());
		}
		if (d.getType() == null) {
			d.setType(new MtbDiagnosisType());
		}
		if (d.getType().getHistory() == null) {
			d.getType().setHistory(new ArrayList<>());
		}
		for (MtbDiagnosisTypeHistoryInner entry : d.getType().getHistory()) {
			if (entry.getValue() == null) {
				entry.setValue(new MtbDiagnosisTypeCoding());
			}
		}
		if (d.getGermlineCodes() == null) {
			d.setGermlineCodes(new LinkedHashSet<>());
		}
		if (d.getGrading() == null) {
			d.setGrading(new MtbDiagnosisGrading());
		}
		if (d.getGrading().getHistory() == null) {
			d.getGrading().setHistory(new ArrayList<>());
		}
		for (TumorGrading grading : d.getGrading().getHistory()) {
			if (grading.getCodes() == null) {
				grading.setCodes(new ArrayList<>());
			}
		}
		if (d.getStaging() == null) {
			d.setStaging(new MtbDiagnosisStaging());
		}
		if (d.getStaging().getHistory() == null) {
			d.getStaging().setHistory(new ArrayList<>());
		}
		d.getStaging().getHistory().forEach(DiagnosisFormSupport::prepareStaging);
		if (d.getHistology() == null) {
			d.setHistology(new ArrayList<>());
		}
		if (d.getNotes() == null) {
			d.setNotes(new ArrayList<>());
		}
		return d;
	}

	private static void prepareStaging(TumorStaging staging) {
		if (staging.getMethod() == null) {
			staging.setMethod(new TumorStagingMethodCoding());
		}
		if (staging.getTnmClassification() == null) {
			staging.setTnmClassification(new TumorStagingTnmClassification());
		}
		TumorStagingTnmClassification tnm = staging.getTnmClassification();
		if (tnm.getTumor() == null) {
			tnm.setTumor(new Coding().system(TNM_SYSTEM));
		}
		if (tnm.getNodes() == null) {
			tnm.setNodes(new Coding().system(TNM_SYSTEM));
		}
		if (tnm.getMetastasis() == null) {
			tnm.setMetastasis(new Coding().system(TNM_SYSTEM));
		}
		if (staging.getOtherClassifications() == null) {
			staging.setOtherClassifications(new ArrayList<>());
		}
	}

	/**
	 * Sets optional parts the user left empty to {@code null}: a TNM classification without any T, N
	 * or M value, and a guideline treatment status without a selected code.
	 */
	static MtbDiagnosis normalize(MtbDiagnosis d) {
		MtbDiagnosisGuidelineTreatmentStatusCoding status = d.getGuidelineTreatmentStatus();
		if (status != null && status.getCode() == null) {
			d.setGuidelineTreatmentStatus(null);
		}
		if (d.getStaging() != null && d.getStaging().getHistory() != null) {
			for (TumorStaging staging : d.getStaging().getHistory()) {
				if (staging != null && isBlank(staging.getTnmClassification())) {
					staging.setTnmClassification(null);
				}
			}
		}
		return d;
	}

	/** True when no T, N or M value was entered (prefilled code systems do not count). */
	static boolean isBlank(TumorStagingTnmClassification tnm) {
		return tnm == null || isBlank(tnm.getTumor()) && isBlank(tnm.getNodes()) && isBlank(tnm.getMetastasis());
	}

	/** True when the user entered nothing in the coding (a prefilled system alone does not count). */
	static boolean isBlank(Coding coding) {
		return coding == null || isEmpty(coding.getCode()) && isEmpty(coding.getDisplay()) && isEmpty(coding.getVersion());
	}

	private static boolean isEmpty(String s) {
		return s == null || s.isBlank();
	}
}
