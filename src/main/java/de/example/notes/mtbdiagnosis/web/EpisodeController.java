package de.example.notes.mtbdiagnosis.web;

import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartsForm;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;
import de.example.notes.mtbdiagnosis.dto.patient.PatientNavigation;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.PartValues;
import jakarta.servlet.http.HttpServletResponse;

/**
 * MTB-122: the MTB episode of care ({@code MTB_EpisodeOfCare}) is the main input. Its own form holds the patient and
 * Anmeldedatum; each first-degree part ({@link EpisodePartType}) has a simple form with one string field per model
 * attribute and add/remove buttons for its entries. Diagnoses keep their full form ({@link MtbDiagnosisController}).
 */
@Controller
@RequestMapping("/episodes")
public class EpisodeController {

	static final String FORM_ATTRIBUTE = "form";

	static final String PARTS_ATTRIBUTE = "parts";

	private static final String LIST_VIEW = "episodes/list";
	private static final String FORM_VIEW = "episodes/form";
	private static final String DETAIL_VIEW = "episodes/detail";
	private static final String PARTS_VIEW = "episodes/parts";

	/** MTB-127: one scrollable page with the Tumorboard's fields, Einwilligung, Vortherapie, ECOG, Probe and Diagnosen. */
	private static final String ALLGEMEIN_VIEW = "episodes/allgemein";

	/** MTB-127: value of the {@code back} parameter of forms on the Allgemein page. */
	static final String BACK_ALLGEMEIN = "allgemein";

	private final EpisodeService service;

	private final MtbDiagnosisService diagnoses;

	public EpisodeController(EpisodeService service, MtbDiagnosisService diagnoses) {
		this.service = service;
		this.diagnoses = diagnoses;
	}

	@InitBinder({ FORM_ATTRIBUTE, PARTS_ATTRIBUTE })
	void initBinder(WebDataBinder binder) {
		// Empty inputs become null, so optional fields are not stored as "".
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
	}

	@GetMapping
	String list(Model model) {
		model.addAttribute("episodes", service.findAll());
		return LIST_VIEW;
	}

	/** New episode; {@code ?patient=<key>} (MTB-123) enters it for that patient, whose ID is then fixed. */
	@GetMapping("/new")
	String newForm(@RequestParam(name = "patient", required = false) Long patientPk, Model model) {
		EpisodeForm form = new EpisodeForm();
		if (patientPk != null) {
			PatientNavigation patient = service.patientNavigation(patientPk);
			form.setPatientId(patient.patientId());
			model.addAttribute("patientNavigation", patient);
			model.addAttribute("forPatient", patientPk);
		}
		model.addAttribute(FORM_ATTRIBUTE, form);
		return FORM_VIEW;
	}

