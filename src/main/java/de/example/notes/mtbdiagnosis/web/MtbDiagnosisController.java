package de.example.notes.mtbdiagnosis.web;

import de.example.notes.mtbdiagnosis.service.FhirValidationService;
import de.example.notes.mtbdiagnosis.dto.FhirValidationResult;
import java.beans.PropertyEditorSupport;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import org.springframework.beans.propertyeditors.CustomDateEditor;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

import de.example.notes.mtbdiagnosis.domain.AgeUnitCode;
import de.example.notes.mtbdiagnosis.domain.CodedValue;
import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import de.example.notes.mtbdiagnosis.domain.GenderCode;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.HealthInsuranceTypeCode;
import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import de.example.notes.mtbdiagnosis.domain.VitalStatusCode;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.FhirXmlExport;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import de.example.notes.mtbdiagnosis.service.MtbFhirExportService;
import dev.pcvolkmer.mv64e.model.Age;
import dev.pcvolkmer.mv64e.model.GenderCoding;
import dev.pcvolkmer.mv64e.model.HealthInsuranceTypeCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.Patient;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;
import dev.pcvolkmer.mv64e.model.VitalStatusCoding;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Server-rendered (Thymeleaf) CRUD pages for MTB diagnoses. The form shows the patient on top and the
 * diagnosis below (MTB-108); it is bound to {@link PatientDiagnosisForm}, which holds the MV64e DTOs
 * {@link Patient} and {@link MtbDiagnosis}. See {@link PatientFormSupport}, {@link DiagnosisFormSupport}
 * and {@link GermlineCodesBinding} for the adaptations that needs.
 */
@Controller
@RequestMapping("/mtb-diagnoses")
public class MtbDiagnosisController {

	static final String FORM_ATTRIBUTE = "form";

	/** Calendar dates in the form ({@code <input type="date">}) and in the MV64e JSON. */
	static final String DATE_PATTERN = "yyyy-MM-dd";

	private static final String LIST_VIEW = "mtb-diagnoses/list";
	private static final String FORM_VIEW = "mtb-diagnoses/form";
	private static final String DETAIL_VIEW = "mtb-diagnoses/detail";
	private static final String VALIDATION_VIEW = "mtb-diagnoses/validation";

	private final MtbDiagnosisService service;

	private final MtbDiagnosisFormValidator validator;

	private final MtbFhirExportService fhirExport;

	private final FhirValidationService fhirValidation;

	private final EpisodeService episodes;

	/** FHIR XML media type (FHIR R4, http.html#mime). */
	static final MediaType FHIR_XML = MediaType.parseMediaType("application/fhir+xml;charset=UTF-8");

