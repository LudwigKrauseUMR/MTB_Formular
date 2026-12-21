package de.example.notes.mtbdiagnosis.web;

import de.example.notes.mtbdiagnosis.service.MtbFhirExportService;
import de.example.notes.mtbdiagnosis.service.FhirXmlExport;
import de.example.notes.mtbdiagnosis.service.FhirValidationService;
import de.example.notes.mtbdiagnosis.dto.FhirValidationResult;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ContentDisposition;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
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
	private static final String PARTS_VIEW = "episodes/parts";

	private static final String VALIDATION_VIEW = "mtb-diagnoses/validation";

	private static final java.time.format.DateTimeFormatter DAY = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");


	private final EpisodeService service;

	private final MtbDiagnosisService diagnoses;

	private final MtbFhirExportService fhirExport;

	private final FhirValidationService fhirValidation;

	public EpisodeController(EpisodeService service, MtbDiagnosisService diagnoses, MtbFhirExportService fhirExport,
			FhirValidationService fhirValidation) {
		this.service = service;
		this.diagnoses = diagnoses;
		this.fhirExport = fhirExport;
		this.fhirValidation = fhirValidation;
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
		return "redirect:" + AllgemeinPage.url(pk, null);
	}

	/** MTB-128: the Molekulares Tumorboard opens on its Allgemein page (no contents overview any more); 404 if unknown. */
	@GetMapping("/{pk}")
	String show(@PathVariable Long pk) {
		service.get(pk);
		return "redirect:" + AllgemeinPage.url(pk, null);
	}

	/**
	 * MTB-127: the Allgemein page: the Molekulares Tumorboard's own fields and every entry of Einwilligung,
	 * Vortherapie, ECOG and Probe (as forms) and of every diagnosis (read-only, with links to edit), one below the
	 * other.
	 */
	@GetMapping("/{pk}/allgemein")
	String allgemein(@PathVariable Long pk, Model model) {
		AllgemeinPage.fill(model, pk, service, diagnoses);
		return AllgemeinPage.VIEW;
	}

	/**
	 * MTB-128: the FHIR export of the Molekulares Tumorboard: the contents under Allgemein that have a FHIR mapping
	 * (patient, diagnoses with Tumorausbreitung and WHO grade, Einwilligung, ECOG, Probe) and,
	 * MTB-129, the NGS-Berichte.
	 */
	@GetMapping("/{pk}/fhir.xml")
	ResponseEntity<byte[]> exportFhirXml(@PathVariable Long pk) {
		FhirXmlExport export = fhirExport.exportEpisodeXml(pk);
		return ResponseEntity.ok()
			.contentType(MtbDiagnosisController.FHIR_XML)
			.header(HttpHeaders.CONTENT_DISPOSITION,
					ContentDisposition.attachment().filename(export.fileName()).build().toString())
			.body(export.content());
	}

	/**
	 * MTB-128: the Tumorboard's FHIR export, checked by the MII FHIR validator; 502 when it is not reachable.
	 * MTB-130: opened from the NGS-Bericht page ({@code back=ngs-bericht}), the result page links back there.
	 */
	@GetMapping("/{pk}/validation")
	String validateFhir(@PathVariable Long pk, @RequestParam(required = false) String back, Model model,
			HttpServletResponse response) {
		String ngsBericht = EpisodePartType.NGS_BERICHT.getSlug();
		boolean fromNgsBericht = ngsBericht.equals(back);
		if (!fromNgsBericht) {
			// Rejects any other return page than Allgemein (400).
			AllgemeinPage.isBack(back);
		}
		EpisodeNavigation navigation = service.navigation(pk);
		FhirValidationResult result = fhirValidation.validateEpisode(pk);
		if (!result.isAvailable()) {
			response.setStatus(HttpStatus.BAD_GATEWAY.value());
		}
		String label = "Molekulares Tumorboard " + navigation.patientId()
				+ (navigation.anmeldedatum() == null ? "" : " " + navigation.anmeldedatum().format(DAY));
		model.addAttribute("subject", label);
		model.addAttribute("subjectText", "this Molekulares Tumorboard (patient, diagnoses, Einwilligung, ECOG, Probe, NGS-Bericht)");
		model.addAttribute("backUrl",
				fromNgsBericht ? "/episodes/" + pk + "/parts/" + ngsBericht : AllgemeinPage.url(pk, null));
		model.addAttribute("backLabel", fromNgsBericht ? "Back to NGS-Bericht" : "Back to Allgemein");
		model.addAttribute("againUrl", "/episodes/" + pk + "/validation" + (fromNgsBericht ? "?back=" + ngsBericht : ""));
		model.addAttribute("exportUrl", "/episodes/" + pk + "/fhir.xml");
		model.addAttribute("result", result);
		return VALIDATION_VIEW;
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
		boolean allgemein = AllgemeinPage.isBack(back);
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			if (allgemein) {
				AllgemeinPage.keep(model, AllgemeinPage.TUMORBOARD_FORM, form, result);
				AllgemeinPage.fill(model, pk, service, diagnoses);
				return AllgemeinPage.VIEW;
			}
			addEpisode(model, pk);
			return FORM_VIEW;
		}
		service.update(pk, form);
		redirect.addFlashAttribute("message", "Molekulares Tumorboard updated.");
		return "redirect:" + AllgemeinPage.url(pk, allgemein ? "tumorboard" : null);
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
		List<EpisodePartRow> rows = form.getRows();
		if ("add".equals(action)) {
			rows.add(new EpisodePartRow());
			return partsView(model, pk, type, allgemein, form, result);
		}
		if (action.startsWith("remove:")) {
			rows.remove(rowIndex(rows, action.substring("remove:".length())));
			return partsView(model, pk, type, allgemein, form, result);
		}
		if (!"save".equals(action)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown form action '" + action + "'");
		}
		validate(type, rows, result);
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return partsView(model, pk, type, allgemein, form, result);
		}
		service.saveParts(pk, type, rows);
		redirect.addFlashAttribute("message", type.getLabel() + " saved.");
		return allgemein ? "redirect:" + AllgemeinPage.url(pk, slug) : "redirect:/episodes/" + pk + "/parts/" + slug;
	}

	/** The part's own page or (MTB-127) the Allgemein page, with the posted rows of this part. */
	private String partsView(Model model, Long pk, EpisodePartType type, boolean allgemein, EpisodePartsForm form,
			BindingResult result) {
		if (!allgemein) {
			addPartsPage(model, pk, type);
			return PARTS_VIEW;
		}
		AllgemeinPage.keep(model, AllgemeinPage.partsAttribute(type), form, result);
		AllgemeinPage.fill(model, pk, service, diagnoses);
		return AllgemeinPage.VIEW;
	}

	/** MTB-127: whether a part form was sent from the Allgemein page (only for its parts; 400 otherwise). */
	private static boolean isAllgemein(String back, EpisodePartType type) {
		boolean allgemein = AllgemeinPage.isBack(back);
		if (allgemein && !type.isAllgemein()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, type.getLabel() + " is not on the Allgemein page");
		}
		return allgemein;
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
