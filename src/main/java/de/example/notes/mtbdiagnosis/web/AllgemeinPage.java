package de.example.notes.mtbdiagnosis.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.server.ResponseStatusException;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartsForm;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import dev.pcvolkmer.mv64e.model.Patient;

/**
 * MTB-127/MTB-128: the model of the Allgemein page of a Molekulares Tumorboard (episode of care): its own fields, the
 * forms of Einwilligung, Vortherapie, ECOG and Probe, and the form of every diagnosis, one below the other. Used by
 * {@link EpisodeController} and {@link MtbDiagnosisController}: a form posted from this page that is shown again
 * (row action, validation errors) is put into the model with its BindingResult first; {@link #fill} adds everything
 * else as stored.
 */
final class AllgemeinPage {

	static final String VIEW = "episodes/allgemein";

	/** Value of the {@code back} parameter of the forms on the Allgemein page. */
	static final String BACK = "allgemein";

	/** Model attribute of the Tumorboard's own fields (EpisodeForm). */
	static final String TUMORBOARD_FORM = "tumorboardForm";

	private AllgemeinPage() {
	}

	/** Whether a form was sent from the Allgemein page; 400 for any other {@code back} value. */
	static boolean isBack(String back) {
		if (back == null || back.isBlank()) {
			return false;
		}
		if (!BACK.equals(back)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown return page '" + back + "'");
		}
		return true;
	}

	/** The URL of the Allgemein page of episode {@code episodePk}, at {@code anchor} (may be null). */
	static String url(Long episodePk, String anchor) {
		return "/episodes/" + episodePk + "/allgemein" + (anchor == null ? "" : "#" + anchor);
	}

	/** Model attribute of a part's rows. */
	static String partsAttribute(EpisodePartType type) {
		return "parts_" + type.name().toLowerCase(Locale.ROOT);
	}

	/** Model attribute of a diagnosis' form. */
	static String diagnosisAttribute(Long diagnosisPk) {
		return "diagnosisForm_" + diagnosisPk;
	}

	/** Prefix of the section ids of a diagnosis' form, also its anchor ({@code diagnosis-<pk>}). */
	static String diagnosisPrefix(Long diagnosisPk) {
		return "diagnosis-" + diagnosisPk + "-";
	}

	/** Puts a form posted from this page into the model, with its errors, so {@link #fill} keeps it. */
	static void keep(Model model, String attribute, Object form, BindingResult result) {
		model.addAttribute(attribute, form);
		model.addAttribute(BindingResult.MODEL_KEY_PREFIX + attribute, result);
	}

	/** Fills the model of the Allgemein page of episode {@code episodePk}; attributes already there are kept. */
	static void fill(Model model, Long episodePk, EpisodeService episodes, MtbDiagnosisService diagnoses) {
		EpisodeNavigation navigation = episodes.navigation(episodePk);
		model.addAttribute("pk", episodePk);
		model.addAttribute("navigation", navigation);
		model.addAttribute("patientNavigation", episodes.patientNavigation(navigation.patientId()));
		if (!model.containsAttribute(TUMORBOARD_FORM)) {
			model.addAttribute(TUMORBOARD_FORM, episodes.get(episodePk));
		}
		model.addAttribute("allgemeinTypes", EpisodePartType.ALLGEMEIN);
		for (EpisodePartType type : EpisodePartType.ALLGEMEIN) {
			if (!model.containsAttribute(partsAttribute(type))) {
				model.addAttribute(partsAttribute(type), new EpisodePartsForm(episodes.getParts(episodePk, type)));
			}
		}
		List<Diagnosis> shown = new ArrayList<>();
		for (EpisodeNavigation.DiagnosisLink link : navigation.diagnoses()) {
			String attribute = diagnosisAttribute(link.pk());
			if (!model.containsAttribute(attribute)) {
				dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis = diagnoses.get(link.pk());
				String patientId = diagnosis.getPatient() == null ? null : diagnosis.getPatient().getId();
				PatientDiagnosisForm form = new PatientDiagnosisForm(new Patient().id(patientId),
						DiagnosisFormSupport.prepareForForm(diagnosis), diagnoses.getTumorausbreitung(link.pk()),
						diagnoses.getWhoGradZns(link.pk()));
				// The form's values print with the diagnosis form's editors (dates as yyyy-MM-dd, codes as codes),
				// as on the form's own page; without them a date input would show nothing and saving would clear it.
				WebDataBinder binder = new WebDataBinder(form, attribute);
				MtbDiagnosisController.registerEditors(binder);
				keep(model, attribute, form, binder.getBindingResult());
			}
			shown.add(new Diagnosis(link.pk(), link.label(), attribute, diagnosisPrefix(link.pk())));
		}
		model.addAttribute("allgemeinDiagnoses", shown);
		DiagnosisFormSupport.addReferenceData(model);
	}

	/** A diagnosis on the Allgemein page: its key, label, form attribute and section id prefix. */
	public record Diagnosis(Long pk, String label, String formName, String idPrefix) {
	}
}
