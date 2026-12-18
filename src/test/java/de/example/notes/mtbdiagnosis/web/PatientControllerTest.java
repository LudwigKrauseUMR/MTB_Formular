package de.example.notes.mtbdiagnosis.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeSummary;
import de.example.notes.mtbdiagnosis.dto.patient.PatientForm;
import de.example.notes.mtbdiagnosis.dto.patient.PatientNavigation;
import de.example.notes.mtbdiagnosis.dto.patient.PatientSummary;
import de.example.notes.mtbdiagnosis.dto.patient.PatientView;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.FhirValidationService;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import de.example.notes.mtbdiagnosis.service.MtbFhirExportService;
import de.example.notes.mtbdiagnosis.service.PatientNotFoundException;
import de.example.notes.mtbdiagnosis.service.PatientService;
import de.example.notes.mtbdiagnosis.service.SearchService;

/** MTB-123: patient pages and the patient as root of the navigation tree. Same configuration as the other web tests. */
@WebMvcTest({ MtbDiagnosisController.class, HomeController.class, EpisodeController.class, PatientController.class,
		SearchController.class })
@Import(MtbDiagnosisFormValidator.class)
class PatientControllerTest {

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
	SearchService search;

	private static EpisodeNavigation episode(long pk, LocalDate anmeldedatum, long diagnosisPk) {
		return new EpisodeNavigation(pk, "P-1", anmeldedatum,
				List.of(new EpisodeNavigation.DiagnosisLink(diagnosisPk, "C" + diagnosisPk)), Map.of());
	}

	@BeforeEach
	void stubs() {
		EpisodeNavigation first = episode(5L, LocalDate.of(2025, 1, 10), 11L);
		EpisodeNavigation second = episode(6L, LocalDate.of(2026, 9, 22), 12L);
		when(episodes.patientNavigation(1L)).thenReturn(new PatientNavigation(1L, "P-1", List.of(first, second)));
		when(episodes.patientNavigation("P-1")).thenReturn(new PatientNavigation(1L, "P-1", List.of(first, second)));
		when(episodes.navigation(6L)).thenReturn(second);
		when(episodes.get(6L)).thenReturn(new EpisodeForm("P-1", LocalDate.of(2026, 9, 22)));
		when(patients.get(1L)).thenReturn(new PatientView(1L, "P-1", "Female", LocalDate.of(1968, 9, 14), null, "Alive",
				"57 Years", "GKV – statutory health insurance", "109519005", "13003000", "UMR"));
		when(patients.episodes(1L)).thenReturn(List.of(new EpisodeSummary(5L, "P-1", LocalDate.of(2025, 1, 10), 1, 0),
				new EpisodeSummary(6L, "P-1", LocalDate.of(2026, 9, 22), 1, 4)));
		when(patients.get(99L)).thenThrow(new PatientNotFoundException(99L));
	}

	@Test
	void listShowsPatients() throws Exception {
		when(patients.findAll()).thenReturn(List.of(new PatientSummary(1L, "P-1", "Female", LocalDate.of(1968, 9, 14), 2, 2)));

		mvc.perform(get("/patients"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"/patients/1\"")))
			.andExpect(content().string(containsString("14.09.1968")))
			.andExpect(content().string(containsString("href=\"/search\"")))
			.andExpect(content().string(containsString("href=\"/patients/new\"")));
	}

	@Test
	void emptyList() throws Exception {
		when(patients.findAll()).thenReturn(List.of());
		mvc.perform(get("/patients")).andExpect(content().string(containsString("No patients recorded yet.")));
	}

	@Test
	void patientPageShowsDataEpisodesAndTreeWithAllEpisodesClosed() throws Exception {
		String html = mvc.perform(get("/patients/1")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		assertThat(html).contains("Female", "14.09.1968", "109519005", "href=\"/episodes/new?patient=1\"",
				">Episode 22.09.2026</a></td>");
		int start = html.indexOf("<nav class=\"toc tree\"");
		String tree = html.substring(start, html.indexOf("</nav>", start));
		assertThat(tree).contains("Patient <span>P-1</span>", "Episode 10.01.2025", "Episode 22.09.2026",
				"href=\"/episodes/5/parts/vortherapie\"", "href=\"/episodes/6/parts/vortherapie\"", "+ New episode");
		assertThat(tree).as("patient is current").contains("href=\"/patients/1\" class=\"current\"");
		assertThat(tree).as("no episode opened").doesNotContain("<details open=\"open\">");
	}

	@Test
	void episodePageOpensOnlyItsEpisodeBelowThePatient() throws Exception {
		String html = mvc.perform(get("/episodes/6")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();
		int start = html.indexOf("<nav class=\"toc tree\"");
		String tree = html.substring(start, html.indexOf("</nav>", start));

		assertThat(tree).containsSubsequence("href=\"/patients/1\"", "Episode 10.01.2025", "Episode 22.09.2026");
		int second = tree.indexOf("Episode 22.09.2026");
		assertThat(tree.substring(tree.lastIndexOf("<details", second), second)).contains("open");
		int first = tree.indexOf("Episode 10.01.2025");
		assertThat(tree.substring(tree.lastIndexOf("<details", first), first)).doesNotContain("open");
		assertThat(html).as("episode links to its patient").contains("href=\"/patients/1\"><code>P-1</code>");
	}

	@Test
	void newEpisodeForThePatientFixesItsId() throws Exception {
		mvc.perform(get("/episodes/new").param("patient", "1"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("value=\"P-1\"")))
			.andExpect(content().string(containsString("readonly")))
			.andExpect(content().string(containsString("A further episode of care of this patient.")))
			.andExpect(content().string(containsString("<span class=\"current\">New episode</span>")));
	}

	@Test
	void newPatientIsCreated() throws Exception {
		mvc.perform(get("/patients/new")).andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"patientId\"")));
		when(patients.create(any())).thenReturn(3L);

		mvc.perform(post("/patients").param("patientId", " P-3 "))
			.andExpect(redirectedUrl("/patients/3"))
			.andExpect(flash().attribute("message", "Patient saved."));

		ArgumentCaptor<PatientForm> form = ArgumentCaptor.forClass(PatientForm.class);
		verify(patients).create(form.capture());
		assertThat(form.getValue().getPatientId()).isEqualTo("P-3");
	}

	@Test
	void newPatientWithoutIdOrWithAnExistingIdAnswers400() throws Exception {
		mvc.perform(post("/patients").param("patientId", " "))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Patient ID is required.")));
		when(patients.exists("P-1")).thenReturn(true);
		mvc.perform(post("/patients").param("patientId", "P-1"))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("A patient with this ID exists already.")));
		mvc.perform(post("/patients").param("patientId", "x".repeat(256))).andExpect(status().isBadRequest());
		verify(patients, never()).create(any());
	}

	@Test
	void unknownPatientAnswers404() throws Exception {
		mvc.perform(get("/patients/99")).andExpect(status().isNotFound());
	}
}
