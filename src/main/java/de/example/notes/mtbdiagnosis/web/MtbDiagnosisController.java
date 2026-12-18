package de.example.notes.mtbdiagnosis.web;

import de.example.notes.mtbdiagnosis.service.FhirValidationService;
import de.example.notes.mtbdiagnosis.dto.FhirValidationResult;
import java.text.SimpleDateFormat;
import java.util.Date;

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
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.FhirXmlExport;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import de.example.notes.mtbdiagnosis.service.MtbFhirExportService;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.Patient;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;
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

	/**
	 * The editors of the diagnosis form: trimmed strings (empty → null), dates as {@value #DATE_PATTERN}, MV64e code
	 * enums as their code. MTB-128: also used for the diagnosis forms on the Allgemein page, so their values print the
	 * same way (a date input shows only yyyy-MM-dd).
	 */
	static void registerEditors(org.springframework.validation.DataBinder binder) {
		// Empty inputs become null, so optional fields are not stored as "".
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
		SimpleDateFormat dateFormat = new SimpleDateFormat(DATE_PATTERN);
		dateFormat.setLenient(false);
		binder.registerCustomEditor(Date.class, new CustomDateEditor(dateFormat, true, DATE_PATTERN.length()));
		// The MV64e code enums bind from and print as their MV64e code, e.g. "non-exhausted".
		binder.registerCustomEditor(MtbDiagnosisTypeCoding.CodeEnum.class,
				PatientBinding.codeEditor(MtbDiagnosisTypeCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(TumorStagingMethodCoding.CodeEnum.class,
				PatientBinding.codeEditor(TumorStagingMethodCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum.class,
				PatientBinding.codeEditor(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum::fromValue));
	}

	@InitBinder(FORM_ATTRIBUTE)
	void initBinder(WebDataBinder binder) {
		registerEditors(binder);
		// The diagnosis ID is generated by the service and never entered (MTB-106); the diagnosis' patient
		// reference takes the patient's ID (MTB-108).
		// A Set cannot be bound by index; GermlineCodesBinding handles these parameters.
		// MTB-126: the patient is not part of the diagnosis form; it is the patient of the Molekulares Tumorboard
		// (episode of care) the diagnosis belongs to, set by the controller. Nothing of patient.* is bound.
		binder.setDisallowedFields("diagnosis.id", "diagnosis.patient.id", GermlineCodesBinding.PARAMETER_PREFIX + "*",
				"patient*");
	}

	@ModelAttribute
	void referenceData(Model model) {
		DiagnosisFormSupport.addReferenceData(model);
	}

	@GetMapping
	String list(Model model) {
		model.addAttribute("diagnoses", service.findAll());
		return LIST_VIEW;
	}

	/**
	 * A new diagnosis for the Molekulares Tumorboard (episode of care) {@code episode}, for its patient. MTB-126: a
	 * diagnosis can only be created from within an episode: without {@code episode} 400, unknown episode 404.
	 */
	@GetMapping("/new")
	String newForm(@RequestParam(name = "episode", required = false) Long episodePk, Model model) {
		Patient patient = new Patient().id(episodePatientId(episodePk));
		PatientDiagnosisForm form = new PatientDiagnosisForm(patient,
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
		String patientId = episodePatientId(form.getEpisodePk());
		if (!readyToSave(form, patientId, result, parameters, action, response)) {
			addNavigation(model, null, form.getEpisodePk());
			return FORM_VIEW;
		}
		Long pk = service.create(service.getPatient(patientId), form.getDiagnosis(), form.getTumorausbreitung(),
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
		// MTB-128: the validation page is shared with the Molekulares Tumorboard's validation.
		model.addAttribute("subject", "Diagnosis " + diagnosis.getId());
		model.addAttribute("subjectText", "this diagnosis");
		model.addAttribute("backUrl", "/mtb-diagnoses/" + pk);
		model.addAttribute("backLabel", "Back to the diagnosis");
		model.addAttribute("againUrl", "/mtb-diagnoses/" + pk + "/validation");
		model.addAttribute("exportUrl", "/mtb-diagnoses/" + pk + "/fhir.xml");
		model.addAttribute("result", result);
		return VALIDATION_VIEW;
	}

	@GetMapping("/{pk}/edit")
	String editForm(@PathVariable Long pk, Model model) {
		MtbDiagnosis diagnosis = service.get(pk);
		model.addAttribute("pk", pk);
		model.addAttribute(FORM_ATTRIBUTE,
				new PatientDiagnosisForm(new Patient().id(patientId(diagnosis)),
						DiagnosisFormSupport.prepareForForm(diagnosis), service.getTumorausbreitung(pk),
						service.getWhoGradZns(pk)));
		addNavigation(model, pk, null);
		return FORM_VIEW;
	}

	/**
	 * Saves the diagnosis. MTB-128: with {@code back=allgemein} (the form on the Allgemein page of its Molekulares
	 * Tumorboard), row actions and validation errors show the Allgemein page again with this form, and saving returns
	 * there at the diagnosis (or the saved section).
	 */
	@PostMapping("/{pk}")
	String update(@PathVariable Long pk, @ModelAttribute(FORM_ATTRIBUTE) PatientDiagnosisForm form,
			BindingResult result, @RequestParam MultiValueMap<String, String> parameters,
			@RequestParam(defaultValue = FormSections.SAVE) String action,
			@RequestParam(required = false) String back, Model model,
			HttpServletResponse response, RedirectAttributes redirect) {
		Long allgemeinEpisode = AllgemeinPage.isBack(back) ? allgemeinEpisode(pk) : null;
		model.addAttribute("pk", pk);
		// The generated ID is not a form field; show the stored one when the form is rendered again.
		MtbDiagnosis stored = service.get(pk);
		form.getDiagnosis().setId(stored.getId());
		// MTB-126: the diagnosis keeps its patient (the patient of its Molekulares Tumorboard).
		String patientId = patientId(stored);
		if (!readyToSave(form, patientId, result, parameters, action, response)) {
			if (allgemeinEpisode != null) {
				AllgemeinPage.keep(model, AllgemeinPage.diagnosisAttribute(pk), form, result);
				AllgemeinPage.fill(model, allgemeinEpisode, episodes, service);
				return AllgemeinPage.VIEW;
			}
			addNavigation(model, pk, null);
			return FORM_VIEW;
		}
		service.update(pk, service.getPatient(patientId), form.getDiagnosis(), form.getTumorausbreitung(),
				form.getWhoGradZns());
		if (allgemeinEpisode != null) {
			String section = FormSections.savedSection(action);
			redirect.addFlashAttribute("message", "Diagnosis updated.");
			redirect.addFlashAttribute("savedSection", section);
			redirect.addFlashAttribute("savedDiagnosis", pk);
			String prefix = AllgemeinPage.diagnosisPrefix(pk);
			return "redirect:" + AllgemeinPage.url(allgemeinEpisode,
					section == null ? prefix + "diagnosis" : prefix + section);
		}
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

	/** MTB-126: after deleting, back to the diagnosis' Molekulares Tumorboard (the diagnosis list has no menu link). */
	@PostMapping("/{pk}/delete")
	String delete(@PathVariable Long pk, RedirectAttributes redirect) {
		EpisodeNavigation navigation = episodes.navigationForDiagnosis(pk);
		service.delete(pk);
		redirect.addFlashAttribute("message", "Diagnosis deleted.");
		return navigation == null ? "redirect:/mtb-diagnoses" : "redirect:/episodes/" + navigation.pk();
	}

	/**
	 * Completes binding and handles row actions and validation. Returns {@code true} when the
	 * diagnosis is valid and should be saved; otherwise the form is to be shown again (status 400 when
	 * invalid).
	 */
	private boolean readyToSave(PatientDiagnosisForm form, String patientId, BindingResult result,
			MultiValueMap<String, String> parameters, String action, HttpServletResponse response) {
		MtbDiagnosis diagnosis = form.getDiagnosis();
		// MTB-126: the patient is not entered; it is the patient of the diagnosis' Molekulares Tumorboard.
		form.setPatient(new Patient().id(patientId));
		diagnosis.setGermlineCodes(GermlineCodesBinding.bind(parameters));
		prepareForForm(form);
		// An unknown section is rejected (400) before anything is saved.
		FormSections.savedSection(action);
		if (!FormSections.isSave(action)) {
			FormRowActions.apply(diagnosis, action);
			prepareForForm(form);
			return false;
		}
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
		DiagnosisFormSupport.prepareForForm(form.getDiagnosis());
	}

	/** MTB-128: the Molekulares Tumorboard of diagnosis {@code pk}, whose Allgemein page the form was sent from. */
	private Long allgemeinEpisode(Long pk) {
		EpisodeNavigation navigation = episodes.navigationForDiagnosis(pk);
		if (navigation == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The diagnosis has no Molekulares Tumorboard.");
		}
		return navigation.pk();
	}

	/**
	 * MTB-126: the patient ID of Molekulares Tumorboard (episode of care) {@code episodePk}; a diagnosis is only
	 * created from within one. Missing: 400; unknown: 404 (from the episode service).
	 */
	private String episodePatientId(Long episodePk) {
		if (episodePk == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"A diagnosis is created from within a Molekulares Tumorboard of the patient.");
		}
		return episodes.get(episodePk).getPatientId();
	}

	private static String patientId(MtbDiagnosis diagnosis) {
		return diagnosis.getPatient() == null ? null : diagnosis.getPatient().getId();
	}
}
