package de.example.notes.mtbdiagnosis.web;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisForm;
import de.example.notes.mtbdiagnosis.service.DuplicateDiagnosisIdException;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import jakarta.servlet.http.HttpServletResponse;

/** Server-rendered (Thymeleaf) CRUD pages for MTB diagnoses. */
@Controller
@RequestMapping("/mtb-diagnoses")
public class MtbDiagnosisController {

	static final String FORM_ATTRIBUTE = "diagnosis";

	private static final String LIST_VIEW = "mtb-diagnoses/list";
	private static final String FORM_VIEW = "mtb-diagnoses/form";
	private static final String DETAIL_VIEW = "mtb-diagnoses/detail";

	private final MtbDiagnosisService service;

	private final MtbDiagnosisFormValidator validator;

	public MtbDiagnosisController(MtbDiagnosisService service, MtbDiagnosisFormValidator validator) {
		this.service = service;
		this.validator = validator;
	}

	@InitBinder(FORM_ATTRIBUTE)
	void initBinder(WebDataBinder binder) {
		// Empty inputs become null, so optional fields are not stored as "".
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
	}

	@ModelAttribute
	void referenceData(Model model) {
		model.addAttribute("typeCodes", DiagnosisTypeCode.values());
		model.addAttribute("guidelineStatuses", GuidelineTreatmentStatusCode.values());
		model.addAttribute("stagingMethods", StagingMethodCode.values());
	}

	@GetMapping
	String list(Model model) {
		model.addAttribute("diagnoses", service.findAll());
		return LIST_VIEW;
	}

	@GetMapping("/new")
	String newForm(Model model) {
		model.addAttribute(FORM_ATTRIBUTE, MtbDiagnosisForm.empty());
		return FORM_VIEW;
	}

	@PostMapping
	String create(@ModelAttribute(FORM_ATTRIBUTE) MtbDiagnosisForm form, BindingResult result,
			@RequestParam(defaultValue = FormRowActions.SAVE) String action, HttpServletResponse response,
			RedirectAttributes redirect) {
		if (!FormRowActions.SAVE.equals(action)) {
			FormRowActions.apply(form, action);
			return FORM_VIEW;
		}
		validator.validate(form, result);
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return FORM_VIEW;
		}
		try {
			Long pk = service.create(form);
			redirect.addFlashAttribute("message", "Diagnosis saved.");
			return "redirect:/mtb-diagnoses/" + pk;
		}
		catch (DuplicateDiagnosisIdException ex) {
			result.rejectValue("id", "duplicate", ex.getMessage());
			response.setStatus(HttpStatus.CONFLICT.value());
			return FORM_VIEW;
		}
	}

	@GetMapping("/{pk}")
	String show(@PathVariable Long pk, Model model) {
		model.addAttribute("pk", pk);
		model.addAttribute(FORM_ATTRIBUTE, service.get(pk));
		return DETAIL_VIEW;
	}

	@GetMapping("/{pk}/edit")
	String editForm(@PathVariable Long pk, Model model) {
		model.addAttribute("pk", pk);
		model.addAttribute(FORM_ATTRIBUTE, service.get(pk));
		return FORM_VIEW;
	}

	@PostMapping("/{pk}")
	String update(@PathVariable Long pk, @ModelAttribute(FORM_ATTRIBUTE) MtbDiagnosisForm form,
			BindingResult result, @RequestParam(defaultValue = FormRowActions.SAVE) String action, Model model,
			HttpServletResponse response, RedirectAttributes redirect) {
		model.addAttribute("pk", pk);
		if (!FormRowActions.SAVE.equals(action)) {
			FormRowActions.apply(form, action);
			return FORM_VIEW;
		}
		validator.validate(form, result);
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return FORM_VIEW;
		}
		try {
			service.update(pk, form);
			redirect.addFlashAttribute("message", "Diagnosis updated.");
			return "redirect:/mtb-diagnoses/" + pk;
		}
		catch (DuplicateDiagnosisIdException ex) {
			result.rejectValue("id", "duplicate", ex.getMessage());
			response.setStatus(HttpStatus.CONFLICT.value());
			return FORM_VIEW;
		}
	}

	@PostMapping("/{pk}/delete")
	String delete(@PathVariable Long pk, RedirectAttributes redirect) {
		service.delete(pk);
		redirect.addFlashAttribute("message", "Diagnosis deleted.");
		return "redirect:/mtb-diagnoses";
	}
}
