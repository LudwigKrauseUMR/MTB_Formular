package de.example.notes.mtbdiagnosis.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import de.example.notes.mtbdiagnosis.TestData;
import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisForm;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisSummary;
import de.example.notes.mtbdiagnosis.service.DuplicateDiagnosisIdException;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisNotFoundException;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;

@WebMvcTest({ MtbDiagnosisController.class, HomeController.class })
@Import(MtbDiagnosisFormValidator.class)
class MtbDiagnosisControllerTest {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	MtbDiagnosisService service;

	/** Form parameters of a complete, valid submission. */
	static MultiValueMap<String, String> validParams() {
		MultiValueMap<String, String> p = new LinkedMultiValueMap<>();
		p.add("id", "D-1");
		p.add("patient.id", "P-1");
		p.add("patient.type", "Patient");
		p.add("recordedOn", "2026-03-01");
		p.add("code.code", "C34.1");
		p.add("code.system", MtbDiagnosisForm.ICD10_SYSTEM);
		p.add("topography.code", "C34.1");
		p.add("typeHistory[0].value", "MAIN");
		p.add("typeHistory[0].date", "2026-03-01");
		p.add("gradingHistory[0].date", "2026-03-02");
		p.add("gradingHistory[0].codes[0].code", "G3");
		p.add("stagingHistory[0].date", "2026-03-03");
		p.add("stagingHistory[0].method", "CLINICAL");
		p.add("stagingHistory[0].tnmClassification.tumor.code", "T2");
		p.add("stagingHistory[0].tnmClassification.nodes.code", "N1");
		p.add("stagingHistory[0].tnmClassification.metastasis.code", "M0");
		p.add("germlineCodes[0].code", "Z80.1");
		p.add("histology[0].id", "H-1");
		p.add("guidelineTreatmentStatus", "NON_EXHAUSTED");
		p.add("notes[0]", "A note");
		p.add("notes[1]", "  ");
		return p;
	}

	static MockHttpServletRequestBuilder postForm(String url, MultiValueMap<String, String> params) {
		return post(url).params(params);
	}

	@Test
	void rootRedirectsToOverview() throws Exception {
		mvc.perform(get("/")).andExpect(status().isFound()).andExpect(redirectedUrl("/mtb-diagnoses"));
	}

	@Test
	void listShowsDiagnoses() throws Exception {
		when(service.findAll())
			.thenReturn(List.of(new MtbDiagnosisSummary(7L, "D-7", "P-7", "C50.9", "Mammakarzinom", LocalDate.of(2026, 1, 2))));

		mvc.perform(get("/mtb-diagnoses"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/list"))
			.andExpect(content().string(org.hamcrest.Matchers.containsString("D-7")))
			.andExpect(content().string(org.hamcrest.Matchers.containsString("02.01.2026")));
	}

	@Test
	void newFormRendersWithDefaults() throws Exception {
		mvc.perform(get("/mtb-diagnoses/new"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(content().string(org.hamcrest.Matchers.containsString(MtbDiagnosisForm.ICD10_SYSTEM)))
			.andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"typeHistory[0].value\"")));
	}

	@Test
	void createWithValidDataSavesAndRedirects() throws Exception {
		when(service.create(any())).thenReturn(42L);

		mvc.perform(postForm("/mtb-diagnoses", validParams()))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses/42"));

		ArgumentCaptor<MtbDiagnosisForm> captor = ArgumentCaptor.forClass(MtbDiagnosisForm.class);
		verify(service).create(captor.capture());
		MtbDiagnosisForm saved = captor.getValue();
		assertThat(saved.getId()).isEqualTo("D-1");
		assertThat(saved.getRecordedOn()).isEqualTo(LocalDate.of(2026, 3, 1));
		assertThat(saved.getTypeHistory().get(0).getValue()).isEqualTo(DiagnosisTypeCode.MAIN);
		assertThat(saved.getGradingHistory().get(0).getCodes().get(0).getCode()).isEqualTo("G3");
		assertThat(saved.getStagingHistory().get(0).getMethod()).isEqualTo(StagingMethodCode.CLINICAL);
		assertThat(saved.getStagingHistory().get(0).getTnmClassification().getNodes().getCode()).isEqualTo("N1");
		assertThat(saved.getGuidelineTreatmentStatus()).isEqualTo(GuidelineTreatmentStatusCode.NON_EXHAUSTED);
		assertThat(saved.getCode().getDisplay()).as("blank input bound as null").isNull();
	}

	@Test
	void createWithMissingRequiredFieldsReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.remove("id");
		params.remove("code.code");
		params.remove("typeHistory[0].value");
		params.set("typeHistory[0].date", "not-a-date");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(model().attributeHasFieldErrors("diagnosis", "id", "code.code", "typeHistory[0].value",
					"typeHistory[0].date"));
		verify(service, never()).create(any());
	}

