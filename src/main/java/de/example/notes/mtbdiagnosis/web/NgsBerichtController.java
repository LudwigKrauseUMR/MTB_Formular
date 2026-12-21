package de.example.notes.mtbdiagnosis.web;

import java.util.List;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartsForm;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.NgsBerichtService;
import jakarta.servlet.http.HttpServletResponse;

/** MTB-131: saves the forms of the structured parts of an NGS-Bericht; they are shown on the NGS-Bericht page. */
@Controller
public class NgsBerichtController {

	private static final String FORM_ATTRIBUTE = "ngsPartForm";

	private final EpisodeService episodes;

	private final NgsBerichtService service;

	public NgsBerichtController(EpisodeService episodes, NgsBerichtService service) {
		this.episodes = episodes;
		this.service = service;
	}

	@InitBinder(FORM_ATTRIBUTE)
	void initBinder(WebDataBinder binder) {
		// Empty inputs become null, so optional fields are not stored as "".
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
	}

	/**
	 * The buttons of a part's form: {@code add} and {@code remove:<i>} (only for parts with several entries) show it
	 * again without saving; {@code save} checks and stores all entries (400 with the page when a value does not fit)
	 * and returns to the part's section. 404 for an unknown part or NGS-Bericht.
	 */
	@PostMapping("/episodes/{pk}/ngs-berichte/{bericht}/{slug}")
	String saveParts(@PathVariable Long pk, @PathVariable Long bericht, @PathVariable String slug,
			@ModelAttribute(FORM_ATTRIBUTE) EpisodePartsForm form, BindingResult result,
			@RequestParam(defaultValue = "save") String action, Model model, HttpServletResponse response,
			RedirectAttributes redirect) {
		NgsPartType type = NgsPartType.fromSlug(slug)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown part '" + slug + "'"));
		List<EpisodePartRow> rows = form.getRows();
		if (!type.isMultiple() && (rows.size() > 1 || !"save".equals(action))) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, type.getLabel() + " has one entry per NGS-Bericht");
		}
		if (PartForms.changeRows(rows, action)) {
			return page(model, pk, bericht, type, form, result);
		}
		PartForms.validate(type, rows, result);
		if (result.hasErrors()) {
			response.setStatus(HttpStatus.BAD_REQUEST.value());
			return page(model, pk, bericht, type, form, result);
		}
		service.saveParts(pk, bericht, type, rows);
		redirect.addFlashAttribute("message", type.getLabel() + " saved.");
		return "redirect:" + NgsBerichtPage.url(pk, NgsBerichtPage.anchor(bericht, type));
	}

	/** The NGS-Bericht page with the posted form in its section and everything else as stored. */
	private String page(Model model, Long pk, Long bericht, NgsPartType type, EpisodePartsForm form,
			BindingResult result) {
		EpisodeNavigation navigation = episodes.navigation(pk);
		model.addAttribute("pk", pk);
		model.addAttribute("navigation", navigation);
		model.addAttribute("patientNavigation", episodes.patientNavigation(navigation.patientId()));
		model.addAttribute("partType", EpisodePartType.NGS_BERICHT);
		model.addAttribute(EpisodeController.PARTS_ATTRIBUTE,
				new EpisodePartsForm(episodes.getParts(pk, EpisodePartType.NGS_BERICHT)));
		AllgemeinPage.keep(model, NgsBerichtPage.attribute(bericht, type), form, result);
		NgsBerichtPage.fill(model, pk, service);
		return EpisodeController.PARTS_VIEW;
	}
}
