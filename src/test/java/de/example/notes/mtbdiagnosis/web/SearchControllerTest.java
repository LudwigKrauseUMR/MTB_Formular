package de.example.notes.mtbdiagnosis.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import de.example.notes.mtbdiagnosis.dto.search.SearchField;
import de.example.notes.mtbdiagnosis.dto.search.SearchHit;
import de.example.notes.mtbdiagnosis.dto.search.SearchResult;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.NgsBerichtService;
import de.example.notes.mtbdiagnosis.service.FhirValidationService;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import de.example.notes.mtbdiagnosis.service.MtbFhirExportService;
import de.example.notes.mtbdiagnosis.service.PatientService;
import de.example.notes.mtbdiagnosis.service.SearchService;

/** MTB-123: the search page. Same configuration as the other web tests. */
@WebMvcTest({ MtbDiagnosisController.class, HomeController.class, EpisodeController.class, NgsBerichtController.class, PatientController.class,
		SearchController.class })
@Import(MtbDiagnosisFormValidator.class)
class SearchControllerTest {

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
		when(search.fields()).thenReturn(List.of(new SearchField("patient.gender", "Patient", "Sex"),
				new SearchField("diagnosis.code", "Diagnosis", "Diagnosis code (ICD-10)"),
				new SearchField("vortherapie.wirkstoffe", "Vortherapie", "Wirkstoffe")));
		when(search.isField("patient.gender")).thenReturn(true);
		when(search.isField("diagnosis.code")).thenReturn(true);
	}

	@Test
	void emptyPageOffersEveryFieldInGroups() throws Exception {
		String html = mvc.perform(get("/search")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		assertThat(html).contains("<option value=\"\" selected=\"selected\">All fields</option>",
				"<optgroup label=\"Patient\">", "<option value=\"patient.gender\">Sex</option>",
				"<optgroup label=\"Vortherapie\">", "Enter a text or pick a field.");
		verify(search, never()).search(any(), any());
	}

	@Test
	void searchShowsHitsWithLinks() throws Exception {
		when(search.search("diagnosis.code", "C71")).thenReturn(new SearchResult(
				List.of(new SearchHit(1L, "P-1", "Diagnosis C71.1", "/mtb-diagnoses/11", "Diagnosis code (ICD-10)",
						"C71.1 – Bösartige Neubildung: Frontallappen")),
				false, 500));

		mvc.perform(get("/search").param("field", "diagnosis.code").param("q", " C71 "))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("<option value=\"diagnosis.code\" selected=\"selected\">")))
			.andExpect(content().string(containsString("value=\"C71\"")))
			.andExpect(content().string(containsString("href=\"/patients/1\"")))
			.andExpect(content().string(containsString("href=\"/mtb-diagnoses/11\"")))
			.andExpect(content().string(containsString("C71.1 – Bösartige Neubildung: Frontallappen")))
			.andExpect(content().string(containsString("1</span> value(s) found")));
	}

	@Test
	void searchAllFieldsAndNothingFound() throws Exception {
		when(search.search(null, "zzz")).thenReturn(new SearchResult(List.of(), false, 500));

		mvc.perform(get("/search").param("field", "").param("q", "zzz"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Nothing found.")))
			.andExpect(content().string(not(containsString("id=\"hits\""))));
	}

	@Test
	void truncatedResultSaysSo() throws Exception {
		when(search.search("patient.gender", "")).thenReturn(new SearchResult(
				List.of(new SearchHit(1L, "P-1", "Patient", "/patients/1", "Sex", "Female (female)")), true, 1));

		mvc.perform(get("/search").param("field", "patient.gender"))
			.andExpect(content().string(containsString("(only the first 1 shown)")));
	}

	@Test
	void unknownFieldOrTooLongTextAnswers400() throws Exception {
		mvc.perform(get("/search").param("field", "patient.password").param("q", "x")).andExpect(status().isBadRequest());
		mvc.perform(get("/search").param("q", "x".repeat(256))).andExpect(status().isBadRequest());
		verify(search, never()).search(any(), any());
	}
}
