package de.example.notes.mtbdiagnosis.web;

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

	private final EpisodeService service;

	public EpisodeController(EpisodeService service) {
		this.service = service;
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
		redirect.addFlashAttribute("message", "Episode saved.");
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

	@GetMapping("/{pk}/edit")
	String editForm(@PathVariable Long pk, Model model) {
		model.addAttribute(FORM_ATTRIBUTE, service.get(pk));
		addEpisode(model, pk);
		return FORM_VIEW;
	}

	/** Saves the episode's own fields; its patient cannot be changed (diagnoses and parts belong to it). */
	@PostMapping("/{pk}")
	String update(@PathVariable Long pk, @ModelAttribute(FORM_ATTRIBUTE) EpisodeForm form, BindingResult result,
			Model model, HttpServletResponse response, RedirectAttributes redirect) {
		form.setPatientId(service.get(pk).getPatientId());
		if (result.hasErrors()) {
			addEpisode(model, pk);
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return FORM_VIEW;
		}
		service.update(pk, form);
		redirect.addFlashAttribute("message", "Episode updated.");
		return "redirect:/episodes/" + pk;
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
			@RequestParam(defaultValue = "save") String action, Model model, HttpServletResponse response,
			RedirectAttributes redirect) {
		EpisodePartType type = partType(slug);
		addPartsPage(model, pk, type);
		List<EpisodePartRow> rows = form.getRows();
		if ("add".equals(action)) {
			rows.add(new EpisodePartRow());
			return PARTS_VIEW;
		}
		if (action.startsWith("remove:")) {
			rows.remove(rowIndex(rows, action.substring("remove:".length())));
			return PARTS_VIEW;
		}
		if (!"save".equals(action)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown form action '" + action + "'");
		}
		validate(type, rows, result);
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return PARTS_VIEW;
		}
		service.saveParts(pk, type, rows);
		redirect.addFlashAttribute("message", type.getLabel() + " saved.");
		return "redirect:/episodes/" + pk + "/parts/" + slug;
	}

	private static void validate(EpisodePartType type, List<EpisodePartRow> rows, BindingResult result) {
		for (int i = 0; i < rows.size(); i++) {
			for (PartField field : type.getFields()) {
				String value = rows.get(i).getValues().get(field.key());
				String path = "rows[" + i + "].values[" + field.key() + "]";
				if (value == null || value.isBlank()) {
					continue;
				}
				if (value.strip().length() > field.maxLength()) {
					result.rejectValue(path, "tooLong", field.label() + ": at most " + field.maxLength() + " characters.");
				}
				else if (!PartValues.isValid(field.kind(), value)) {
					result.rejectValue(path, "invalid", field.label() + ": enter a " + field.kind().getHint() + ".");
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
