package de.example.notes.mtbdiagnosis.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import de.example.notes.mtbdiagnosis.dto.patient.PatientDiagnosis;
import de.example.notes.mtbdiagnosis.dto.patient.PatientNavigation;
import de.example.notes.mtbdiagnosis.dto.patient.PatientSummary;
import de.example.notes.mtbdiagnosis.dto.patient.PatientView;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.NgsBerichtService;
import de.example.notes.mtbdiagnosis.service.FhirValidationService;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import de.example.notes.mtbdiagnosis.service.MtbFhirExportService;
import de.example.notes.mtbdiagnosis.service.PatientNotFoundException;
import de.example.notes.mtbdiagnosis.service.PatientService;
import de.example.notes.mtbdiagnosis.service.SearchService;
import dev.pcvolkmer.mv64e.model.GenderCoding;
import dev.pcvolkmer.mv64e.model.Patient;

/** MTB-123: patient pages and the patient as root of the navigation tree. Same configuration as the other web tests. */
@WebMvcTest({ MtbDiagnosisController.class, HomeController.class, EpisodeController.class, NgsBerichtController.class, PatientController.class,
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
	NgsBerichtService ngsBerichte;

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
				">Molekulares Tumorboard 22.09.2026</a></td>");
		int start = html.indexOf("<nav class=\"toc tree\"");
		String tree = html.substring(start, html.indexOf("</nav>", start));
		assertThat(tree).contains("Patient <span>P-1</span>", "Molekulares Tumorboard 10.01.2025", "Molekulares Tumorboard 22.09.2026",
				"href=\"/episodes/5/allgemein#vortherapie\"", "href=\"/episodes/6/allgemein#vortherapie\"", "+ New Molekulares Tumorboard");
		assertThat(tree).as("patient is current").contains("href=\"/patients/1\" class=\"current\"");
		assertThat(tree).as("no episode opened").doesNotContain("<details open=\"open\">");
	}

	@Test
	void episodePageOpensOnlyItsEpisodeBelowThePatient() throws Exception {
		when(service.get(12L)).thenReturn(de.example.notes.mtbdiagnosis.TestData.fullDiagnosis("D-12"));
		String html = mvc.perform(get("/episodes/6/allgemein")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();
		int start = html.indexOf("<nav class=\"toc tree\"");
		String tree = html.substring(start, html.indexOf("</nav>", start));

		assertThat(tree).containsSubsequence("href=\"/patients/1\"", "Molekulares Tumorboard 10.01.2025", "Molekulares Tumorboard 22.09.2026");
		int second = tree.indexOf("Molekulares Tumorboard 22.09.2026");
		assertThat(tree.substring(tree.lastIndexOf("<details", second), second)).contains("open");
		int first = tree.indexOf("Molekulares Tumorboard 10.01.2025");
		assertThat(tree.substring(tree.lastIndexOf("<details", first), first)).doesNotContain("open");
		// MTB-128: the Tumorboard opens on Allgemein; it links to its patient in the tree and shows the patient ID.
		assertThat(tree).as("episode links to its patient").contains("href=\"/patients/1\"");
		assertThat(html).contains("name=\"patientId\"", "value=\"P-1\"");
	}

	@Test
	void newEpisodeForThePatientFixesItsId() throws Exception {
		mvc.perform(get("/episodes/new").param("patient", "1"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("value=\"P-1\"")))
			.andExpect(content().string(containsString("readonly")))
			.andExpect(content().string(containsString("A further Molekulares Tumorboard of this patient.")))
			.andExpect(content().string(containsString("<span class=\"current\">New Molekulares Tumorboard</span>")));
	}

	@Test
	void newPatientFormHasEveryPatientField() throws Exception {
		mvc.perform(get("/patients/new"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"patient.id\"")))
			.andExpect(content().string(containsString("name=\"patient.gender.code\"")))
			.andExpect(content().string(containsString("name=\"patient.birthDate\"")))
			.andExpect(content().string(containsString("name=\"patient.vitalStatus.code\"")))
			.andExpect(content().string(containsString("name=\"patient.dateOfDeath\"")))
			.andExpect(content().string(containsString("name=\"patient.age.value\"")))
			.andExpect(content().string(containsString("name=\"patient.age.unit\"")))
			.andExpect(content().string(containsString("name=\"patient.healthInsurance.type.code\"")))
			.andExpect(content().string(containsString("name=\"patient.healthInsurance.reference.id\"")))
			.andExpect(content().string(containsString("name=\"patient.address.municipalityCode\"")))
			.andExpect(content().string(containsString("name=\"patient.managingSite.code\"")))
			.andExpect(content().string(containsString("<option value=\"female\">Female</option>")));
	}

	@Test
	void newPatientIsCreatedWithItsData() throws Exception {
		when(patients.create(any())).thenReturn(3L);

		mvc.perform(post("/patients").param("patient.id", " P-3 ")
			.param("patient.gender.code", "female")
			.param("patient.birthDate", "1968-09-14")
			.param("patient.vitalStatus.code", "alive")
			.param("patient.age.value", "57")
			.param("patient.age.unit", "Years")
			.param("patient.healthInsurance.type.code", "GKV")
			.param("patient.healthInsurance.reference.id", "109519005")
			.param("patient.address.municipalityCode", "13003000")
			.param("patient.managingSite.code", "UMR"))
			.andExpect(redirectedUrl("/patients/3"))
			.andExpect(flash().attribute("message", "Patient saved."));

		ArgumentCaptor<Patient> data = ArgumentCaptor.forClass(Patient.class);
		verify(patients).create(data.capture());
		Patient p = data.getValue();
		assertThat(p.getId()).isEqualTo("P-3");
		assertThat(p.getGender().getCode()).isEqualTo(GenderCoding.CodeEnum.FEMALE);
		assertThat(p.getBirthDate()).isNotNull();
		assertThat(p.getAge().getValue()).isEqualByComparingTo("57");
		assertThat(p.getHealthInsurance().getReference().getId()).isEqualTo("109519005");
		assertThat(p.getAddress().getMunicipalityCode()).isEqualTo("13003000");
		assertThat(p.getManagingSite().getCode()).isEqualTo("UMR");
	}

	@Test
	void emptyOptionalFieldsAreNotStored() throws Exception {
		when(patients.create(any())).thenReturn(3L);
		mvc.perform(post("/patients").param("patient.id", "P-4").param("patient.gender.code", "")
			.param("patient.healthInsurance.reference.id", "").param("patient.address.municipalityCode", ""))
			.andExpect(redirectedUrl("/patients/3"));

		ArgumentCaptor<Patient> data = ArgumentCaptor.forClass(Patient.class);
		verify(patients).create(data.capture());
		assertThat(data.getValue().getGender()).isNull();
		assertThat(data.getValue().getHealthInsurance()).isNull();
		assertThat(data.getValue().getAddress()).isNull();
	}

	@Test
	void newPatientWithoutIdOrWithAnExistingIdOrInvalidDataAnswers400() throws Exception {
		mvc.perform(post("/patients").param("patient.id", " "))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Patient ID is required.")));
		when(patients.exists("P-1")).thenReturn(true);
		mvc.perform(post("/patients").param("patient.id", "P-1"))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("A patient with this ID exists already.")));
		mvc.perform(post("/patients").param("patient.id", "x".repeat(256))).andExpect(status().isBadRequest());
		mvc.perform(post("/patients").param("patient.id", "P-5").param("patient.birthDate", "14.09.1968"))
			.andExpect(status().isBadRequest());
		mvc.perform(post("/patients").param("patient.id", "P-5").param("patient.birthDate", "2999-01-01"))
			.andExpect(status().isBadRequest());
		mvc.perform(post("/patients").param("patient.id", "P-5").param("patient.age.value", "-3"))
			.andExpect(status().isBadRequest());
		verify(patients, never()).create(any());
	}

	@Test
	void editFormShowsStoredDataAndKeepsTheId() throws Exception {
		when(patients.getData(1L)).thenReturn(new Patient().id("P-1").gender(new GenderCoding().code(GenderCoding.CodeEnum.FEMALE)));

		String html = mvc.perform(get("/patients/1/edit")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();
		assertThat(html).contains("value=\"P-1\"", "readonly", "<option value=\"female\" selected=\"selected\">Female</option>",
				"href=\"/patients/1/edit\" class=\"current\"");

		mvc.perform(post("/patients/1").param("patient.id", "OTHER").param("patient.gender.code", "male"))
			.andExpect(redirectedUrl("/patients/1"))
			.andExpect(flash().attribute("message", "Patient updated."));
		ArgumentCaptor<Patient> data = ArgumentCaptor.forClass(Patient.class);
		verify(patients).update(eq(1L), data.capture());
		assertThat(data.getValue().getId()).isEqualTo("P-1");
		assertThat(data.getValue().getGender().getCode()).isEqualTo(GenderCoding.CodeEnum.MALE);
	}

	@Test
	void invalidEditAnswers400() throws Exception {
		mvc.perform(post("/patients/1").param("patient.dateOfDeath", "yesterday")).andExpect(status().isBadRequest());
		verify(patients, never()).update(any(), any());
	}

	@Test
	void patientPageListsSeveralDiagnosesWithTheirEpisodes() throws Exception {
		when(patients.diagnoses(1L)).thenReturn(List.of(
				new PatientDiagnosis(11L, "C11", LocalDate.of(2025, 1, 12), 5L, LocalDate.of(2025, 1, 10)),
				new PatientDiagnosis(12L, "C12", null, 6L, LocalDate.of(2026, 9, 22))));

		mvc.perform(get("/patients/1"))
			.andExpect(content().string(containsString("href=\"/mtb-diagnoses/11\">C11</a>")))
			.andExpect(content().string(containsString("href=\"/mtb-diagnoses/12\">C12</a>")))
			.andExpect(content().string(containsString("href=\"/episodes/6\">Molekulares Tumorboard 22.09.2026</a>")))
			.andExpect(content().string(containsString("href=\"/patients/1/edit\"")));
	}

	@Test
	void unknownPatientAnswers404() throws Exception {
		mvc.perform(get("/patients/99")).andExpect(status().isNotFound());
	}
}
