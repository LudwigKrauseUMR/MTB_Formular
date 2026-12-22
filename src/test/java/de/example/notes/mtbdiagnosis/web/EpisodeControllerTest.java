package de.example.notes.mtbdiagnosis.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.regex.Pattern;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import de.example.notes.mtbdiagnosis.dto.FhirValidationResult;
import de.example.notes.mtbdiagnosis.dto.FhirValidationIssue;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeSummary;
import de.example.notes.mtbdiagnosis.service.EpisodeNotFoundException;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.NgsBerichtNotFoundException;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.episode.NgsBerichtParts;
import de.example.notes.mtbdiagnosis.service.NgsBerichtService;
import de.example.notes.mtbdiagnosis.service.FhirValidationService;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import de.example.notes.mtbdiagnosis.service.MtbFhirExportService;
import de.example.notes.mtbdiagnosis.service.PatientService;
import de.example.notes.mtbdiagnosis.service.SearchService;

/** MTB-122: episode pages, the navigation tree and the simple part forms. Same configuration as MtbDiagnosisControllerTest. */
@WebMvcTest({ MtbDiagnosisController.class, HomeController.class, EpisodeController.class, NgsBerichtController.class, PatientController.class,
		SearchController.class })
@Import(MtbDiagnosisFormValidator.class)
class EpisodeControllerTest {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	MtbDiagnosisService service;

	@MockitoBean
	MtbFhirExportService fhirExport;

	@MockitoBean
	FhirValidationService fhirValidation;

	@MockitoBean
	EpisodeService episodes;

	@MockitoBean
	PatientService patients;

	@MockitoBean
	NgsBerichtService ngsBerichte;

	@MockitoBean
	SearchService search;

	@BeforeEach
	void stubs() {
		Map<EpisodePartType, Integer> counts = new EnumMap<>(EpisodePartType.class);
		counts.put(EpisodePartType.VORTHERAPIE, 2);
		when(episodes.navigation(5L)).thenReturn(new EpisodeNavigation(5L, "P-5", LocalDate.of(2026, 9, 22),
				List.of(new EpisodeNavigation.DiagnosisLink(11L, "C71.1")), counts));
		when(episodes.get(5L)).thenReturn(new EpisodeForm("P-5", LocalDate.of(2026, 9, 22)));
		when(episodes.navigation(99L)).thenThrow(new EpisodeNotFoundException(99L));
		when(episodes.get(99L)).thenThrow(new EpisodeNotFoundException(99L));
	}

