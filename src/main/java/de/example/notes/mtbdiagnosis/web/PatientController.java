package de.example.notes.mtbdiagnosis.web;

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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import de.example.notes.mtbdiagnosis.dto.patient.PatientForm;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.PatientService;
import jakarta.servlet.http.HttpServletResponse;

/**
 * MTB-123: the patient is the top level of the GUI. The patient list is the start page; a patient's page shows its
 * data and its episodes of care (one or more), and the navigation tree starts at the patient.
 */
@Controller
@RequestMapping("/patients")
public class PatientController {

	static final String FORM_ATTRIBUTE = "form";

	private static final String FORM_VIEW = "patients/form";

	private final PatientService patients;

	private final EpisodeService episodes;

	public PatientController(PatientService patients, EpisodeService episodes) {
		this.patients = patients;
		this.episodes = episodes;
	}

	@InitBinder(FORM_ATTRIBUTE)
	void initBinder(WebDataBinder binder) {
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
	}

	@GetMapping
	String list(Model model) {
		model.addAttribute("patients", patients.findAll());
		return "patients/list";
	}

	@GetMapping("/new")
	String newForm(Model model) {
		model.addAttribute(FORM_ATTRIBUTE, new PatientForm());
		return FORM_VIEW;
	}

	/** Stores a new patient with its ID; 400 when the ID is missing, too long or already used. */
	@PostMapping
	String create(@Validated @ModelAttribute(FORM_ATTRIBUTE) PatientForm form, BindingResult result,
			HttpServletResponse response, RedirectAttributes redirect) {
		if (!result.hasFieldErrors("patientId") && patients.exists(form.getPatientId())) {
			result.rejectValue("patientId", "exists", "A patient with this ID exists already.");
		}
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return FORM_VIEW;
		}
		Long pk = patients.create(form);
		redirect.addFlashAttribute("message", "Patient saved.");
		return "redirect:/patients/" + pk;
	}

	@GetMapping("/{pk}")
	String show(@PathVariable Long pk, Model model) {
		model.addAttribute("patient", patients.get(pk));
		model.addAttribute("episodes", patients.episodes(pk));
		model.addAttribute("patientNavigation", episodes.patientNavigation(pk));
		return "patients/detail";
	}
}