	public MtbDiagnosisController(MtbDiagnosisService service, MtbDiagnosisFormValidator validator,
			MtbFhirExportService fhirExport, FhirValidationService fhirValidation, EpisodeService episodes) {
		this.service = service;
		this.validator = validator;
		this.fhirExport = fhirExport;
		this.fhirValidation = fhirValidation;
		this.episodes = episodes;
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
		binder.registerCustomEditor(GenderCoding.CodeEnum.class, codeEditor(GenderCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(VitalStatusCoding.CodeEnum.class, codeEditor(VitalStatusCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(HealthInsuranceTypeCoding.CodeEnum.class,
				codeEditor(HealthInsuranceTypeCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(Age.UnitEnum.class, codeEditor(Age.UnitEnum::fromValue));
		// The diagnosis ID is generated by the service and never entered (MTB-106); the diagnosis' patient
		// reference takes the patient's ID (MTB-108).
		// A Set cannot be bound by index; GermlineCodesBinding handles these parameters.
		binder.setDisallowedFields("diagnosis.id", "diagnosis.patient.id", GermlineCodesBinding.PARAMETER_PREFIX + "*");
	}

	@ModelAttribute
	void referenceData(Model model) {
		model.addAttribute("typeCodes", DiagnosisTypeCode.values());
		model.addAttribute("guidelineStatuses", GuidelineTreatmentStatusCode.values());
		model.addAttribute("stagingMethods", StagingMethodCode.values());
		model.addAttribute("typeLabels", labels(DiagnosisTypeCode.values()));
		model.addAttribute("guidelineLabels", labels(GuidelineTreatmentStatusCode.values()));
		model.addAttribute("stagingLabels", labels(StagingMethodCode.values()));
		model.addAttribute("systemHints", DiagnosisFormSupport.SYSTEM_HINTS);
		model.addAttribute("genders", GenderCode.values());
		model.addAttribute("vitalStatuses", VitalStatusCode.values());
		model.addAttribute("ageUnits", AgeUnitCode.values());
		model.addAttribute("insuranceTypes", HealthInsuranceTypeCode.values());
		model.addAttribute("genderLabels", labels(GenderCode.values()));
		model.addAttribute("vitalStatusLabels", labels(VitalStatusCode.values()));
		model.addAttribute("ageUnitLabels", labels(AgeUnitCode.values()));
		model.addAttribute("insuranceTypeLabels", labels(HealthInsuranceTypeCode.values()));
		model.addAttribute("suggestions", ValueSuggestions.ALL);
	}

	@GetMapping
	String list(Model model) {
		model.addAttribute("diagnoses", service.findAll());
		return LIST_VIEW;
	}

	/**
	 * A new diagnosis; with {@code episode} (MTB-122) for that episode of care, with its patient's ID and data filled
	 * in. Answers 404 for an unknown episode.
	 */
	@GetMapping("/new")
	String newForm(@RequestParam(name = "episode", required = false) Long episodePk, Model model) {
		Patient patient = new Patient();
		if (episodePk != null) {
			patient = service.getPatient(episodes.get(episodePk).getPatientId());
		}
		PatientDiagnosisForm form = new PatientDiagnosisForm(PatientFormSupport.prepareForForm(patient),
				DiagnosisFormSupport.newDiagnosis(), new MiiDiagnoseTumorausbreitung(), new MiiWhoGradTumorZns());
		form.setEpisodePk(episodePk);
		model.addAttribute(FORM_ATTRIBUTE, form);
		addNavigation(model, null, episodePk);
		return FORM_VIEW;
	}

	@PostMapping
	String create(@ModelAttribute(FORM_ATTRIBUTE) PatientDiagnosisForm form, BindingResult result,
			@RequestParam MultiValueMap<String, String> parameters,
			@RequestParam(defaultValue = FormSections.SAVE) String action, Model model, HttpServletResponse response,
			RedirectAttributes redirect) {
		if (!readyToSave(form, result, parameters, action, response)) {
			addNavigation(model, null, form.getEpisodePk());
			return FORM_VIEW;
		}
		Long pk = service.create(form.getPatient(), form.getDiagnosis(), form.getTumorausbreitung(),
				form.getWhoGradZns(), form.getEpisodePk());
		return afterSave(pk, action, "Diagnosis saved.", redirect);
	}

	@GetMapping("/{pk}")
	String show(@PathVariable Long pk, Model model) {
		MtbDiagnosis diagnosis = service.get(pk);
		model.addAttribute("pk", pk);
		model.addAttribute("diagnosis", diagnosis);
		model.addAttribute("patient", service.getPatient(patientId(diagnosis)));
		model.addAttribute("tumorausbreitung", service.getTumorausbreitung(pk));
		model.addAttribute("whoGradZns", service.getWhoGradZns(pk));
		addNavigation(model, pk, null);
		return DETAIL_VIEW;
	}

	/** Downloads the diagnosis and its patient as FHIR R4 XML (a collection Bundle with MII profiles, MTB-118). */
	@GetMapping("/{pk}/fhir.xml")
	ResponseEntity<byte[]> exportFhirXml(@PathVariable Long pk) {
		FhirXmlExport export = fhirExport.exportXml(pk);
		return ResponseEntity.ok()
			.contentType(FHIR_XML)
			.header(HttpHeaders.CONTENT_DISPOSITION,
					ContentDisposition.attachment().filename(export.fileName()).build().toString())
			.body(export.content());
	}

	/**
	 * Sends the diagnosis' FHIR export to the MII FHIR validator and shows its issues (MTB-119). Answers 502 Bad
	 * Gateway, with the same page explaining why, when the validator gives no result (e.g. not running).
	 */
	@GetMapping("/{pk}/validation")
	String validateFhir(@PathVariable Long pk, Model model, HttpServletResponse response) {
		MtbDiagnosis diagnosis = service.get(pk);
		FhirValidationResult result = fhirValidation.validate(pk);
		if (!result.isAvailable()) {
			response.setStatus(HttpStatus.BAD_GATEWAY.value());
		}
		model.addAttribute("pk", pk);
		model.addAttribute("diagnosis", diagnosis);
		model.addAttribute("result", result);
		return VALIDATION_VIEW;
	}

	@GetMapping("/{pk}/edit")
	String editForm(@PathVariable Long pk, Model model) {
		MtbDiagnosis diagnosis = service.get(pk);
		model.addAttribute("pk", pk);
		model.addAttribute(FORM_ATTRIBUTE,
				new PatientDiagnosisForm(PatientFormSupport.prepareForForm(service.getPatient(patientId(diagnosis))),
						DiagnosisFormSupport.prepareForForm(diagnosis), service.getTumorausbreitung(pk),
						service.getWhoGradZns(pk)));
		addNavigation(model, pk, null);
		return FORM_VIEW;
	}

	@PostMapping("/{pk}")
	String update(@PathVariable Long pk, @ModelAttribute(FORM_ATTRIBUTE) PatientDiagnosisForm form,
			BindingResult result, @RequestParam MultiValueMap<String, String> parameters,
			@RequestParam(defaultValue = FormSections.SAVE) String action, Model model,
			HttpServletResponse response, RedirectAttributes redirect) {
		model.addAttribute("pk", pk);
		// The generated ID is not a form field; show the stored one when the form is rendered again.
		form.getDiagnosis().setId(service.get(pk).getId());
		if (!readyToSave(form, result, parameters, action, response)) {
			addNavigation(model, pk, null);
			return FORM_VIEW;
		}
		service.update(pk, form.getPatient(), form.getDiagnosis(), form.getTumorausbreitung(), form.getWhoGradZns());
		return afterSave(pk, action, "Diagnosis updated.", redirect);
	}

	/**
	 * Where to go after saving: the main save button shows the detail page; a section's save button
	 * (MTB-114) stays in the edit form at that section, which shows {@code savedSection} next to its button.
	 */
	private static String afterSave(Long pk, String action, String message, RedirectAttributes redirect) {
		String section = FormSections.savedSection(action);
		redirect.addFlashAttribute("message", message);
		if (section == null) {
			return "redirect:/mtb-diagnoses/" + pk;
		}
		redirect.addFlashAttribute("savedSection", section);
		return "redirect:/mtb-diagnoses/" + pk + "/edit#" + section;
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
	private boolean readyToSave(PatientDiagnosisForm form, BindingResult result,
			MultiValueMap<String, String> parameters, String action, HttpServletResponse response) {
		MtbDiagnosis diagnosis = form.getDiagnosis();
		diagnosis.setGermlineCodes(GermlineCodesBinding.bind(parameters));
		prepareForForm(form);
		// An unknown section is rejected (400) before anything is saved.
		FormSections.savedSection(action);
		if (!FormSections.isSave(action)) {
			FormRowActions.apply(diagnosis, action);
			prepareForForm(form);
			return false;
		}
		PatientFormSupport.normalize(form.getPatient());
		DiagnosisFormSupport.normalize(diagnosis);
		validator.validate(form, result);
		if (result.hasErrors()) {
			prepareForForm(form);
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return false;
		}
		return true;
	}

	/**
	 * MTB-122: the episode navigation tree of diagnosis {@code pk}, or of episode {@code episodePk} for a new
	 * diagnosis; {@code navigation} is null when there is no episode yet. {@code currentDiagnosis} is the diagnosis
	 * whose form sections the tree opens.
	 */
	private void addNavigation(Model model, Long pk, Long episodePk) {
		EpisodeNavigation navigation = pk != null ? episodes.navigationForDiagnosis(pk)
				: episodePk != null ? episodes.navigation(episodePk) : null;
		model.addAttribute("navigation", navigation);
		// MTB-123: the tree's root is the patient with all its episodes.
		model.addAttribute("patientNavigation",
				navigation == null ? null : episodes.patientNavigation(navigation.patientId()));
		model.addAttribute("currentDiagnosis", pk);
	}

	private static void prepareForForm(PatientDiagnosisForm form) {
		PatientFormSupport.prepareForForm(form.getPatient());
		DiagnosisFormSupport.prepareForForm(form.getDiagnosis());
	}

	private static String patientId(MtbDiagnosis diagnosis) {
		return diagnosis.getPatient() == null ? null : diagnosis.getPatient().getId();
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
