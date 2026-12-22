package de.example.notes.mtbdiagnosis.web;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.ui.Model;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartsForm;
import de.example.notes.mtbdiagnosis.dto.episode.NgsBerichtParts;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.service.NgsBerichtService;

/**
 * MTB-131: the model of the structured parts on the NGS-Bericht page: below the form of the NGS-Berichte, every stored
 * one has the forms of its parts, all open, one below the other, each with its own Save (as on the Allgemein page).
 */
final class NgsBerichtPage {

	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.yyyy");

	private NgsBerichtPage() {
	}

	/** A stored NGS-Bericht: its key, heading and sections. */
	public record Bericht(Long pk, String label, List<Group> groups) {
	}

	/**
	 * MTB-135: a box of parts on the page (NGS-Metadaten, Komplexe Biomarker); {@code slug} is null for parts that stand
	 * alone, which have no box.
	 */
	public record Group(String slug, String label, String anchor, List<Section> sections) {
	}

	/** The form of one part: its model attribute and the id of its section. */
	public record Section(NgsPartType type, String formName, String anchor) {
	}

	/** The URL of the NGS-Bericht page of episode {@code episodePk}, at {@code anchor} (may be null). */
	static String url(Long episodePk, String anchor) {
		return "/episodes/" + episodePk + "/parts/" + EpisodePartType.NGS_BERICHT.getSlug()
				+ (anchor == null ? "" : "#" + anchor);
	}

	/** Section id of a part, e.g. {@code ngs-7-hrd-score}; also used in the links of the search. */
	static String anchor(Long berichtPk, NgsPartType type) {
		return "ngs-" + berichtPk + "-" + type.getSlug();
	}

	/** Model attribute of the form of a part. */
	static String attribute(Long berichtPk, NgsPartType type) {
		return "ngs_" + berichtPk + "_" + type.name().toLowerCase(Locale.ROOT);
	}

	/** Adds the stored NGS-Berichte with the forms of their parts; forms already in the model are kept. */
	static void fill(Model model, Long episodePk, NgsBerichtService service) {
		List<Bericht> berichte = new ArrayList<>();
		for (NgsBerichtParts stored : service.getAll(episodePk)) {
			for (NgsPartType type : NgsPartType.values()) {
				String attribute = attribute(stored.pk(), type);
				if (!model.containsAttribute(attribute)) {
					model.addAttribute(attribute, new EpisodePartsForm(rows(stored, type)));
				}
			}
			String date = stored.erstellungsdatum() == null ? "" : " vom " + DAY.format(stored.erstellungsdatum());
			berichte.add(new Bericht(stored.pk(), "NGS-Bericht " + (berichte.size() + 1) + date,
					groups(stored.pk())));
		}
		model.addAttribute("ngsBerichte", berichte);
	}

	/** A part that occurs once always shows its fields, empty when nothing is stored. */
	private static List<EpisodePartRow> rows(NgsBerichtParts stored, NgsPartType type) {
		List<EpisodePartRow> rows = new ArrayList<>(stored.parts().getOrDefault(type, List.of()));
		if (rows.isEmpty() && !type.isMultiple()) {
			rows.add(new EpisodePartRow());
		}
		return rows;
	}

	/** The parts in their order; consecutive parts of the same group share one box. */
	private static List<Group> groups(Long berichtPk) {
		List<Group> groups = new ArrayList<>();
		NgsPartType.Group current = null;
		List<Section> sections = null;
		for (NgsPartType type : NgsPartType.values()) {
			if (sections == null || current == null || type.getGroup() != current) {
				current = type.getGroup();
				sections = new ArrayList<>();
				groups.add(current == null ? new Group(null, null, null, sections)
						: new Group(current.getSlug(), current.getLabel(), "ngs-" + berichtPk + "-" + current.getSlug(),
								sections));
			}
			sections.add(new Section(type, attribute(berichtPk, type), anchor(berichtPk, type)));
		}
		return groups;
	}
}