	@Test
	void createWithoutTypeHistoryReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("action", "remove-type:0");
		// removing the only row just re-renders the form ...
		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(model().attribute("diagnosis",
					org.hamcrest.Matchers.hasProperty("typeHistory", org.hamcrest.Matchers.empty())));
		// ... but saving without any type entry is rejected

		MultiValueMap<String, String> noTypes = validParams();
		noTypes.remove("typeHistory[0].value");
		noTypes.remove("typeHistory[0].date");
		mvc.perform(postForm("/mtb-diagnoses", noTypes))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("diagnosis", "typeHistory"));
	}

	@Test
	void incompleteTnmReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.remove("stagingHistory[0].tnmClassification.nodes.code");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("diagnosis", "stagingHistory[0].tnmClassification.nodes.code"));
	}

	@Test
	void futureRecordedOnReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.set("recordedOn", LocalDate.now().plusDays(1).toString());

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("diagnosis", "recordedOn"));
	}

	@Test
	void duplicateIdReturns409() throws Exception {
		when(service.create(any())).thenThrow(new DuplicateDiagnosisIdException("D-1"));

		mvc.perform(postForm("/mtb-diagnoses", validParams()))
			.andExpect(status().isConflict())
			.andExpect(model().attributeHasFieldErrorCode("diagnosis", "id", "duplicate"));
	}

	@Test
	void addRowActionReRendersFormWithoutSaving() throws Exception {
		MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
		params.add("action", "add-grading");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(model().hasNoErrors())
			.andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"gradingHistory[0].codes[0].code\"")));
		verify(service, never()).create(any());
	}

	@Test
	void nestedRemoveActionRemovesRow() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("gradingHistory[0].codes[1].code", "G2");
		params.add("action", "remove-grading-code:0:0");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(model().attribute("diagnosis",
					org.hamcrest.Matchers.hasProperty("gradingHistory", org.hamcrest.Matchers.hasSize(1))))
			.andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"G2\"")))
			.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("value=\"G3\""))));
	}

	@Test
	void invalidRowActionReturns400() throws Exception {
		MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
		params.add("action", "remove-staging:5");
		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isBadRequest());

		params.set("action", "explode");
		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isBadRequest());
	}

	@Test
	void showRendersDiagnosis() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullForm("D-3"));

		mvc.perform(get("/mtb-diagnoses/3"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/detail"))
			.andExpect(content().string(org.hamcrest.Matchers.containsString("Bronchialkarzinom Oberlappen")))
			.andExpect(content().string(org.hamcrest.Matchers.containsString("Guideline therapies exhausted")));
	}

	@Test
	void unknownDiagnosisReturns404() throws Exception {
		when(service.get(99L)).thenThrow(new MtbDiagnosisNotFoundException(99L));

		mvc.perform(get("/mtb-diagnoses/99")).andExpect(status().isNotFound());
		mvc.perform(get("/mtb-diagnoses/99/edit")).andExpect(status().isNotFound());
	}

	@Test
	void editFormIsPrefilled() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullForm("D-3"));

		mvc.perform(get("/mtb-diagnoses/3/edit"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(content().string(org.hamcrest.Matchers.containsString("action=\"/mtb-diagnoses/3\"")))
			.andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"D-3\"")));
	}

	@Test
	void updateWithValidDataRedirects() throws Exception {
		mvc.perform(postForm("/mtb-diagnoses/3", validParams()))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses/3"));
		verify(service).update(eq(3L), any());
	}

	@Test
	void updateWithInvalidDataReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.remove("patient.id");

		mvc.perform(postForm("/mtb-diagnoses/3", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("diagnosis", "patient.id"));
		verify(service, never()).update(any(), any());
	}

	@Test
	void updateWithDuplicateIdReturns409() throws Exception {
		org.mockito.Mockito.doThrow(new DuplicateDiagnosisIdException("D-1")).when(service).update(eq(3L), any());

		mvc.perform(postForm("/mtb-diagnoses/3", validParams())).andExpect(status().isConflict());
	}

	@Test
	void deleteRedirectsToOverview() throws Exception {
		mvc.perform(post("/mtb-diagnoses/3/delete"))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses"));
		verify(service).delete(3L);
	}
}
