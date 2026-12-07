package de.example.notes.mtbdiagnosis.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

	@Autowired
	MockMvc mvc;

	@Test
	void enterDiagnosisAndSeeItEverywhere() throws Exception {
		var params = MtbDiagnosisControllerTest.validParams();
		params.set("id", "FLOW-1");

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
			.andExpect(content().string(containsString("value=\"FLOW-1\"")))
			.andExpect(content().string(containsString("value=\"G3\"")));

		mvc.perform(post(location + "/delete")).andExpect(status().isFound());
		mvc.perform(get(location)).andExpect(status().isNotFound());
	}
}