	@Test
	void listShowsEpisodes() throws Exception {
		when(episodes.findAll()).thenReturn(List.of(new EpisodeSummary(5L, "P-5", LocalDate.of(2026, 9, 22), 1, 3)));

		mvc.perform(get("/episodes"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"/episodes/5\"")))
			.andExpect(content().string(containsString("22.09.2026")));
	}

	@Test
	void headerLeadsToEpisodes() throws Exception {
		when(episodes.findAll()).thenReturn(List.of());

		mvc.perform(get("/episodes"))
			.andExpect(content().string(containsString("href=\"/episodes/new\"")))
			.andExpect(content().string(containsString("No Molekulares Tumorboard recorded yet.")));
	}

	@Test
	void newFormAndCreate() throws Exception {
		mvc.perform(get("/episodes/new")).andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"patientId\"")));
		when(episodes.create(any())).thenReturn(7L);

		mvc.perform(post("/episodes").param("patientId", " P-7 ").param("anmeldedatum", "2026-12-01"))
			.andExpect(redirectedUrl("/episodes/7/allgemein"))
			.andExpect(flash().attribute("message", "Molekulares Tumorboard saved."));

		ArgumentCaptor<EpisodeForm> form = ArgumentCaptor.forClass(EpisodeForm.class);
		verify(episodes).create(form.capture());
		assertThat(form.getValue().getPatientId()).isEqualTo("P-7");
		assertThat(form.getValue().getAnmeldedatum()).isEqualTo(LocalDate.of(2026, 12, 1));
	}

	@Test
	void createWithoutPatientIdAnswers400() throws Exception {
		mvc.perform(post("/episodes").param("patientId", " ").param("anmeldedatum", "2026-12-01"))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Patient ID is required.")));
		verify(episodes, never()).create(any());
	}

	/** MTB-128: the Molekulares Tumorboard opens on its Allgemein page; the contents overview is gone. */
	@Test
	void episodeOpensOnItsAllgemeinPage() throws Exception {
		mvc.perform(get("/episodes/5")).andExpect(redirectedUrl("/episodes/5/allgemein"));
		mvc.perform(get("/episodes/99")).andExpect(status().isNotFound());
	}

	@Test
	void treeShowsEveryFirstDegreePart() throws Exception {
		stubDiagnosis11();
		String html = mvc.perform(get("/episodes/5/allgemein")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		int start = html.indexOf("<nav class=\"toc tree\"");
		String tree = html.substring(start, html.indexOf("</nav>", start));
		for (EpisodePartType type : EpisodePartType.values()) {
			// MTB-127: the parts under Allgemein jump to their section on the Allgemein page.
			String link = type.isAllgemein() ? "/episodes/5/allgemein#" : "/episodes/5/parts/";
			assertThat(tree).as(type.name()).contains("href=\"" + link + type.getSlug() + "\"");
		}
		assertThat(tree).as("MTB-128: the Tumorboard link leads to Allgemein").doesNotContain("href=\"/episodes/5\"");
		assertThat(tree).contains("href=\"/episodes/5/allgemein\"", "href=\"/mtb-diagnoses/11\"",
				"href=\"/mtb-diagnoses/11/edit#grading\"", "href=\"/mtb-diagnoses/new?episode=5\"");
		assertThat(tree).as("model order: Einwilligung, Diagnose, Vortherapie")
			.containsSubsequence(">Allgemein<", "allgemein#einwilligung", "allgemein#diagnose", "allgemein#vortherapie",
					"allgemein#ecog", "allgemein#probe", "parts/molekular-pathologie-befund", "parts/followup");
		assertThat(tree).as("deeper classes, no form yet").contains("class=\"no-form\"", "IHC_Befund", "MSI_MMR_Ergebnis",
				"Copy_Number_Variante", "Response_Befund");
		assertThat(tree).as("counts").contains("Vortherapie</span> <span class=\"count\">2</span>");
	}

	@Test
	void editKeepsThePatientAndSavesTheDate() throws Exception {
		mvc.perform(get("/episodes/5/edit")).andExpect(status().isOk())
			.andExpect(content().string(containsString("readonly")));

		mvc.perform(post("/episodes/5").param("patientId", "OTHER").param("anmeldedatum", "2026-10-01"))
			.andExpect(redirectedUrl("/episodes/5/allgemein"));

		ArgumentCaptor<EpisodeForm> form = ArgumentCaptor.forClass(EpisodeForm.class);
		verify(episodes).update(eq(5L), form.capture());
		assertThat(form.getValue().getPatientId()).isEqualTo("P-5");
		assertThat(form.getValue().getAnmeldedatum()).isEqualTo(LocalDate.of(2026, 10, 1));
	}

	@Test
	void invalidDateOnEditAnswers400() throws Exception {
		mvc.perform(post("/episodes/5").param("anmeldedatum", "yesterday")).andExpect(status().isBadRequest());
		verify(episodes, never()).update(any(), any());
	}

	@Test
	void unknownEpisodeAnswers404() throws Exception {
		mvc.perform(get("/episodes/99")).andExpect(status().isNotFound());
		mvc.perform(get("/episodes/99/edit")).andExpect(status().isNotFound());
	}

	@Test
	void partFormShowsStoredEntriesAsStrings() throws Exception {
		when(episodes.getParts(5L, EpisodePartType.VORTHERAPIE)).thenReturn(List.of(
				new EpisodePartRow(31L, Map.of("therapielinie", "1", "wirkstoffe", "Temozolomid", "startdatum", "2025-12-08"))));

		mvc.perform(get("/episodes/5/parts/vortherapie"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"rows[0].values[wirkstoffe]\"")))
			.andExpect(content().string(containsString("value=\"Temozolomid\"")))
			.andExpect(content().string(containsString("name=\"rows[0].pk\"")))
			.andExpect(content().string(containsString("value=\"31\"")))
			.andExpect(content().string(containsString("type=\"date\"")))
			.andExpect(content().string(containsString("class=\"current\"")));
	}

	@Test
	void addAndRemoveEntriesWithoutSaving() throws Exception {
		mvc.perform(post("/episodes/5/parts/ecog").param("action", "add"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"rows[0].values[datum]\"")));

		mvc.perform(post("/episodes/5/parts/ecog").param("action", "remove:0").param("rows[0].values[datum]", "2026-01-01"))
			.andExpect(status().isOk())
			.andExpect(content().string(not(containsString("name=\"rows[0].values[datum]\""))));
		verify(episodes, never()).saveParts(any(), any(), any());
	}

	@Test
	@SuppressWarnings("unchecked")
	void saveStoresAllEntries() throws Exception {
		mvc.perform(post("/episodes/5/parts/probe").param("action", "save")
			.param("rows[0].pk", "4")
			.param("rows[0].values[tumorzellgehaltMethode]", " histologic ")
			.param("rows[0].values[tumorzellgehaltWert]", "0.7")
			.param("rows[1].values[tumorzellgehaltWert]", ""))
			.andExpect(redirectedUrl("/episodes/5/parts/probe"))
			.andExpect(flash().attribute("message", "Probe saved."));

		ArgumentCaptor<List<EpisodePartRow>> rows = ArgumentCaptor.forClass(List.class);
		verify(episodes).saveParts(eq(5L), eq(EpisodePartType.PROBE), rows.capture());
		assertThat(rows.getValue()).hasSize(2);
		assertThat(rows.getValue().get(0).getPk()).isEqualTo(4L);
		assertThat(rows.getValue().get(0).getValues()).containsEntry("tumorzellgehaltMethode", "histologic")
			.containsEntry("tumorzellgehaltWert", "0.7");
	}

	/** MTB-129/MTB-131: simple texts for the parts without structured form, and the sections of the others. */
	@Test
	void ngsBerichtPageShowsEveryStructuredPartOfEachStoredEntry() throws Exception {
		when(episodes.getParts(5L, EpisodePartType.NGS_BERICHT))
			.thenReturn(List.of(new EpisodePartRow(7L, Map.of("erstellungsdatum", "2026-09-30"))));
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(ngsBericht(7L), ngsBericht(8L)));

		String html = mvc.perform(get("/episodes/5/parts/ngs-bericht")).andExpect(status().isOk()).andReturn()
			.getResponse().getContentAsString();

		for (String key : List.of("rnaFusion", "dnaFusion", "cnv")) {
			assertThat(html).as("MTB-136: structured now").doesNotContain("name=\"rows[0].values[" + key + "]\"");
		}
		assertThat(html).contains("name=\"rows[0].values[erstellungsdatum]\"")
			.as("MTB-139: structured now").doesNotContain("name=\"rows[0].values[einfacheVariante]\"");
		assertThat(html).contains("mii-pr-mtb-ngs-bericht", "NGS-Bericht 1 vom 30.09.2026",
				"NGS-Bericht 2 vom 30.09.2026");
		for (NgsPartType type : NgsPartType.values()) {
			assertThat(html).contains("action=\"/episodes/5/ngs-berichte/7/" + type.getSlug() + "#ngs-7-" + type.getSlug() + "\"",
					"id=\"ngs-8-" + type.getSlug() + "\"", "id=\"" + type.getSlug() + "\"",
					(type == NgsPartType.NGS_METADATEN ? "href=\"/episodes/5/parts/ngs-bericht#gruppe-ngs-metadaten\""
							: "href=\"/episodes/5/parts/ngs-bericht#" + type.getSlug() + "\""));
			if (!type.isMultiple()) {
				for (PartField field : type.getFields()) {
					assertThat(html).as(type + " " + field.key()).contains(">" + field.label() + "</span>");
				}
			}
		}
		assertThat(html).as("MTB-141: the part is collapsed in the navigation, like every node")
			.containsPattern("<details>\\s*<summary><a href=\"/episodes/5/parts/ngs-bericht\"");
		assertThat(html).as("value sets as dropdowns, suggestions, stored choice")
			.contains(">Hoch (H)</option>", ">MSI-H (LA26203-2)</option>", ">PCR</option>",
					"<option value=\"Paired-end\">Paired-end</option>", "list=\"ngs-7-ngs-qc-list-0-sequencingReadType\"")
			.containsPattern("<option value=\"L\" selected=\"selected\">Niedrig \\(L\\)</option>");
	}

	/** MTB-131: a part is checked, saved for its NGS-Bericht, and the page returns to its section. */
	@Test
	void ngsPartIsCheckedAndSaved() throws Exception {
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(ngsBericht(7L)));

		mvc.perform(post("/episodes/5/ngs-berichte/7/tmb").param("rows[0].pk", "3")
			.param("rows[0].values[wert]", "5.1").param("rows[0].values[interpretation]", "L")
			.param("rows[0].values[bemerkung]", ""))
			.andExpect(redirectedUrl("/episodes/5/parts/ngs-bericht#ngs-7-tmb"))
			.andExpect(flash().attribute("message", "TMB saved."));
		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<EpisodePartRow>> rows = ArgumentCaptor.forClass(List.class);
		verify(ngsBerichte).saveParts(eq(5L), eq(7L), eq(NgsPartType.TMB), rows.capture());
		assertThat(rows.getValue()).singleElement().satisfies(row -> {
			assertThat(row.getPk()).isEqualTo(3L);
			assertThat(row.getValues()).containsEntry("wert", "5.1").containsEntry("interpretation", "L")
				.containsEntry("bemerkung", null);
		});
	}

	@Test
	void ngsPartValuesThatDoNotFitAnswer400OnThePage() throws Exception {
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(ngsBericht(7L)));

		badNgsPart("tmb", "wert", "viel", "Wert (Mutationen/Megabase): enter a decimal number.");
		badNgsPart("tmb", "interpretation", "X", "Interpretation: choose one of the list.");
		badNgsPart("hrd-score", "wert", "12.5", "HRD-Score: enter a whole number.");
		badNgsPart("hrd-score", "loh", "-1", "LOH (Loss of Heterozygosity): enter a number from 0 to 2147483647.");
		badNgsPart("msi", "wert", "101", "Wert (%): enter a number from 0 to 100.");
		badNgsPart("rna-seq", "tissueCorrectedExpression", "maybe", "Tissue Corrected Expression: enter a yes/no.");
		verify(ngsBerichte, never()).saveParts(any(), any(), any(), any());
	}

	private void badNgsPart(String slug, String key, String value, String message) throws Exception {
		mvc.perform(post("/episodes/5/ngs-berichte/7/" + slug).param("rows[0].values[" + key + "]", value))
			.andExpect(status().isBadRequest())
			.andExpect(view().name("episodes/parts"))
			.andExpect(content().string(containsString(message)));
	}

	@Test
	void rnaSeqEntriesAreAddedAndRemovedWithoutSaving() throws Exception {
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(ngsBericht(7L)));

		mvc.perform(post("/episodes/5/ngs-berichte/7/rna-seq").param("action", "add")
			.param("rows[0].values[gen]", "EGFR"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("RNA-Seq 2")))
			.andExpect(content().string(containsString("value=\"EGFR\"")));
		mvc.perform(post("/episodes/5/ngs-berichte/7/rna-seq").param("action", "remove:0")
			.param("rows[0].values[gen]", "EGFR").param("rows[1].values[gen]", "BRAF"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("value=\"BRAF\"")))
			.andExpect(content().string(not(containsString("value=\"EGFR\""))));
		verify(ngsBerichte, never()).saveParts(any(), any(), any(), any());
	}

	@Test
	void unknownNgsPartsAnd2ndEntriesAreRejected() throws Exception {
		mvc.perform(post("/episodes/5/ngs-berichte/7/cnv")).andExpect(status().isNotFound());
		mvc.perform(post("/episodes/5/ngs-berichte/7/tmb").param("action", "add")).andExpect(status().isBadRequest());
		mvc.perform(post("/episodes/5/ngs-berichte/7/tmb").param("rows[0].values[wert]", "1")
			.param("rows[1].values[wert]", "2")).andExpect(status().isBadRequest());
		mvc.perform(post("/episodes/5/ngs-berichte/7/rna-seq").param("action", "copy")).andExpect(status().isBadRequest());
		org.mockito.Mockito.doThrow(new NgsBerichtNotFoundException(5L, 8L)).when(ngsBerichte)
			.saveParts(eq(5L), eq(8L), any(), any());
		mvc.perform(post("/episodes/5/ngs-berichte/8/tmb").param("rows[0].values[wert]", "1"))
			.andExpect(status().isNotFound());
	}

	private static NgsBerichtParts ngsBericht(Long pk) {
		return new NgsBerichtParts(pk, LocalDate.of(2026, 9, 30),
				Map.of(NgsPartType.TMB, List.of(new EpisodePartRow(3L, Map.of("wert", "3.2", "interpretation", "L")))));
	}

	/** MTB-130: the NGS-Bericht page has the FHIR buttons of the Allgemein page; validation links back to it. */
	@Tag("fhir")
	@Test
	void ngsBerichtPageExportsAndValidatesFhir() throws Exception {
		mvc.perform(get("/episodes/5/parts/ngs-bericht"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"/episodes/5/fhir.xml\"")))
			.andExpect(content().string(containsString("href=\"/episodes/5/validation?back=ngs-bericht\"")));
		String vortherapie = mvc.perform(get("/episodes/5/parts/vortherapie")).andReturn().getResponse().getContentAsString();
		assertThat(vortherapie).doesNotContain("/episodes/5/fhir.xml", "/episodes/5/validation");

		when(fhirValidation.validateEpisode(5L))
			.thenReturn(new FhirValidationResult("http://localhost:8083/validateResource", null, List.of()));
		mvc.perform(get("/episodes/5/validation").param("back", "ngs-bericht"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"/episodes/5/parts/ngs-bericht\"")))
			.andExpect(content().string(containsString("Back to NGS-Bericht")))
			.andExpect(content().string(containsString("href=\"/episodes/5/validation?back=ngs-bericht\"")));
		mvc.perform(get("/episodes/5/validation").param("back", "elsewhere")).andExpect(status().isBadRequest());
	}

	@Test
	void valuesThatDoNotFitTheirKindAnswer400() throws Exception {
		mvc.perform(post("/episodes/5/parts/vortherapie").param("action", "save")
			.param("rows[0].values[therapielinie]", "first")
			.param("rows[0].values[startdatum]", "08.12.2025")
			.param("rows[0].values[wirkstoffe]", "x".repeat(256)))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Therapielinie: enter a whole number.")))
			.andExpect(content().string(containsString("Startdatum: enter a date.")))
			.andExpect(content().string(containsString("Wirkstoffe: at most 255 characters.")));
		verify(episodes, never()).saveParts(any(), any(), any());
	}

	@Test
	void unknownPartActionOrRowAnswer4xx() throws Exception {
		mvc.perform(get("/episodes/5/parts/unknown")).andExpect(status().isNotFound());
		mvc.perform(post("/episodes/5/parts/ecog").param("action", "explode")).andExpect(status().isBadRequest());
		mvc.perform(post("/episodes/5/parts/ecog").param("action", "remove:3")).andExpect(status().isBadRequest());
		mvc.perform(get("/episodes/99/parts/ecog")).andExpect(status().isNotFound());
	}

	/** MTB-125: the coded fields of exported parts are dropdowns with their choices. */
	@Test
	void exportedPartsOfferDropdowns() throws Exception {
		when(episodes.getParts(5L, EpisodePartType.ECOG)).thenReturn(
				List.of(new EpisodePartRow(1L, Map.of("datum", "2026-01-02", "allgemeinerLeistungszustand", "2"))));

		mvc.perform(get("/episodes/5/parts/ecog"))
			.andExpect(status().isOk())
			.andExpect(content().string(matchesPattern("(?s).*<select[^>]*name=\"rows\\[0\\]\\.values\\[allgemeinerLeistungszustand\\]\".*")))
			.andExpect(content().string(containsString("<option value=\"2\" selected=\"selected\">")))
			.andExpect(content().string(containsString("<option value=\"U\">U – unbekannt</option>")))
			.andExpect(content().string(containsString("mii-pr-onko-allgemeiner-leistungszustand-ecog")));
		when(episodes.getParts(5L, EpisodePartType.EINWILLIGUNG)).thenReturn(List.of(new EpisodePartRow(2L, Map.of())));
		when(episodes.getParts(5L, EpisodePartType.PROBE)).thenReturn(List.of(new EpisodePartRow(3L, Map.of())));
		mvc.perform(get("/episodes/5/parts/einwilligung"))
			.andExpect(content().string(containsString("<option value=\"373066001\">Ja (373066001)</option>")));
		mvc.perform(get("/episodes/5/parts/probe"))
			.andExpect(content().string(containsString("<option value=\"histologic\">Histologisch</option>")))
			.andExpect(content().string(containsString("Tumorzellgehalt (%)")));
	}

	/** MTB-125: what the FHIR profiles require is required in the form; codes outside the list and percentages out of range are rejected. */
	@Test
	void exportedPartsRejectWhatTheirProfilesDoNotAllow() throws Exception {
		mvc.perform(post("/episodes/5/parts/ecog").param("action", "save")
			.param("rows[0].values[datum]", "2026-01-02")
			.param("rows[1].values[allgemeinerLeistungszustand]", "7"))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Allgemeiner Leistungszustand is required.")))
			.andExpect(content().string(containsString("Allgemeiner Leistungszustand: choose one of the list.")));
		mvc.perform(post("/episodes/5/parts/einwilligung").param("action", "save")
			.param("rows[0].values[status]", "active"))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Einwilligung erteilt: choose one of the list.")));
		mvc.perform(post("/episodes/5/parts/probe").param("action", "save")
			.param("rows[0].values[tumorzellgehaltWert]", "120")
			.param("rows[1].values[tumorzellgehaltMethode]", "histologic"))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Tumorzellgehalt Methode is required with Tumorzellgehalt (%).")))
			.andExpect(content().string(containsString("Tumorzellgehalt (%) is required with Tumorzellgehalt Methode.")));
		mvc.perform(post("/episodes/5/parts/probe").param("action", "save")
			.param("rows[0].values[tumorzellgehaltMethode]", "histologic")
			.param("rows[0].values[tumorzellgehaltWert]", "120"))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Tumorzellgehalt (%): enter a number from 0 to 100.")));
		verify(episodes, never()).saveParts(any(), any(), any());
	}

	/** MTB-126: the Tumorzellgehalt has a hint with its unit (percent) and an example next to the field. */
	@Test
	void tumorzellgehaltShowsItsUnitWithAnExample() throws Exception {
		when(episodes.getParts(5L, EpisodePartType.PROBE)).thenReturn(List.of(new EpisodePartRow(3L, Map.of())));

		String html = mvc.perform(get("/episodes/5/parts/probe")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		int field = html.indexOf("name=\"rows[0].values[tumorzellgehaltWert]\"");
		int hint = html.indexOf("id=\"help-0-tumorzellgehaltWert\"");
		assertThat(field).isPositive();
		assertThat(hint).as("hint right after the field").isGreaterThan(field);
		String input = html.substring(html.lastIndexOf("<input", field), html.indexOf(">", field));
		assertThat(input).contains("aria-describedby=\"help-0-tumorzellgehaltWert\"");
		assertThat(html).contains("Einheit: Prozent (%)", "70 % Tumorzellen → 70 eingeben (nicht 0.7)", "35.5");
		assertThat(html).as("only the Tumorzellgehalt has a hint").containsOnlyOnce("class=\"muted field-help\"");
	}

	// --- MTB-127: Allgemein page --------------------------------------------------------------------

	private void stubDiagnosis11() {
		when(service.get(11L)).thenReturn(de.example.notes.mtbdiagnosis.TestData.fullDiagnosis("D-11"));
		when(service.getTumorausbreitung(11L)).thenReturn(new de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung());
		when(service.getWhoGradZns(11L)).thenReturn(new de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns());
	}

	/** MTB-127: one page with the Tumorboard's fields, Einwilligung, Diagnose, Vortherapie, ECOG and Probe, all open. */
	@Test
	void allgemeinShowsAllContentsOnOnePage() throws Exception {
		stubDiagnosis11();
		when(episodes.getParts(5L, EpisodePartType.ECOG)).thenReturn(
				List.of(new EpisodePartRow(1L, Map.of("datum", "2026-01-02", "allgemeinerLeistungszustand", "2"))));
		when(episodes.getParts(5L, EpisodePartType.VORTHERAPIE)).thenReturn(
				List.of(new EpisodePartRow(31L, Map.of("wirkstoffe", "Temozolomid"))));

		String html = mvc.perform(get("/episodes/5/allgemein")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();
		String content = html.substring(html.indexOf("<div class=\"content allgemein\">"));

		assertThat(content).containsSubsequence("id=\"tumorboard\"", "name=\"anmeldedatum\"", "id=\"einwilligung\"",
				"id=\"diagnose\"", "id=\"diagnosis-11\"", "id=\"vortherapie\"", "value=\"Temozolomid\"", "id=\"ecog\"",
				"<option value=\"2\" selected=\"selected\">", "id=\"probe\"");
		assertThat(content).as("MTB-128: the diagnosis is open for editing, with unique section ids")
			.contains("id=\"diagnosis-11-grading\"", "id=\"diagnosis-11-notes\"", "action=\"/mtb-diagnoses/11\"",
					"name=\"diagnosis.code.code\"", "value=\"C34.1\"", "value=\"save:grading\"")
			.doesNotContain("<details", "Cancel");
		assertThat(content).as("MTB-128: FHIR export and validation of the Tumorboard")
			.contains("href=\"/episodes/5/fhir.xml\"", "href=\"/episodes/5/validation\"", "Vortherapie has no FHIR mapping yet");
		assertThat(content).as("each part form returns to its section")
			.contains("action=\"/episodes/5/parts/ecog#ecog\"", "action=\"/episodes/5/parts/probe#probe\"",
					"action=\"/episodes/5#tumorboard\"", "name=\"back\" value=\"allgemein\"")
			.doesNotContain("action=\"/episodes/5/parts/followup");
		String tree = html.substring(html.indexOf("<nav class=\"toc tree\""), html.indexOf("</nav>", html.indexOf("<nav class=\"toc tree\"")));
		assertThat(tree).contains("href=\"/episodes/5/allgemein\" class=\"current\">Allgemein</a>");
	}

	@Test
	void allgemeinOfUnknownEpisodeIs404() throws Exception {
		mvc.perform(get("/episodes/99/allgemein")).andExpect(status().isNotFound());
	}

	/** MTB-128: the FHIR export of the whole Molekulares Tumorboard. */
	@Tag("fhir")
	@Test
	void tumorboardFhirExportDownloadsXmlFile() throws Exception {
		byte[] xml = "<Bundle xmlns=\"http://hl7.org/fhir\"/>".getBytes(java.nio.charset.StandardCharsets.UTF_8);
		when(fhirExport.exportEpisodeXml(5L)).thenReturn(new de.example.notes.mtbdiagnosis.service.FhirXmlExport("MTB-tumorboard-5.xml", xml));

		mvc.perform(get("/episodes/5/fhir.xml"))
			.andExpect(status().isOk())
			.andExpect(header().string("Content-Type", "application/fhir+xml;charset=UTF-8"))
			.andExpect(header().string("Content-Disposition", "attachment; filename=\"MTB-tumorboard-5.xml\""))
			.andExpect(content().bytes(xml));
		when(fhirExport.exportEpisodeXml(99L)).thenThrow(new EpisodeNotFoundException(99L));
		mvc.perform(get("/episodes/99/fhir.xml")).andExpect(status().isNotFound());
	}

	/** MTB-128: the Tumorboard's export checked by the MII FHIR validator. */
	@Tag("fhir")
	@Test
	void tumorboardValidationListsTheValidatorIssues() throws Exception {
		when(fhirValidation.validateEpisode(5L)).thenReturn(new FhirValidationResult("http://localhost:8083/validateResource",
				null, List.of(new FhirValidationIssue("error", "Bundle.entry[1].resource.code", "Code not in value set"))));

		mvc.perform(get("/episodes/5/validation"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/validation"))
			.andExpect(content().string(containsString("FHIR validation Molekulares Tumorboard P-5 22.09.2026")))
			.andExpect(content().string(containsString("Not valid.")))
			.andExpect(content().string(containsString("Code not in value set")))
			.andExpect(content().string(containsString("href=\"/episodes/5/allgemein\"")))
			.andExpect(content().string(containsString("href=\"/episodes/5/fhir.xml\"")));
	}

	@Tag("fhir")
	@Test
	void tumorboardValidationWithoutValidatorAnswers502() throws Exception {
		when(fhirValidation.validateEpisode(5L)).thenReturn(FhirValidationResult.unavailable("http://v/validateResource",
				"The FHIR validator is not reachable at http://v/validateResource. Is it running?"));

		mvc.perform(get("/episodes/5/validation"))
			.andExpect(status().isBadGateway())
			.andExpect(content().string(containsString("The FHIR validator is not reachable")));
		mvc.perform(get("/episodes/99/validation")).andExpect(status().isNotFound());
	}

	/** MTB-127: saving a part on the Allgemein page goes back there, at the part's section. */
	@Test
	void partSavedOnTheAllgemeinPageReturnsThere() throws Exception {
		mvc.perform(post("/episodes/5/parts/ecog").param("action", "save").param("back", "allgemein")
			.param("rows[0].values[datum]", "2026-01-02").param("rows[0].values[allgemeinerLeistungszustand]", "1"))
			.andExpect(redirectedUrl("/episodes/5/allgemein#ecog"))
			.andExpect(flash().attribute("message", "ECOG saved."));
		verify(episodes).saveParts(eq(5L), eq(EpisodePartType.ECOG), any());
	}

	/** MTB-127: add, remove and errors on the Allgemein page show the Allgemein page again with the posted rows. */
	@Test
	void addAndErrorsOnTheAllgemeinPageStayThere() throws Exception {
		stubDiagnosis11();
		mvc.perform(post("/episodes/5/parts/probe").param("action", "add").param("back", "allgemein")
			.param("rows[0].values[tumorzellgehaltWert]", "12"))
			.andExpect(status().isOk())
			.andExpect(view().name("episodes/allgemein"))
			.andExpect(content().string(containsString("name=\"rows[1].values[tumorzellgehaltWert]\"")))
			.andExpect(content().string(containsString("value=\"12\"")));

		mvc.perform(post("/episodes/5/parts/probe").param("action", "save").param("back", "allgemein")
			.param("rows[0].values[tumorzellgehaltMethode]", "histologic").param("rows[0].values[tumorzellgehaltWert]", "120"))
			.andExpect(status().isBadRequest())
			.andExpect(view().name("episodes/allgemein"))
			.andExpect(content().string(containsString("Tumorzellgehalt (%): enter a number from 0 to 100.")))
			.andExpect(content().string(containsString("id=\"einwilligung\"")));
		verify(episodes, never()).saveParts(any(), any(), any());
	}

	/** MTB-127: only the parts on the Allgemein page can return there. */
	@Test
	void unknownReturnPageIs400() throws Exception {
		mvc.perform(post("/episodes/5/parts/followup").param("action", "add").param("back", "allgemein"))
			.andExpect(status().isBadRequest());
		mvc.perform(post("/episodes/5/parts/ecog").param("action", "add").param("back", "elsewhere"))
			.andExpect(status().isBadRequest());
	}

	/** MTB-127: the Tumorboard's fields are saved on the Allgemein page and return there. */
	@Test
	void tumorboardFieldsSavedOnTheAllgemeinPageReturnThere() throws Exception {
		mvc.perform(post("/episodes/5").param("anmeldedatum", "2026-09-23").param("back", "allgemein"))
			.andExpect(redirectedUrl("/episodes/5/allgemein#tumorboard"));
		verify(episodes).update(eq(5L), any());
	}

	/** MTB-132: scroll-position.js finds the form again by its action, so each may occur only once on a page. */
	@Test
	void everyFormOnThePagesWithSeveralFormsHasItsOwnAction() throws Exception {
		stubDiagnosis11();
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(ngsBericht(7L), ngsBericht(8L)));
		for (String url : List.of("/episodes/5/allgemein", "/episodes/5/parts/ngs-bericht")) {
			String html = mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
			List<String> actions = java.util.regex.Pattern.compile("<form[^>]*action=\"([^\"]*)\"").matcher(html).results()
				.map(form -> form.group(1)).toList();
			assertThat(actions).as(url).hasSizeGreaterThan(3).doesNotHaveDuplicates();
			assertThat(html).as(url).containsPattern("/js/scroll-position-[0-9a-f]{32}\\.js");
		}
	}

	/** MTB-134: TMB, HRD-Score, BRCAness and MSI are grouped under KomplexeBiomarker in the tree (MTB-141: collapsed). */
	@Test
	void navigationGroupsTheComplexBiomarkers() throws Exception {
		String html = mvc.perform(get("/episodes/5/parts/ngs-bericht")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		java.util.regex.Matcher group = java.util.regex.Pattern
			.compile("<details class=\"model-group\">\\s*<summary><a href=\"/episodes/5/parts/ngs-bericht#gruppe-komplexe-biomarker\">"
					+ "KomplexeBiomarker</a></summary>(.*?)</details>", java.util.regex.Pattern.DOTALL)
			.matcher(html);
		assertThat(group.find()).isTrue();
		assertThat(java.util.regex.Pattern.compile(">([^<]+)</a>").matcher(group.group(1)).results().map(m -> m.group(1)))
			.containsExactly("TMB", "HRD_Score", "BRCAness", "MSI");
		assertThat(html).as("the other parts stay outside").containsOnlyOnce(">TMB</a>").contains(">NGS_QC</a>", ">RNA_Seq</a>");
		assertThat(html.indexOf(">NGS_Metadaten<")).as("in the place of TMB")
			.isLessThan(html.indexOf(">KomplexeBiomarker<"));
		assertThat(html.indexOf(">KomplexeBiomarker<")).isLessThan(html.indexOf(">Einfache_Variante<"));
	}

	/** MTB-135: the forms of NGS-Metadaten and Komplexe Biomarker are grouped in boxes, as in the navigation. */
	@Test
	void ngsBerichtPageShowsTheGroupsOfItsParts() throws Exception {
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(ngsBericht(7L)));

		String html = mvc.perform(get("/episodes/5/parts/ngs-bericht")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		assertThat(html).contains("<div id=\"gruppe-ngs-metadaten\">", "<section class=\"ngs-group\" id=\"ngs-7-gruppe-ngs-metadaten\"",
				">NGS-Metadaten</h3>", ">Komplexe Biomarker</h3>", ">Targeted NGS</option>",
				"<option value=\"GRCh38\">", "action=\"/episodes/5/ngs-berichte/7/sequenziergeraet#ngs-7-sequenziergeraet\"");
		String metadaten = html.substring(html.indexOf("id=\"ngs-7-gruppe-ngs-metadaten\""), html.indexOf(">Komplexe Biomarker</h3>"));
		for (String slug : List.of("ngs-metadaten", "sequenzierkit", "library-praeparationskit", "sequenziergeraet", "ngs-qc")) {
			assertThat(metadaten).as(slug).contains("/ngs-berichte/7/" + slug + "#");
		}
		// MTB-139: Einfache_Variante follows the group, as in the model.
		String biomarker = html.substring(html.indexOf(">Komplexe Biomarker</h3>"),
				html.indexOf("/ngs-berichte/7/einfache-variante#"));
		assertThat(Pattern.compile("/ngs-berichte/7/([a-z-]+)#").matcher(biomarker).results().map(m -> m.group(1)))
			.containsExactly("tmb", "hrd-score", "brcaness", "msi");
		java.util.regex.Matcher group = Pattern.compile("<details class=\"model-group\">\\s*<summary><a href=\"/episodes/5/parts/"
				+ "ngs-bericht#gruppe-ngs-metadaten\">NGS_Metadaten</a></summary>(.*?)</details>", Pattern.DOTALL).matcher(html);
		assertThat(group.find()).isTrue();
		assertThat(Pattern.compile(">([^<]+)</a>").matcher(group.group(1)).results().map(m -> m.group(1)))
			.containsExactly("Sequenzierkit", "Library_Praeperationskit", "Sequenziergeraet", "NGS_QC");
	}

	/**
	 * MTB-136: Ploidie, DNA-/RNA-Fusion and CNV are a box; a fusion entry shows its 5' and 3' partner. MTB-141: the
	 * partners are in the form only, not in the navigation.
	 */
	@Test
	void structuralChangesAreAGroupAndFusionsShowTheirPartners() throws Exception {
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(new NgsBerichtParts(7L, java.time.LocalDate.of(2026, 9, 30),
				Map.of(NgsPartType.RNA_FUSION, List.of(new EpisodePartRow(3L, Map.of("partner5Gen", "HGNC:1316 EML4"))),
						NgsPartType.COPY_NUMBER_VARIANTE, List.of(new EpisodePartRow(4L, Map.of("chromosom", "LA21270-6")))))));

		String html = mvc.perform(get("/episodes/5/parts/ngs-bericht")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		String group = html.substring(html.indexOf(">Strukturelle Veränderungen</h3>"));
		assertThat(Pattern.compile("/ngs-berichte/7/([a-z-]+)#").matcher(group).results().map(m -> m.group(1)))
			.containsExactly("ploidie", "dna-fusion", "rna-fusion", "copy-number-variante");
		assertThat(html).contains("<legend>5&#39;-Fusionspartner (RNA_Fusion_Partner)</legend>",
				"<legend>3&#39;-Fusionspartner (RNA_Fusion_Partner)</legend>", "value=\"HGNC:1316 EML4\"",
				">+ (Watson)</option>", "<option value=\"LA21270-6\" selected=\"selected\">17</option>", ">High-level gain (Amplifikation)</option>",
				"name=\"rows[0].values[partner3TranscriptId]\"");
		java.util.regex.Matcher nav = Pattern.compile("<summary><a href=\"/episodes/5/parts/ngs-bericht#gruppe-strukturelle-veraenderungen\">"
				+ "StrukturelleVeraenderungen</a></summary>(.*?)</details>", Pattern.DOTALL).matcher(html);
		assertThat(nav.find()).isTrue();
		assertThat(nav.group(1)).as("no sub-levels below the fusions").doesNotContain("<details");
		assertThat(Pattern.compile(">([A-Za-z_]+)</a>").matcher(nav.group(1)).results().map(m -> m.group(1)))
			.containsExactly("Ploidie", "DNA_Fusion", "RNA_Fusion", "Copy_Number_Variante");
		assertThat(html).doesNotContain("DNA_Fusion_Partner</a>", "RNA_Fusion_Partner</a>", "DNA_Fusion_Partner</summary>");
		assertThat(html).doesNotContain(">Copy_Number_Variante</span>", ">RNA_Fusion</span>");
	}

	/** MTB-136: with several NGS-Berichte, the navigation has a subtree for each, leading to its own forms. */
	@Test
	void navigationHasEachNgsBerichtWhenThereAreSeveral() throws Exception {
		when(episodes.navigation(5L)).thenReturn(new EpisodeNavigation(5L, "P-5", java.time.LocalDate.of(2026, 9, 22),
				List.of(), Map.of(EpisodePartType.NGS_BERICHT, 2),
				List.of(new EpisodeNavigation.NgsBerichtLink(7L, "NGS-Bericht 1 vom 20.05.2026"),
						new EpisodeNavigation.NgsBerichtLink(8L, "NGS-Bericht 2 vom 27.05.2026"))));
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(ngsBericht(7L), ngsBericht(8L)));

		String html = mvc.perform(get("/episodes/5/parts/ngs-bericht")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		assertThat(html).contains("<a href=\"/episodes/5/parts/ngs-bericht#ngs-7\">NGS-Bericht 1 vom 20.05.2026</a>",
				"<a href=\"/episodes/5/parts/ngs-bericht#ngs-8\">NGS-Bericht 2 vom 27.05.2026</a>",
				"href=\"/episodes/5/parts/ngs-bericht#ngs-8-gruppe-komplexe-biomarker\">KomplexeBiomarker</a>",
				"href=\"/episodes/5/parts/ngs-bericht#ngs-8-rna-fusion\">RNA_Fusion</a>",
				"id=\"ngs-8-rna-fusion\"", "id=\"ngs-8-gruppe-komplexe-biomarker\"");
		assertThat(html).doesNotContain("href=\"/episodes/5/parts/ngs-bericht#tmb\"");
	}

	/** MTB-137: one Sequenzierkit, Library-Präparationskit and Sequenziergerät per NGS_Metadaten: always one form, no add. */
	@Test
	void kitsAndSequencerAreOneEntryEach() throws Exception {
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(ngsBericht(7L)));

		String html = mvc.perform(get("/episodes/5/parts/ngs-bericht")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		assertThat(html).doesNotContain("+ Add <span>Sequenzierkit</span>", "+ Add <span>Library-Präparationskit</span>",
				"+ Add <span>Sequenziergerät</span>", ">Sequenzierkit 1</h4>")
			.contains("id=\"ngs-7-sequenzierkit-input-0-hersteller\"", "id=\"ngs-7-sequenziergeraet-input-0-modell\"",
					"+ Add <span>RNA-Fusion</span>");
	}

	/**
	 * MTB-139: Einfache_Variante has Gen and Positionsbereich boxes and a Save per entry. MTB-141: in the navigation it
	 * is a plain link, without Gen_Kodierung and Positionsbereich below it.
	 */
	@Test
	void einfacheVarianteHasGeneAndPositionBoxesAndASavePerEntry() throws Exception {
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(new NgsBerichtParts(7L, java.time.LocalDate.of(2026, 9, 30),
				Map.of(NgsPartType.EINFACHE_VARIANTE, List.of(
						new EpisodePartRow(3L, Map.of("genSymbol", "BRAF", "chromosom", "LA21260-7", "positionStart", "140753336")),
						new EpisodePartRow(4L, Map.of("genSymbol", "TP53")))))));

		String html = mvc.perform(get("/episodes/5/parts/ngs-bericht")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		assertThat(html).contains("<legend>Gen (Gen_Kodierung)</legend>", "<legend>Positionsbereich</legend>",
				"id=\"ngs-7-einfache-variante-gen-1\"", "id=\"ngs-7-einfache-variante-positionsbereich-0\"",
				"aria-label=\"Save Einfache Variante 1\"", "aria-label=\"Save Einfache Variante 2\"", "value=\"TP53\"",
				"value=\"140753336\"", "<option value=\"LA21260-7\" selected=\"selected\">7</option>",
				"name=\"rows[1].values[genHgncId]\"", "mii-pr-mtb-einfache-variante", "value=\"unklare Signifikanz (VUS)\"");
		assertThat(html).as("only Einfache_Variante saves per entry").doesNotContain("aria-label=\"Save RNA-Seq 1\"");
		assertThat(html).containsPattern("<li>\\s*<a href=\"/episodes/5/parts/ngs-bericht#einfache-variante\">Einfache_Variante</a>")
			.doesNotContain(">Gen_Kodierung</a>", ">Positionsbereich</a>", "Einfache_Variante</a></summary>");
	}

	/**
	 * MTB-141: with a DNA_Fusion, an RNA_Fusion and an Einfache_Variante, the navigation has no partner, gene or
	 * position nodes, renders no node open, and still links to the entries; the forms keep their boxes.
	 */
	@Test
	void ngsNavigationHasNoSubLevelsBelowFusionsAndVariantsAndIsCollapsed() throws Exception {
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(new NgsBerichtParts(7L, java.time.LocalDate.of(2026, 9, 30),
				Map.of(NgsPartType.DNA_FUSION, List.of(new EpisodePartRow(1L, Map.of("partner5Gen", "HGNC:3430 ERG"))),
						NgsPartType.RNA_FUSION, List.of(new EpisodePartRow(2L, Map.of("partner5Gen", "HGNC:1316 EML4"))),
						NgsPartType.EINFACHE_VARIANTE, List.of(new EpisodePartRow(3L, Map.of("genSymbol", "BRAF")))))));

		String html = mvc.perform(get("/episodes/5/parts/ngs-bericht")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();
		int start = html.indexOf("<nav class=\"toc tree\"");
		String tree = html.substring(start, html.indexOf("</nav>", start));

		assertThat(tree).as("no partner, gene or position nodes")
			.doesNotContain("DNA_Fusion_Partner", "RNA_Fusion_Partner", "Gen_Kodierung", "Positionsbereich");
		assertThat(tree).as("no collapsible node rendered open").contains("<details").doesNotContain("<details open", " open=");
		for (String slug : List.of("dna-fusion", "rna-fusion", "einfache-variante")) {
			assertThat(tree).as(slug + " is a plain link")
				.containsPattern("<li>\\s*<a href=\"/episodes/5/parts/ngs-bericht#" + slug + "\">[A-Za-z_]+</a>\\s*</li>");
			assertThat(html).as(slug + " link target").contains("id=\"" + slug + "\"");
		}
		assertThat(html).as("the forms keep the partner, gene and position boxes")
			.contains("<legend>5&#39;-Fusionspartner (DNA_Fusion_Partner)</legend>",
					"<legend>3&#39;-Fusionspartner (RNA_Fusion_Partner)</legend>", "<legend>Gen (Gen_Kodierung)</legend>",
					"<legend>Positionsbereich</legend>", "value=\"HGNC:3430 ERG\"", "value=\"BRAF\"");
	}

	/** MTB-139: an Einfache_Variante is checked and saved with its NGS-Bericht; the page returns to its section. */
	@Test
	void einfacheVarianteIsCheckedAndSaved() throws Exception {
		when(ngsBerichte.getAll(5L)).thenReturn(List.of(ngsBericht(7L)));

		mvc.perform(post("/episodes/5/ngs-berichte/7/einfache-variante").param("action", "save")
			.param("rows[0].values[genSymbol]", "BRAF").param("rows[0].values[dnaChange]", "NM_004333.6:c.1799T>A")
			.param("rows[0].values[allelicFrequency]", "30.25").param("rows[0].values[positionStart]", "140753336")
			.param("rows[1].values[genSymbol]", "TP53"))
			.andExpect(redirectedUrl("/episodes/5/parts/ngs-bericht#ngs-7-einfache-variante"))
			.andExpect(flash().attribute("message", "Einfache Variante saved."));
		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<EpisodePartRow>> rows = ArgumentCaptor.forClass(List.class);
		verify(ngsBerichte).saveParts(eq(5L), eq(7L), eq(NgsPartType.EINFACHE_VARIANTE), rows.capture());
		assertThat(rows.getValue()).hasSize(2).first().satisfies(row -> assertThat(row.getValues())
			.containsEntry("genSymbol", "BRAF").containsEntry("allelicFrequency", "30.25")
			.containsEntry("positionStart", "140753336"));

		badNgsPart("einfache-variante", "allelicFrequency", "101", "Allelfrequenz (%): enter a number from 0 to 100.");
		badNgsPart("einfache-variante", "chromosom", "LA99999-9", "Chromosom: choose one of the list.");
		badNgsPart("einfache-variante", "positionEnde", "x", "Ende: enter a whole number.");
	}
}
