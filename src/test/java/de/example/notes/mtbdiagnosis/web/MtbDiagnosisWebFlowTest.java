package de.example.notes.mtbdiagnosis.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Full stack: form post -> service -> H2 -> detail page, list page and edit form rendered from the database. */
@SpringBootTest
@AutoConfigureMockMvc
class MtbDiagnosisWebFlowTest {

	private static final Pattern UUID = Pattern
		.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

	@Autowired
	MockMvc mvc;

	@Test
	void enterDiagnosisAndSeeItEverywhere() throws Exception {
		var params = MtbDiagnosisControllerTest.validParams();
		params.set("episodePk", createdEpisode("FLOW-1"));

		MvcResult created = mvc.perform(post("/mtb-diagnoses").params(params))
			.andExpect(status().isFound())
			.andExpect(flash().attribute("message", "Diagnosis saved."))
			.andReturn();
		String location = created.getResponse().getRedirectedUrl();

		mvc.perform(get(location))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("FLOW-1")))
			.andExpect(content().string(containsString("Guideline therapies not exhausted")))
			.andExpect(content().string(containsString("T2")))
			.andExpect(content().string(containsString("A note")));

		mvc.perform(get("/mtb-diagnoses"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("FLOW-1")));

		mvc.perform(get(location + "/edit"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("<code>FLOW-1</code></a>")))
			.andExpect(content().string(containsString("value=\"G3\"")));

		mvc.perform(post(location + "/delete")).andExpect(status().isFound());
		mvc.perform(get(location)).andExpect(status().isNotFound());
	}

	/** MTB-106: only the patient ID is entered; everything else stays empty, through H2 and back. */
	@Test
	void diagnosisWithOnlyPatientIdCanBeSavedShownAndEdited() throws Exception {
		MvcResult created = mvc.perform(post("/mtb-diagnoses").param("episodePk", createdEpisode("FLOW-MIN"))
			.param("diagnosis.code.system", "http://fhir.de/CodeSystem/bfarm/icd-10-gm")
			.param("diagnosis.type.history[0].value.code", "")
			.param("diagnosis.type.history[0].date", ""))
			.andExpect(status().isFound())
			.andReturn();
		String location = created.getResponse().getRedirectedUrl();

		MvcResult detail = mvc.perform(get(location))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("FLOW-MIN")))
			.andReturn();
		Matcher id = UUID.matcher(detail.getResponse().getContentAsString());
		assertThat(id.find()).as("generated diagnosis ID shown").isTrue();

		mvc.perform(get(location + "/edit"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("<output>" + id.group() + "</output>")));

		mvc.perform(post(location).param("diagnosis.staging.history[0].date", "2026-03-03"))
			.andExpect(status().isFound());
		mvc.perform(get(location))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString(id.group())))
			.andExpect(content().string(containsString("03.03.2026 · method not specified")));
	}

	/** MTB-124: patient data is entered in the patient form; diagnoses refer to the patient and keep its data. */
	@Test
	void enterPatientThenSeveralDiagnosesAndSeeItAgain() throws Exception {
		String patient = createPatient("FLOW-PAT");
		mvc.perform(get(patient))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("FLOW-PAT")))
			.andExpect(content().string(containsString("17.05.1960")))
			.andExpect(content().string(containsString("Deceased")))
			.andExpect(content().string(containsString("60 Years")))
			.andExpect(content().string(containsString("101575519")));
		mvc.perform(get(patient + "/edit"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"patient.dateOfDeath\" value=\"2026-02-01\"")))
			.andExpect(content().string(containsString("<option value=\"GKV\" selected=\"selected\">")));

		var params = MtbDiagnosisControllerTest.validParams();
		params.set("episodePk", createdEpisodeOf("FLOW-PAT"));
		String first = mvc.perform(post("/mtb-diagnoses").params(params)).andExpect(status().isFound()).andReturn()
			.getResponse().getRedirectedUrl();
		params.set("diagnosis.code.code", "C78.0");
		String second = mvc.perform(post("/mtb-diagnoses").params(params)).andExpect(status().isFound()).andReturn()
			.getResponse().getRedirectedUrl();

		mvc.perform(get(first))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"" + patient + "\"><code>FLOW-PAT</code></a>")));
		mvc.perform(get(patient))
			.andExpect(content().string(containsString("17.05.1960")))
			.andExpect(content().string(containsString("href=\"" + first + "\">C34.1</a>")))
			.andExpect(content().string(containsString("href=\"" + second + "\">C78.0</a>")));
	}

	@Tag("fhir")
	@Test
	void exportStoredDiagnosisAsFhirXml() throws Exception {
		var params = MtbDiagnosisControllerTest.validParams();
		params.set("episodePk", createdEpisode("FLOW-FHIR"));
		String location = mvc.perform(post("/mtb-diagnoses").params(params))
			.andExpect(status().isFound())
			.andReturn()
			.getResponse()
			.getRedirectedUrl();

		String xml = mvc.perform(get(location + "/fhir.xml"))
			.andExpect(status().isOk())
			.andExpect(header().string("Content-Disposition", containsString("attachment; filename=\"MTB-diagnosis-")))
			.andReturn()
			.getResponse()
			.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
		assertThat(xml).startsWith("<Bundle xmlns=\"http://hl7.org/fhir\">")
			.contains("<value value=\"FLOW-FHIR\"")
			.contains("<birthDate value=\"1960-05-17\"")
			.contains("<code value=\"C34.1\"")
			.contains("<recordedDate value=\"2026-03-01\"");
	}

	/**
	 * MTB-126: a diagnosis is created within a Molekulares Tumorboard (episode) of a stored patient; stores the
	 * patient and one of its episodes and returns the episode's key.
	 */
	private String createdEpisode(String patientId) throws Exception {
		createPatient(patientId);
		return createdEpisodeOf(patientId);
	}

	/** MTB-126: a new Molekulares Tumorboard (episode) of the stored patient; returns its key. */
	private String createdEpisodeOf(String patientId) throws Exception {
		String location = mvc.perform(post("/episodes").param("patientId", patientId).param("anmeldedatum", "2026-02-10"))
			.andExpect(status().isFound())
			.andReturn()
			.getResponse()
			.getRedirectedUrl();
		// MTB-128: a new Molekulares Tumorboard opens on its Allgemein page, /episodes/<key>/allgemein.
		String key = location.substring(0, location.lastIndexOf("/allgemein"));
		return key.substring(key.lastIndexOf('/') + 1);
	}

	/** Stores a patient with every field through the patient form; returns its page's URL. */
	private String createPatient(String patientId) throws Exception {
		var params = new org.springframework.util.LinkedMultiValueMap<String, String>();
		params.add("patient.id", patientId);
		MtbDiagnosisControllerTest.addPatientParams(params);
		return mvc.perform(post("/patients").params(params))
			.andExpect(status().isFound())
			.andReturn()
			.getResponse()
			.getRedirectedUrl();
	}

	@Tag("fhir")
	@Test
	void tumorausbreitungIsStoredShownAndExported() throws Exception {
		var params = MtbDiagnosisControllerTest.validParams();
		params.set("episodePk", createdEpisode("FLOW-TA"));
		params.add("tumorausbreitung.erstdiagnose.datum", "2025-09-15");
		params.add("tumorausbreitung.erstdiagnose.wert", "255127006");
		params.add("tumorausbreitung.molekularesTumorboard.datum", "2026-03-02");
		params.add("tumorausbreitung.molekularesTumorboard.wert", "128462008");
		String location = mvc.perform(post("/mtb-diagnoses").params(params))
			.andExpect(status().isFound())
			.andReturn()
			.getResponse()
			.getRedirectedUrl();

		mvc.perform(get(location))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Local tumor spread (SNOMED 255127006) · 15.09.2025")))
			.andExpect(content().string(containsString("Metastases (SNOMED 128462008) · 02.03.2026")));

		String xml = mvc.perform(get(location + "/fhir.xml"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
		assertThat(xml).contains("<Observation")
			.contains("<code value=\"C19251\"")
			.contains("<code value=\"473302008\"")
			.contains("<code value=\"93771000119109\"")
			.contains("<code value=\"371508000\"")
			.contains("<code value=\"255127006\"")
			.contains("<code value=\"128462008\"")
			.contains("<effectiveDateTime value=\"2025-09-15\"");
	}

	@Tag("fhir")
	@Test
	void whoGradZnsIsStoredShownAndExported() throws Exception {
		var params = MtbDiagnosisControllerTest.validParams();
		params.set("episodePk", createdEpisode("FLOW-WHO"));
		params.add("whoGradZns.grad", "396925001");
		String location = mvc.perform(post("/mtb-diagnoses").params(params))
			.andExpect(status().isFound())
			.andReturn()
			.getResponse()
			.getRedirectedUrl();

		mvc.perform(get(location))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("WHO grade IV (SNOMED 396925001)")));

		String xml = mvc.perform(get(location + "/fhir.xml"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
		assertThat(xml).contains("<code value=\"396920006\"")
			.contains("<code value=\"396921005\"")
			.contains("<code value=\"396925001\"");
	}

	/** MTB-141: the script that closes the sub-levels of a closed navigation node is served. */
	@Test
	void navTreeScriptIsServed() throws Exception {
		mvc.perform(get("/js/nav-tree.js"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("nav.toc.tree")))
			.andExpect(content().string(containsString("addEventListener('toggle'")));
	}

	@Test
	void valuePickerScriptIsServed() throws Exception {
		mvc.perform(get("/js/value-picker.js"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("select.value-picker")));
	}

	/**
	 * MTB-133: a browser kept using yesterday's scroll script from its cache, so saving still jumped. Scripts and
	 * stylesheets are linked with a hash of their content, are served under that name and are checked again on every
	 * use. Only the whole application has the filter that writes these links, so this is no {@code @WebMvcTest}.
	 */
	@Test
	void scriptsAndStylesheetsAreLinkedByTheirContentSoNoOldCopyIsUsed() throws Exception {
		String html = mvc.perform(get("/patients")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		for (String file : java.util.List.of("css/app", "js/value-picker", "js/scroll-position", "js/nav-tree")) {
			java.util.regex.Matcher link = java.util.regex.Pattern.compile("\"(/" + file + "-([0-9a-f]{32})\\.(?:js|css))\"")
				.matcher(html);
			assertThat(link.find()).as(file).isTrue();
			assertThat(html).as(file).doesNotContain("\"/" + file + ".");
			mvc.perform(get(link.group(1)))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-cache"))
				.andExpect(header().string("ETag", "W/\"" + link.group(2) + "\""));
		}
		mvc.perform(get("/js/scroll-position.js"))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", "no-cache"));
	}
}
