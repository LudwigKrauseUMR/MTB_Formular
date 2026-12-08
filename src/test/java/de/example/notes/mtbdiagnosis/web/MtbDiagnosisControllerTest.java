package de.example.notes.mtbdiagnosis.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
import java.util.LinkedHashMap;
import java.util.Map;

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
import de.example.notes.mtbdiagnosis.service.DuplicateDiagnosisIdException;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisNotFoundException;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;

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
		p.add("code.system", TestData.ICD10_SYSTEM);
		p.add("code.display", " ");
		p.add("topography.code", "C34.1");
		p.add("type.history[0].value.code", "main");
		p.add("type.history[0].date", "2026-03-01");
		p.add("grading.history[0].date", "2026-03-02");
		p.add("grading.history[0].codes[0].code", "G3");
		p.add("staging.history[0].date", "2026-03-03");
		p.add("staging.history[0].method.code", "clinical");
		p.add("staging.history[0].tnmClassification.tumor.code", "T2");
		p.add("staging.history[0].tnmClassification.nodes.code", "N1");
		p.add("staging.history[0].tnmClassification.metastasis.code", "M0");
		p.add("germlineCodes[0].code", "Z80.1");
		p.add("histology[0].id", "H-1");
		p.add("guidelineTreatmentStatus.code", "non-exhausted");
		p.add("notes[0]", "A note");
		p.add("notes[1]", "  ");
		return p;
	}

	static MockHttpServletRequestBuilder postForm(String url, MultiValueMap<String, String> params) {
		return post(url).params(params);
	}

	private MtbDiagnosis createdDiagnosis() {
		ArgumentCaptor<MtbDiagnosis> captor = ArgumentCaptor.forClass(MtbDiagnosis.class);
		verify(service).create(captor.capture());
		return captor.getValue();
	}

	@Test
	void rootRedirectsToOverview() throws Exception {
		mvc.perform(get("/")).andExpect(status().isFound()).andExpect(redirectedUrl("/mtb-diagnoses"));
	}

	@Test
	void listShowsDiagnoses() throws Exception {
		MtbDiagnosis diagnosis = TestData.fullDiagnosis("D-7");
		diagnosis.setRecordedOn(TestData.date(2026, 1, 2));
		Map<Long, MtbDiagnosis> all = new LinkedHashMap<>();
		all.put(7L, diagnosis);
		when(service.findAll()).thenReturn(all);

		mvc.perform(get("/mtb-diagnoses"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/list"))
			.andExpect(content().string(containsString("D-7")))
			.andExpect(content().string(containsString("href=\"/mtb-diagnoses/7\"")))
			.andExpect(content().string(containsString("02.01.2026")));
	}

	@Test
	void emptyListShowsHint() throws Exception {
		when(service.findAll()).thenReturn(Map.of());

		mvc.perform(get("/mtb-diagnoses"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("No diagnoses recorded yet.")));
	}

	@Test
	void newFormRendersWithDefaults() throws Exception {
		mvc.perform(get("/mtb-diagnoses/new"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(model().attribute("diagnosis", org.hamcrest.Matchers.instanceOf(MtbDiagnosis.class)))
			.andExpect(content().string(containsString(TestData.ICD10_SYSTEM)))
			.andExpect(content().string(containsString("name=\"type.history[0].value.code\"")))
			.andExpect(content().string(containsString("<option value=\"main\">")));
	}

	@Test
	void createWithValidDataSavesMv64eDtoAndRedirects() throws Exception {
		when(service.create(any())).thenReturn(42L);

		mvc.perform(postForm("/mtb-diagnoses", validParams()))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses/42"));

		MtbDiagnosis saved = createdDiagnosis();
		assertThat(saved.getId()).isEqualTo("D-1");
		assertThat(saved.getRecordedOn()).isEqualTo(TestData.date(2026, 3, 1));
		assertThat(saved.getType().getHistory().get(0).getValue().getCode())
			.isEqualTo(MtbDiagnosisTypeCoding.CodeEnum.MAIN);
		assertThat(saved.getGrading().getHistory().get(0).getCodes().get(0).getCode()).isEqualTo("G3");
		assertThat(saved.getStaging().getHistory().get(0).getMethod().getCode())
			.isEqualTo(TumorStagingMethodCoding.CodeEnum.CLINICAL);
		assertThat(saved.getStaging().getHistory().get(0).getTnmClassification().getNodes().getCode()).isEqualTo("N1");
		assertThat(saved.getGermlineCodes()).extracting(Coding::getCode).containsExactly("Z80.1");
		assertThat(saved.getGuidelineTreatmentStatus().getCode())
			.isEqualTo(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum.NON_EXHAUSTED);
		assertThat(saved.getCode().getDisplay()).as("blank input bound as null").isNull();
	}

	@Test
	void emptyOptionalPartsAreSavedAsNull() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.remove("staging.history[0].tnmClassification.tumor.code");
		params.remove("staging.history[0].tnmClassification.nodes.code");
		params.remove("staging.history[0].tnmClassification.metastasis.code");
		params.add("staging.history[0].tnmClassification.tumor.system", "UICC");
		params.set("guidelineTreatmentStatus.code", "");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isFound());

		MtbDiagnosis saved = createdDiagnosis();
		assertThat(saved.getStaging().getHistory().get(0).getTnmClassification()).isNull();
		assertThat(saved.getGuidelineTreatmentStatus()).isNull();
	}

	@Test
	void createWithMissingRequiredFieldsReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.remove("id");
		params.remove("code.code");
		params.remove("type.history[0].value.code");
		params.set("type.history[0].date", "not-a-date");
		params.remove("staging.history[0].method.code");
		params.remove("grading.history[0].codes[0].code");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(model().attributeHasFieldErrors("diagnosis", "id", "code.code", "type.history[0].value.code",
					"type.history[0].date", "staging.history[0].method.code", "grading.history[0].codes"))
			.andExpect(content().string(containsString("Diagnosis ID is required")))
			.andExpect(content().string(containsString("Type is required")));
		verify(service, never()).create(any());
	}

	@Test
	void tooLongValueReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.set("code.display", "x".repeat(256));
		params.set("notes[0]", "x".repeat(4001));

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("diagnosis", "code.display", "notes[0]"));
	}

	@Test
	void unknownCodeReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.set("type.history[0].value.code", "MAIN");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrorCode("diagnosis", "type.history[0].value.code", "typeMismatch"));
		verify(service, never()).create(any());
	}

	@Test
	void createWithoutTypeHistoryReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("action", "remove-type:0");
		// removing the only row just re-renders the form ...
		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(model().attribute("diagnosis", hasProperty("type", hasProperty("history", empty()))));
		// ... but saving without any type entry is rejected

		MultiValueMap<String, String> noTypes = validParams();
		noTypes.remove("type.history[0].value.code");
		noTypes.remove("type.history[0].date");
		mvc.perform(postForm("/mtb-diagnoses", noTypes))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("diagnosis", "type.history"))
			.andExpect(content().string(containsString("At least one diagnosis type entry is required")));
	}

	@Test
	void incompleteTnmReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.remove("staging.history[0].tnmClassification.nodes.code");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("diagnosis", "staging.history[0].tnmClassification.nodes.code"))
			.andExpect(content().string(containsString("N is required when a TNM classification is entered")));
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
	void germlineCodesBindAsSetInRowOrder() throws Exception {
		when(service.create(any())).thenReturn(1L);
		MultiValueMap<String, String> params = validParams();
		params.add("germlineCodes[2].code", "Z80.3");
		params.add("germlineCodes[1].code", "Z80.0");
		params.add("germlineCodes[1].system", TestData.ICD10_SYSTEM);
		params.add("germlineCodes[3].code", "Z80.3");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isFound());

		MtbDiagnosis saved = createdDiagnosis();
		assertThat(saved.getGermlineCodes()).extracting(Coding::getCode).containsExactly("Z80.1", "Z80.0", "Z80.3");
		assertThat(saved.getGermlineCodes()).extracting(Coding::getSystem)
			.containsExactly(null, TestData.ICD10_SYSTEM, null);
	}

	@Test
	void germlineCodeWithoutCodeReturns400WithRowPath() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("germlineCodes[1].display", "no code");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("diagnosis", "germlineCodes[1].code"))
			.andExpect(content().string(containsString("value=\"no code\"")));
	}

	@Test
	void germlineRowIndexTooLargeReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("germlineCodes[100000].code", "X");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isBadRequest());
		verify(service, never()).create(any());
	}

	@Test
	void germlineRowActions() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("germlineCodes[1].code", "Z80.0");
		params.add("action", "remove-germline:0");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(model().attribute("diagnosis", hasProperty("germlineCodes", hasSize(1))))
			.andExpect(content().string(containsString("value=\"Z80.0\"")))
			.andExpect(content().string(not(containsString("value=\"Z80.1\""))));

		params.set("action", "add-germline");
		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(model().attribute("diagnosis", hasProperty("germlineCodes", hasSize(3))))
			.andExpect(content().string(containsString("name=\"germlineCodes[2].code\"")));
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
			.andExpect(content().string(containsString("name=\"grading.history[0].codes[0].code\"")));
		verify(service, never()).create(any());
	}

	@Test
	void addStagingRowHasTnmInputsWithSystem() throws Exception {
		MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
		params.add("action", "add-staging");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"staging.history[0].tnmClassification.tumor.code\"")))
			.andExpect(content().string(containsString("name=\"staging.history[0].method.code\"")));
	}

	@Test
	void nestedRemoveActionRemovesRow() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("grading.history[0].codes[1].code", "G2");
		params.add("action", "remove-grading-code:0:0");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(model().attribute("diagnosis", hasProperty("grading", hasProperty("history", hasSize(1)))))
			.andExpect(content().string(containsString("value=\"G2\"")))
			.andExpect(content().string(not(containsString("value=\"G3\""))));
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
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));

		mvc.perform(get("/mtb-diagnoses/3"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/detail"))
			.andExpect(content().string(containsString("Bronchialkarzinom Oberlappen")))
			.andExpect(content().string(containsString("Guideline therapies exhausted")))
			.andExpect(content().string(containsString("Main diagnosis")))
			.andExpect(content().string(containsString("Pathologic")))
			.andExpect(content().string(containsString("01.03.2026")))
			.andExpect(content().string(containsString("Z80.1")));
	}

	@Test
	void showRendersDiagnosisWithoutOptionalParts() throws Exception {
		MtbDiagnosis minimal = TestData.fullDiagnosis("D-4");
		minimal.setGrading(null);
		minimal.setStaging(null);
		minimal.setGermlineCodes(null);
		minimal.setHistology(null);
		minimal.setNotes(null);
		minimal.setGuidelineTreatmentStatus(null);
		when(service.get(4L)).thenReturn(minimal);

		mvc.perform(get("/mtb-diagnoses/4"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("D-4")));
	}

	@Test
	void unknownDiagnosisReturns404() throws Exception {
		when(service.get(99L)).thenThrow(new MtbDiagnosisNotFoundException(99L));

		mvc.perform(get("/mtb-diagnoses/99")).andExpect(status().isNotFound());
		mvc.perform(get("/mtb-diagnoses/99/edit")).andExpect(status().isNotFound());
	}

	@Test
	void editFormIsPrefilled() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));

		mvc.perform(get("/mtb-diagnoses/3/edit"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(content().string(containsString("action=\"/mtb-diagnoses/3\"")))
			.andExpect(content().string(containsString("value=\"D-3\"")))
			.andExpect(content().string(containsString("value=\"2026-03-01\"")))
			.andExpect(content().string(containsString("<option value=\"exhausted\" selected=\"selected\">")))
			.andExpect(content().string(containsString("<option value=\"pathologic\" selected=\"selected\">")));
	}

	@Test
	void updateWithValidDataRedirects() throws Exception {
		mvc.perform(postForm("/mtb-diagnoses/3", validParams()))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses/3"));
		verify(service).update(eq(3L), any(MtbDiagnosis.class));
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
		doThrow(new DuplicateDiagnosisIdException("D-1")).when(service).update(eq(3L), any());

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
