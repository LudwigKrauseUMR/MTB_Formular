package de.example.notes.mtbdiagnosis.web;

import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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

	/**
	 * The read-only "recommended system" texts of the codings whose code system is defined, keyed by
	 * the form's name for them. The system itself is not an input; it is prefilled from these constants.
	 */
	static final Map<String, String> SYSTEM_HINTS = Map.of(
			"icd10", "ICD-10-GM (" + ICD10_SYSTEM + ")",
			"icdo3", "ICD-O-3-T (" + ICDO3_SYSTEM + ")",
			"tnm", "UICC TNM (" + TNM_SYSTEM + ")");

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
	 * Prepares a submitted diagnosis for validation and storage. Every field is optional (MTB-106), so
	 * what the user left empty becomes {@code null}, and rows with nothing entered are dropped:
	 * <ul>
	 * <li>codings without code and version (display and system are not entered in the form; a prefilled
	 * or kept system alone does not count), a guideline treatment status, diagnosis type or staging
	 * method without a selected code;</li>
	 * <li>type, grading and staging rows, germline codes, other classifications and histology
	 * references without any value.</li>
	 * </ul>
	 */
	static MtbDiagnosis normalize(MtbDiagnosis d) {
		MtbDiagnosisGuidelineTreatmentStatusCoding status = d.getGuidelineTreatmentStatus();
		if (status != null && status.getCode() == null) {
			d.setGuidelineTreatmentStatus(null);
		}
		d.setCode(blankToNull(d.getCode()));
		d.setTopography(blankToNull(d.getTopography()));
		if (d.getType() != null && d.getType().getHistory() != null) {
			List<MtbDiagnosisTypeHistoryInner> types = d.getType().getHistory();
			types.removeIf(Objects::isNull);
			for (MtbDiagnosisTypeHistoryInner entry : types) {
				if (entry.getValue() != null && entry.getValue().getCode() == null) {
					entry.setValue(null);
				}
			}
			types.removeIf(entry -> entry.getValue() == null && entry.getDate() == null);
		}
		if (d.getGrading() != null && d.getGrading().getHistory() != null) {
			List<TumorGrading> gradings = d.getGrading().getHistory();
			gradings.removeIf(Objects::isNull);
			for (TumorGrading grading : gradings) {
				removeBlank(grading.getCodes());
			}
			gradings.removeIf(g -> g.getDate() == null && (g.getCodes() == null || g.getCodes().isEmpty()));
		}
		if (d.getStaging() != null && d.getStaging().getHistory() != null) {
			List<TumorStaging> stagings = d.getStaging().getHistory();
			stagings.removeIf(Objects::isNull);
			stagings.forEach(DiagnosisFormSupport::normalizeStaging);
			stagings.removeIf(s -> s.getDate() == null && s.getMethod() == null && s.getTnmClassification() == null
					&& (s.getOtherClassifications() == null || s.getOtherClassifications().isEmpty()));
		}
		if (d.getGermlineCodes() != null) {
			d.getGermlineCodes().removeIf(DiagnosisFormSupport::isBlank);
		}
		if (d.getHistology() != null) {
			d.getHistology().removeIf(r -> r == null || isEmpty(r.getId()) && isEmpty(r.getType()));
		}
		return d;
	}

	private static void normalizeStaging(TumorStaging staging) {
		if (staging.getMethod() != null && staging.getMethod().getCode() == null) {
			staging.setMethod(null);
		}
		TumorStagingTnmClassification tnm = staging.getTnmClassification();
		if (tnm != null) {
			tnm.setTumor(blankToNull(tnm.getTumor()));
			tnm.setNodes(blankToNull(tnm.getNodes()));
			tnm.setMetastasis(blankToNull(tnm.getMetastasis()));
			if (isBlank(tnm)) {
				staging.setTnmClassification(null);
			}
		}
		removeBlank(staging.getOtherClassifications());
	}

	/** True when no T, N or M value was entered (prefilled code systems do not count). */
	static boolean isBlank(TumorStagingTnmClassification tnm) {
		return tnm == null || isBlank(tnm.getTumor()) && isBlank(tnm.getNodes()) && isBlank(tnm.getMetastasis());
	}

	/**
	 * True when the user entered nothing in the coding. Only code and version are entered in the form;
	 * display and system are carried along unchanged and do not count.
	 */
	static boolean isBlank(Coding coding) {
		return coding == null || isEmpty(coding.getCode()) && isEmpty(coding.getVersion());
	}

	private static Coding blankToNull(Coding coding) {
		return isBlank(coding) ? null : coding;
	}

	private static void removeBlank(List<Coding> codings) {
		if (codings != null) {
			codings.removeIf(DiagnosisFormSupport::isBlank);
		}
	}

	private static boolean isEmpty(String s) {
		return s == null || s.isBlank();
	}

	/** MTB-128: the reference data of the diagnosis form (code lists, labels, system hints, value suggestions). */
	static void addReferenceData(org.springframework.ui.Model model) {
		model.addAttribute("typeCodes", DiagnosisTypeCode.values());
		model.addAttribute("guidelineStatuses", GuidelineTreatmentStatusCode.values());
		model.addAttribute("stagingMethods", StagingMethodCode.values());
		model.addAttribute("typeLabels", PatientBinding.labels(DiagnosisTypeCode.values()));
		model.addAttribute("guidelineLabels", PatientBinding.labels(GuidelineTreatmentStatusCode.values()));
		model.addAttribute("stagingLabels", PatientBinding.labels(StagingMethodCode.values()));
		model.addAttribute("systemHints", SYSTEM_HINTS);
		model.addAttribute("suggestions", ValueSuggestions.ALL);
	}
}
