package de.example.notes.mtbdiagnosis.web;

import java.beans.PropertyEditorSupport;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import org.springframework.beans.propertyeditors.CustomDateEditor;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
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

import de.example.notes.mtbdiagnosis.domain.CodedValue;
import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import de.example.notes.mtbdiagnosis.service.DuplicateDiagnosisIdException;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Server-rendered (Thymeleaf) CRUD pages for MTB diagnoses. The form is bound directly to the MV64e
 * DTO {@link MtbDiagnosis}; see {@link DiagnosisFormSupport} and {@link GermlineCodesBinding} for the
 * adaptations that needs.
 */
@Controller
@RequestMapping("/mtb-diagnoses")
public class MtbDiagnosisController {

	static final String FORM_ATTRIBUTE = "diagnosis";

	/** Calendar dates in the form ({@code <input type="date">}) and in the MV64e JSON. */
	static final String DATE_PATTERN = "yyyy-MM-dd";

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
		SimpleDateFormat dateFormat = new SimpleDateFormat(DATE_PATTERN);
		dateFormat.setLenient(false);
		binder.registerCustomEditor(Date.class, new CustomDateEditor(dateFormat, true, DATE_PATTERN.length()));
		// The MV64e code enums bind from and print as their MV64e code, e.g. "non-exhausted".
		binder.registerCustomEditor(MtbDiagnosisTypeCoding.CodeEnum.class,
				codeEditor(MtbDiagnosisTypeCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(TumorStagingMethodCoding.CodeEnum.class,
				codeEditor(TumorStagingMethodCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum.class,
				codeEditor(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum::fromValue));
		// A Set cannot be bound by index; GermlineCodesBinding handles these parameters.
		binder.setDisallowedFields(GermlineCodesBinding.FIELD + "*");
	}

	@ModelAttribute
	void referenceData(Model model) {
		model.addAttribute("typeCodes", DiagnosisTypeCode.values());
		model.addAttribute("guidelineStatuses", GuidelineTreatmentStatusCode.values());
		model.addAttribute("stagingMethods", StagingMethodCode.values());
		model.addAttribute("typeLabels", labels(DiagnosisTypeCode.values()));
		model.addAttribute("guidelineLabels", labels(GuidelineTreatmentStatusCode.values()));
		model.addAttribute("stagingLabels", labels(StagingMethodCode.values()));
	}

	@GetMapping
	String list(Model model) {
		model.addAttribute("diagnoses", service.findAll());
		return LIST_VIEW;
	}

	@GetMapping("/new")
	String newForm(Model model) {
		model.addAttribute(FORM_ATTRIBUTE, DiagnosisFormSupport.newDiagnosis());
		return FORM_VIEW;
	}

	@PostMapping
	String create(@ModelAttribute(FORM_ATTRIBUTE) MtbDiagnosis diagnosis, BindingResult result,
			@RequestParam MultiValueMap<String, String> parameters,
			@RequestParam(defaultValue = FormRowActions.SAVE) String action, HttpServletResponse response,
			RedirectAttributes redirect) {
		if (!readyToSave(diagnosis, result, parameters, action, response)) {
			return FORM_VIEW;
		}
		try {
			Long pk = service.create(diagnosis);
			redirect.addFlashAttribute("message", "Diagnosis saved.");
			return "redirect:/mtb-diagnoses/" + pk;
		}
		catch (DuplicateDiagnosisIdException ex) {
			return duplicateId(diagnosis, result, ex, response);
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
		model.addAttribute(FORM_ATTRIBUTE, DiagnosisFormSupport.prepareForForm(service.get(pk)));
		return FORM_VIEW;
	}

	@PostMapping("/{pk}")
	String update(@PathVariable Long pk, @ModelAttribute(FORM_ATTRIBUTE) MtbDiagnosis diagnosis,
			BindingResult result, @RequestParam MultiValueMap<String, String> parameters,
			@RequestParam(defaultValue = FormRowActions.SAVE) String action, Model model,
			HttpServletResponse response, RedirectAttributes redirect) {
		model.addAttribute("pk", pk);
		if (!readyToSave(diagnosis, result, parameters, action, response)) {
			return FORM_VIEW;
		}
		try {
			service.update(pk, diagnosis);
			redirect.addFlashAttribute("message", "Diagnosis updated.");
			return "redirect:/mtb-diagnoses/" + pk;
		}
		catch (DuplicateDiagnosisIdException ex) {
			return duplicateId(diagnosis, result, ex, response);
		}
	}

	@PostMapping("/{pk}/delete")
	String delete(@PathVariable Long pk, RedirectAttributes redirect) {
		service.delete(pk);
		redirect.addFlashAttribute("message", "Diagnosis deleted.");
		return "redirect:/mtb-diagnoses";
	}

	/**
	 * Completes binding and handles row actions and validation. Returns {@code true} when the
	 * diagnosis is valid and should be saved; otherwise the form is to be shown again (status 400 when
	 * invalid).
	 */
	private boolean readyToSave(MtbDiagnosis diagnosis, BindingResult result, MultiValueMap<String, String> parameters,
			String action, HttpServletResponse response) {
		diagnosis.setGermlineCodes(GermlineCodesBinding.bind(parameters));
		DiagnosisFormSupport.prepareForForm(diagnosis);
		if (!FormRowActions.SAVE.equals(action)) {
			FormRowActions.apply(diagnosis, action);
			DiagnosisFormSupport.prepareForForm(diagnosis);
			return false;
		}
		DiagnosisFormSupport.normalize(diagnosis);
		validator.validate(diagnosis, result);
		if (result.hasErrors()) {
			DiagnosisFormSupport.prepareForForm(diagnosis);
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return false;
		}
		return true;
	}

	private String duplicateId(MtbDiagnosis diagnosis, BindingResult result, DuplicateDiagnosisIdException ex,
			HttpServletResponse response) {
		result.rejectValue("id", "duplicate", ex.getMessage());
		DiagnosisFormSupport.prepareForForm(diagnosis);
		response.setStatus(HttpStatus.CONFLICT.value());
		return FORM_VIEW;
	}

	/** MV64e code to label, for showing the code enums of the DTO. */
	private static Map<String, String> labels(CodedValue[] values) {
		Map<String, String> labels = new LinkedHashMap<>();
		Arrays.stream(values).forEach(v -> labels.put(v.getCode(), v.getLabel()));
		return labels;
	}

	private static <E extends Enum<E>> PropertyEditorSupport codeEditor(Function<String, E> fromValue) {
		return new PropertyEditorSupport() {
			@Override
			public void setAsText(String text) {
				setValue(text == null || text.isBlank() ? null : fromValue.apply(text.strip()));
			}

			@Override
			public String getAsText() {
				return getValue() == null ? "" : getValue().toString();
			}
		};
	}
}