	@PostMapping
	String create(@Validated @ModelAttribute(FORM_ATTRIBUTE) EpisodeForm form, BindingResult result,
			HttpServletResponse response, RedirectAttributes redirect) {
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return FORM_VIEW;
		}
		Long pk = service.create(form);
		redirect.addFlashAttribute("message", "Molekulares Tumorboard saved.");
		return "redirect:/episodes/" + pk;
	}

	@GetMapping("/{pk}")
	String show(@PathVariable Long pk, Model model) {
		model.addAttribute("pk", pk);
		model.addAttribute("episode", service.get(pk));
		addEpisode(model, pk);
		model.addAttribute("partTypes", EpisodePartType.values());
		return DETAIL_VIEW;
	}

	/**
	 * MTB-127: the Allgemein page: the Molekulares Tumorboard's own fields and every entry of Einwilligung,
	 * Vortherapie, ECOG and Probe (as forms) and of every diagnosis (read-only, with links to edit), one below the
	 * other.
	 */
	@GetMapping("/{pk}/allgemein")
	String allgemein(@PathVariable Long pk, Model model) {
		model.addAttribute(FORM_ATTRIBUTE, service.get(pk));
		addAllgemeinPage(model, pk, null, null, null);
		return ALLGEMEIN_VIEW;
	}

	@GetMapping("/{pk}/edit")
	String editForm(@PathVariable Long pk, Model model) {
		model.addAttribute(FORM_ATTRIBUTE, service.get(pk));
		addEpisode(model, pk);
		return FORM_VIEW;
	}

	/** Saves the episode's own fields; its patient cannot be changed (diagnoses and parts belong to it). */
	@PostMapping("/{pk}")
	String update(@PathVariable Long pk, @ModelAttribute(FORM_ATTRIBUTE) EpisodeForm form, BindingResult result,
			@RequestParam(required = false) String back, Model model, HttpServletResponse response,
			RedirectAttributes redirect) {
		form.setPatientId(service.get(pk).getPatientId());
		// MTB-127: the Tumorboard's fields are also edited on the Allgemein page.
		boolean allgemein = isAllgemein(back, EpisodePartType.EINWILLIGUNG);
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			if (allgemein) {
				addAllgemeinPage(model, pk, null, null, null);
				return ALLGEMEIN_VIEW;
			}
			addEpisode(model, pk);
			return FORM_VIEW;
		}
		service.update(pk, form);
		redirect.addFlashAttribute("message", "Molekulares Tumorboard updated.");
		return allgemein ? "redirect:/episodes/" + pk + "/allgemein#tumorboard" : "redirect:/episodes/" + pk;
	}

	/** The simple form of one part type, e.g. {@code /episodes/3/parts/vortherapie}; 404 for an unknown type. */
	@GetMapping("/{pk}/parts/{slug}")
	String partsForm(@PathVariable Long pk, @PathVariable String slug, Model model) {
		EpisodePartType type = partType(slug);
		model.addAttribute(PARTS_ATTRIBUTE, new EpisodePartsForm(service.getParts(pk, type)));
		addPartsPage(model, pk, type);
		return PARTS_VIEW;
	}

	/**
	 * The part form's buttons: {@code action=add} adds an empty entry, {@code remove:<i>} removes entry {@code i}
	 * (both show the form again, nothing is saved), {@code save} checks every value against its field kind and stores
	 * all entries (400 with the form when a value does not fit).
	 */
	@PostMapping("/{pk}/parts/{slug}")
	String saveParts(@PathVariable Long pk, @PathVariable String slug,
			@ModelAttribute(PARTS_ATTRIBUTE) EpisodePartsForm form, BindingResult result,
			@RequestParam(defaultValue = "save") String action, @RequestParam(required = false) String back,
			Model model, HttpServletResponse response, RedirectAttributes redirect) {
		EpisodePartType type = partType(slug);
		// MTB-127: forms on the Allgemein page come back to it (at their section).
		boolean allgemein = isAllgemein(back, type);
		String view = allgemein ? ALLGEMEIN_VIEW : PARTS_VIEW;
		if (allgemein) {
			model.addAttribute(FORM_ATTRIBUTE, service.get(pk));
			addAllgemeinPage(model, pk, type, form, result);
		}
		else {
			addPartsPage(model, pk, type);
		}
		List<EpisodePartRow> rows = form.getRows();
		if ("add".equals(action)) {
			rows.add(new EpisodePartRow());
			return view;
		}
		if (action.startsWith("remove:")) {
			rows.remove(rowIndex(rows, action.substring("remove:".length())));
			return view;
		}
		if (!"save".equals(action)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown form action '" + action + "'");
		}
		validate(type, rows, result);
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return view;
		}
		service.saveParts(pk, type, rows);
		redirect.addFlashAttribute("message", type.getLabel() + " saved.");
		return allgemein ? "redirect:/episodes/" + pk + "/allgemein#" + slug : "redirect:/episodes/" + pk + "/parts/" + slug;
	}

	/** MTB-127: whether a part form was sent from the Allgemein page (only for its parts). */
	private static boolean isAllgemein(String back, EpisodePartType type) {
		if (back == null || back.isBlank()) {
			return false;
		}
		if (!BACK_ALLGEMEIN.equals(back) || !type.isAllgemein()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown return page '" + back + "'");
		}
		return true;
	}

	/**
	 * MTB-127: the model of the Allgemein page. Each part's rows are in attribute {@code parts_<slug>}; the part
	 * {@code posted} (with its {@code postedForm} and {@code postedResult}, from a part form on this page) shows the
	 * posted rows and errors instead of the stored ones. Diagnoses are shown read-only with their content.
	 */
	private void addAllgemeinPage(Model model, Long pk, EpisodePartType posted, EpisodePartsForm postedForm,
			BindingResult postedResult) {
		addEpisode(model, pk);
		model.addAttribute("allgemeinTypes", EpisodePartType.ALLGEMEIN);
		for (EpisodePartType type : EpisodePartType.ALLGEMEIN) {
			String name = partsAttribute(type);
			if (type == posted) {
				model.addAttribute(name, postedForm);
				model.addAttribute(BindingResult.MODEL_KEY_PREFIX + name, postedResult);
			}
			else {
				model.addAttribute(name, new EpisodePartsForm(service.getParts(pk, type)));
			}
		}
		List<AllgemeinDiagnosis> shown = new ArrayList<>();
		for (EpisodeNavigation.DiagnosisLink link : ((EpisodeNavigation) model.getAttribute("navigation")).diagnoses()) {
			shown.add(new AllgemeinDiagnosis(link.pk(), link.label(), diagnoses.get(link.pk()),
					diagnoses.getTumorausbreitung(link.pk()), diagnoses.getWhoGradZns(link.pk())));
		}
		model.addAttribute("allgemeinDiagnoses", shown);
		model.addAttribute("typeLabels", PatientBinding.labels(DiagnosisTypeCode.values()));
		model.addAttribute("guidelineLabels", PatientBinding.labels(GuidelineTreatmentStatusCode.values()));
		model.addAttribute("stagingLabels", PatientBinding.labels(StagingMethodCode.values()));
	}

	/** MTB-127: the model attribute of a part's rows on the Allgemein page. */
	static String partsAttribute(EpisodePartType type) {
		return "parts_" + type.name().toLowerCase(java.util.Locale.ROOT);
	}

	/** MTB-127: a diagnosis shown on the Allgemein page with its MII parts. */
	public record AllgemeinDiagnosis(Long pk, String label, dev.pcvolkmer.mv64e.model.MtbDiagnosis diagnosis,
			MiiDiagnoseTumorausbreitung tumorausbreitung, MiiWhoGradTumorZns whoGradZns) {
	}

	/**
	 * Checks every value against its field (kind, length, dropdown choice, range: {@link PartValues#problem}) and,
	 * MTB-125, the required fields: always required, or required together with another field of the entry.
	 */
	private static void validate(EpisodePartType type, List<EpisodePartRow> rows, BindingResult result) {
		for (int i = 0; i < rows.size(); i++) {
			for (PartField field : type.getFields()) {
				String problem = PartValues.problem(type, field, rows.get(i).getValues());
				if (problem != null) {
					result.rejectValue("rows[" + i + "].values[" + field.key() + "]", "invalid", problem);
				}
			}
		}
	}

	private static int rowIndex(List<EpisodePartRow> rows, String text) {
		try {
			int index = Integer.parseInt(text);
			if (index >= 0 && index < rows.size()) {
				return index;
			}
		}
		catch (NumberFormatException ex) {
			// answered below
		}
		throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Row index '" + text + "' out of range");
	}

	private static EpisodePartType partType(String slug) {
		return EpisodePartType.fromSlug(slug)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown part '" + slug + "'"));
	}

	private void addEpisode(Model model, Long pk) {
		model.addAttribute("pk", pk);
		EpisodeNavigation navigation = service.navigation(pk);
		model.addAttribute("navigation", navigation);
		// MTB-123: the tree's root is the patient with all its episodes.
		model.addAttribute("patientNavigation", service.patientNavigation(navigation.patientId()));
	}

	private void addPartsPage(Model model, Long pk, EpisodePartType type) {
		addEpisode(model, pk);
		model.addAttribute("partType", type);
	}
}
