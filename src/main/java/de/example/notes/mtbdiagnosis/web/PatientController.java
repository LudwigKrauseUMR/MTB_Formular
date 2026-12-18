package de.example.notes.mtbdiagnosis.web;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.SmartValidator;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.PatientService;
import dev.pcvolkmer.mv64e.model.Patient;
import jakarta.servlet.http.HttpServletResponse;

/**
 * MTB-123: the patient is the top level of the GUI. The patient list is the start page; a patient's page shows its
 * data, its episodes of care and its diagnoses (several of each), and the navigation tree starts at the patient.
 *
 * <p>MTB-124: the patient form (MV64e {@code Patient}: patient data, health insurance, address and managing site)
 * moved here from the diagnosis form: {@code /patients/new} and {@code /patients/{pk}/edit}.
 */
@Controller
@RequestMapping("/patients")
public class PatientController {

	static final String FORM_ATTRIBUTE = "form";

	static final String PATIENT_ID = "patient.id";

	private static final String FORM_VIEW = "patients/form";

	private final PatientService patients;

	private final EpisodeService episodes;

	private final SmartValidator validator;

	public PatientController(PatientService patients, EpisodeService episodes, SmartValidator validator) {
		this.patients = patients;
		this.episodes = episodes;
		this.validator = validator;
	}

	@InitBinder(FORM_ATTRIBUTE)
	void initBinder(WebDataBinder binder) {
		PatientBinding.registerEditors(binder);
	}

	@GetMapping
	String list(Model model) {
		model.addAttribute("patients", patients.findAll());
		return "patients/list";
	}

	@GetMapping("/new")
	String newForm(Model model) {
		model.addAttribute(FORM_ATTRIBUTE, new PatientDataForm(PatientFormSupport.prepareForForm(new Patient())));
		PatientBinding.addReferenceData(model);
		return FORM_VIEW;
	}

	/** Stores a new patient with its data; 400 when the ID is missing or used already, or a value is invalid. */
	@PostMapping
	String create(@ModelAttribute(FORM_ATTRIBUTE) PatientDataForm form, BindingResult result, Model model,
			HttpServletResponse response, RedirectAttributes redirect) {
		String patientId = form.getPatient().getId();
		if (patientId == null || patientId.isBlank()) {
			result.rejectValue(PATIENT_ID, "required", "Patient ID is required.");
		}
		else if (patientId.strip().length() > 255) {
			result.rejectValue(PATIENT_ID, "size", "At most 255 characters.");
		}
		else if (patients.exists(patientId)) {
			result.rejectValue(PATIENT_ID, "exists", "A patient with this ID exists already.");
		}
		if (!valid(form, result, model, response)) {
			return FORM_VIEW;
		}
		Long pk = patients.create(form.getPatient());
		redirect.addFlashAttribute("message", "Patient saved.");
		return "redirect:/patients/" + pk;
	}

	@GetMapping("/{pk}")
	String show(@PathVariable Long pk, Model model) {
		model.addAttribute("patient", patients.get(pk));
		model.addAttribute("episodes", patients.episodes(pk));
		model.addAttribute("diagnoses", patients.diagnoses(pk));
		model.addAttribute("patientNavigation", episodes.patientNavigation(pk));
		return "patients/detail";
	}

	@GetMapping("/{pk}/edit")
	String editForm(@PathVariable Long pk, Model model) {
		model.addAttribute(FORM_ATTRIBUTE, new PatientDataForm(PatientFormSupport.prepareForForm(patients.getData(pk))));
		addEditPage(model, pk);
		return FORM_VIEW;
	}

	/** Saves the patient's data; its ID stays (episodes and diagnoses refer to it). */
	@PostMapping("/{pk}")
	String update(@PathVariable Long pk, @ModelAttribute(FORM_ATTRIBUTE) PatientDataForm form, BindingResult result,
			Model model, HttpServletResponse response, RedirectAttributes redirect) {
		form.getPatient().setId(patients.get(pk).patientId());
		addEditPage(model, pk);
		if (!valid(form, result, model, response)) {
			return FORM_VIEW;
		}
		patients.update(pk, form.getPatient());
		redirect.addFlashAttribute("message", "Patient updated.");
		return "redirect:/patients/" + pk;
	}

	private boolean valid(PatientDataForm form, BindingResult result, Model model, HttpServletResponse response) {
		PatientFormSupport.normalize(form.getPatient());
		validator.validate(form, result);
		if (result.hasErrors()) {
			PatientFormSupport.prepareForForm(form.getPatient());
			PatientBinding.addReferenceData(model);
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return false;
		}
		return true;
	}

	private void addEditPage(Model model, Long pk) {
		model.addAttribute("pk", pk);
		model.addAttribute("patientNavigation", episodes.patientNavigation(pk));
		PatientBinding.addReferenceData(model);
	}
}
