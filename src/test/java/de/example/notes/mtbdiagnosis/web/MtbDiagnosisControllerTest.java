package de.example.notes.mtbdiagnosis.web;

import static org.mockito.Mockito.verifyNoInteractions;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodeNavigation;
import de.example.notes.mtbdiagnosis.dto.patient.PatientNavigation;
import de.example.notes.mtbdiagnosis.service.EpisodeService;
import de.example.notes.mtbdiagnosis.service.NgsBerichtService;
import de.example.notes.mtbdiagnosis.service.FhirValidationService;
import de.example.notes.mtbdiagnosis.dto.FhirValidationResult;
import de.example.notes.mtbdiagnosis.dto.FhirValidationIssue;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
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
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungWert;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungZeitpunkt;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradZnsWert;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisNotFoundException;
import de.example.notes.mtbdiagnosis.service.FhirXmlExport;
import de.example.notes.mtbdiagnosis.service.MtbDiagnosisService;
import de.example.notes.mtbdiagnosis.service.MtbFhirExportService;
import de.example.notes.mtbdiagnosis.service.PatientService;
import de.example.notes.mtbdiagnosis.service.SearchService;
import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.Patient;
import dev.pcvolkmer.mv64e.model.TumorStaging;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;

@WebMvcTest({ MtbDiagnosisController.class, HomeController.class, EpisodeController.class, NgsBerichtController.class, PatientController.class,
		SearchController.class })
@Import(MtbDiagnosisFormValidator.class)
class MtbDiagnosisControllerTest {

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

	/** Form parameters of a complete, valid submission. */
	static MultiValueMap<String, String> validParams() {
		MultiValueMap<String, String> p = new LinkedMultiValueMap<>();
		// MTB-126: a diagnosis is created within a Molekulares Tumorboard (episode); its patient comes from there.
		p.add("episodePk", "1");
		p.add("diagnosis.patient.type", "Patient");
		p.add("diagnosis.recordedOn", "2026-03-01");
		p.add("diagnosis.code.code", "C34.1");
		p.add("diagnosis.code.system", TestData.ICD10_SYSTEM);
		p.add("diagnosis.code.display", " ");
		p.add("diagnosis.topography.code", "C34.1");
		p.add("diagnosis.type.history[0].value.code", "main");
		p.add("diagnosis.type.history[0].date", "2026-03-01");
		p.add("diagnosis.grading.history[0].date", "2026-03-02");
		p.add("diagnosis.grading.history[0].codes[0].code", "G3");
		p.add("diagnosis.staging.history[0].date", "2026-03-03");
		p.add("diagnosis.staging.history[0].method.code", "clinical");
		p.add("diagnosis.staging.history[0].tnmClassification.tumor.code", "T2");
		p.add("diagnosis.staging.history[0].tnmClassification.nodes.code", "N1");
		p.add("diagnosis.staging.history[0].tnmClassification.metastasis.code", "M0");
		p.add("diagnosis.germlineCodes[0].code", "Z80.1");
		p.add("diagnosis.histology[0].id", "H-1");
		p.add("diagnosis.guidelineTreatmentStatus.code", "non-exhausted");
		p.add("diagnosis.notes[0]", "A note");
		p.add("diagnosis.notes[1]", "  ");
		return p;
	}

	static MockHttpServletRequestBuilder postForm(String url, MultiValueMap<String, String> params) {
		return post(url).params(params);
	}

	private MtbDiagnosis createdDiagnosis() {
		ArgumentCaptor<MtbDiagnosis> captor = ArgumentCaptor.forClass(MtbDiagnosis.class);
		verify(service).create(any(Patient.class), captor.capture(), any(), any(), any());
		return captor.getValue();
	}

	private Patient createdPatient() {
		ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
		verify(service).create(captor.capture(), any(MtbDiagnosis.class), any(), any(), any());
		return captor.getValue();
	}

	/** Like the real service: a stored patient, or one with only the ID. */
	@BeforeEach
	void patientLookup() {
		when(service.getPatient(any())).thenAnswer(call -> new Patient().id(call.getArgument(0)));
		when(service.getTumorausbreitung(any())).thenAnswer(call -> new MiiDiagnoseTumorausbreitung());
		when(service.getWhoGradZns(any())).thenAnswer(call -> new MiiWhoGradTumorZns());
		// MTB-125: only stored patients can be picked; every posted ID is stored unless a test says otherwise.
		// MTB-126: every episode belongs to patient P-1 unless a test says otherwise.
		when(episodes.get(any())).thenAnswer(call -> new EpisodeForm("P-1", null));
	}

	@Test
	void rootRedirectsToThePatientList() throws Exception {
		mvc.perform(get("/")).andExpect(status().isFound()).andExpect(redirectedUrl("/patients"));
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
		mvc.perform(get("/mtb-diagnoses/new").param("episode", "1"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(model().attribute("form", org.hamcrest.Matchers.instanceOf(PatientDiagnosisForm.class)))
			.andExpect(content().string(containsString("name=\"diagnosis.type.history[0].value.code\"")))
			.andExpect(content().string(containsString("<option value=\"main\">")))
			// MTB-106: the diagnosis ID is generated, not entered
			.andExpect(content().string(containsString("generated when saved")))
			.andExpect(content().string(not(containsString("name=\"diagnosis.id\""))))
			// MTB-106: no display or system inputs; the defined systems are shown read-only
			.andExpect(content().string(not(containsString("<label>Display"))))
			.andExpect(content().string(not(containsString("<label>System"))))
			.andExpect(content().string(containsString(
					"<input type=\"hidden\" id=\"diagnosis.code.system\" name=\"diagnosis.code.system\" value=\"" + TestData.ICD10_SYSTEM + "\">")))
			.andExpect(content().string(containsString("Recommended system: <span>ICD-10-GM (" + TestData.ICD10_SYSTEM + ")</span>")))
			.andExpect(content().string(containsString("Recommended system: <span>ICD-O-3-T (" + TestData.ICDO3_SYSTEM + ")</span>")));
	}

	@Test
	void createWithValidDataSavesMv64eDtoAndRedirects() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(42L);

		mvc.perform(postForm("/mtb-diagnoses", validParams()))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses/42"));

		MtbDiagnosis saved = createdDiagnosis();
		assertThat(saved.getCode().getSystem()).isEqualTo(TestData.ICD10_SYSTEM);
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
		params.remove("diagnosis.staging.history[0].tnmClassification.tumor.code");
		params.remove("diagnosis.staging.history[0].tnmClassification.nodes.code");
		params.remove("diagnosis.staging.history[0].tnmClassification.metastasis.code");
		params.add("diagnosis.staging.history[0].tnmClassification.tumor.system", "UICC");
		params.set("diagnosis.guidelineTreatmentStatus.code", "");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isFound());

		MtbDiagnosis saved = createdDiagnosis();
		assertThat(saved.getStaging().getHistory().get(0).getTnmClassification()).isNull();
		assertThat(saved.getGuidelineTreatmentStatus()).isNull();
	}

	@Test
	void submittedDiagnosisIdIsIgnored() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("diagnosis.id", "CHOSEN-BY-CLIENT");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isFound());

		assertThat(createdDiagnosis().getId()).isNull();
	}

	@Test
	void nothingIsRequiredInTheForm() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(5L);
		MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
		params.add("episodePk", "1");
		params.add("diagnosis.patient.type", "Patient");
		params.add("diagnosis.code.system", TestData.ICD10_SYSTEM);
		params.add("diagnosis.topography.system", TestData.ICDO3_SYSTEM);
		params.add("diagnosis.recordedOn", "");
		params.add("diagnosis.type.history[0].value.code", "");
		params.add("diagnosis.type.history[0].date", "");
		params.add("diagnosis.grading.history[0].codes[0].code", "");
		params.add("diagnosis.staging.history[0].method.code", "");
		params.add("diagnosis.staging.history[0].tnmClassification.tumor.system", "UICC");
		params.add("diagnosis.germlineCodes[0].code", "");
		params.add("diagnosis.histology[0].id", "");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses/5"));

		assertThat(createdPatient().getId()).isEqualTo("P-1");
		assertThat(createdPatient().getGender()).as("empty patient parts are null").isNull();
		assertThat(createdPatient().getHealthInsurance()).isNull();
		MtbDiagnosis saved = createdDiagnosis();
		assertThat(saved.getRecordedOn()).isNull();
		assertThat(saved.getCode()).as("a prefilled system alone is no value").isNull();
		assertThat(saved.getTopography()).isNull();
		assertThat(saved.getType().getHistory()).as("rows without values are dropped").isEmpty();
		assertThat(saved.getGrading().getHistory()).isEmpty();
		assertThat(saved.getStaging().getHistory()).isEmpty();
		assertThat(saved.getGermlineCodes()).isEmpty();
		assertThat(saved.getHistology()).isEmpty();
	}

	/** MTB-126: a diagnosis can only be created from within a Molekulares Tumorboard. */
	@Test
	void diagnosisWithoutMolekularesTumorboardIsRejected() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.remove("episodePk");
		params.add("patient.id", "P-1");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isBadRequest());
		mvc.perform(get("/mtb-diagnoses/new")).andExpect(status().isBadRequest());
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	@Test
	void rowsWithSomeValuesMissingAreSaved() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(1L);
		MultiValueMap<String, String> params = validParams();
		params.remove("diagnosis.type.history[0].value.code");
		params.remove("diagnosis.grading.history[0].date");
		params.remove("diagnosis.staging.history[0].method.code");
		params.remove("diagnosis.staging.history[0].tnmClassification.nodes.code");
		params.remove("diagnosis.staging.history[0].tnmClassification.metastasis.code");
		params.add("diagnosis.staging.history[0].tnmClassification.nodes.system", "UICC");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isFound());

		MtbDiagnosis saved = createdDiagnosis();
		assertThat(saved.getType().getHistory()).singleElement().satisfies(t -> {
			assertThat(t.getValue()).isNull();
			assertThat(t.getDate()).isEqualTo(TestData.date(2026, 3, 1));
		});
		assertThat(saved.getGrading().getHistory().get(0).getDate()).isNull();
		assertThat(saved.getStaging().getHistory().get(0).getMethod()).isNull();
		assertThat(saved.getStaging().getHistory().get(0).getTnmClassification().getTumor().getCode()).isEqualTo("T2");
		assertThat(saved.getStaging().getHistory().get(0).getTnmClassification().getNodes()).isNull();
	}

	@Test
	void tooLongValueReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.set("diagnosis.code.display", "x".repeat(256));
		params.set("diagnosis.notes[0]", "x".repeat(4001));

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("form", "diagnosis.code.display", "diagnosis.notes[0]"));
	}

	@Test
	void unknownCodeReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.set("diagnosis.type.history[0].value.code", "MAIN");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrorCode("form", "diagnosis.type.history[0].value.code", "typeMismatch"));
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	@Test
	void futureRecordedOnReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.set("diagnosis.recordedOn", LocalDate.now().plusDays(1).toString());

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("form", "diagnosis.recordedOn"));
	}

	@Test
	void germlineCodesBindAsSetInRowOrder() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(1L);
		MultiValueMap<String, String> params = validParams();
		params.add("diagnosis.germlineCodes[2].code", "Z80.3");
		params.add("diagnosis.germlineCodes[1].code", "Z80.0");
		params.add("diagnosis.germlineCodes[1].system", TestData.ICD10_SYSTEM);
		params.add("diagnosis.germlineCodes[3].code", "Z80.3");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isFound());

		MtbDiagnosis saved = createdDiagnosis();
		assertThat(saved.getGermlineCodes()).extracting(Coding::getCode).containsExactly("Z80.1", "Z80.0", "Z80.3");
		assertThat(saved.getGermlineCodes()).extracting(Coding::getSystem)
			.containsExactly(null, TestData.ICD10_SYSTEM, null);
	}

	@Test
	void germlineCodeTooLongReturns400WithRowPath() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("diagnosis.germlineCodes[1].code", "x".repeat(256));

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("form", "diagnosis.germlineCodes[1].code"));
	}

	@Test
	void germlineRowIndexTooLargeReturns400() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("diagnosis.germlineCodes[100000].code", "X");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isBadRequest());
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	@Test
	void germlineRowActions() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("diagnosis.germlineCodes[1].code", "Z80.0");
		params.add("action", "remove-germline:0");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(model().attribute("form", hasProperty("diagnosis", hasProperty("germlineCodes", hasSize(1)))))
			.andExpect(content().string(containsString("value=\"Z80.0\"")))
			.andExpect(content().string(not(containsString("value=\"Z80.1\""))));

		params.set("action", "add-germline");
		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(model().attribute("form", hasProperty("diagnosis", hasProperty("germlineCodes", hasSize(3)))))
			.andExpect(content().string(containsString("name=\"diagnosis.germlineCodes[2].code\"")));
	}

	@Test
	void addRowActionReRendersFormWithoutSaving() throws Exception {
		MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
		params.add("episodePk", "1");
		params.add("action", "add-grading");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(model().hasNoErrors())
			.andExpect(content().string(containsString("name=\"diagnosis.grading.history[0].codes[0].code\"")));
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	@Test
	void addStagingRowHasTnmInputsWithSystem() throws Exception {
		MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
		params.add("episodePk", "1");
		params.add("action", "add-staging");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"diagnosis.staging.history[0].tnmClassification.tumor.code\"")))
			.andExpect(content().string(containsString("name=\"diagnosis.staging.history[0].method.code\"")))
			.andExpect(content().string(containsString("Recommended system: <span>UICC TNM (UICC)</span>")));
	}

	@Test
	void nestedRemoveActionRemovesRow() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("diagnosis.grading.history[0].codes[1].code", "G2");
		params.add("action", "remove-grading-code:0:0");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(model().attribute("form", hasProperty("diagnosis", hasProperty("grading", hasProperty("history", hasSize(1))))))
			.andExpect(content().string(containsString("name=\"diagnosis.grading.history[0].codes[0].code\" value=\"G2\"")))
			.andExpect(content().string(not(containsString("codes[1].code"))));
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
	void showAndEditRenderDiagnosisWithMissingValues() throws Exception {
		MtbDiagnosis sparse = TestData.fullDiagnosis("D-5");
		sparse.setRecordedOn(null);
		sparse.setCode(null);
		sparse.setTopography(null);
		sparse.getType().getHistory().get(0).setValue(null);
		sparse.getType().getHistory().get(0).setDate(null);
		sparse.getGrading().getHistory().get(0).setDate(null);
		TumorStaging staging = sparse.getStaging().getHistory().get(0);
		staging.setDate(null);
		staging.setMethod(null);
		staging.getTnmClassification().setNodes(null);
		staging.getTnmClassification().setMetastasis(null);
		when(service.get(5L)).thenReturn(sparse);

		mvc.perform(get("/mtb-diagnoses/5"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("method not specified")))
			.andExpect(content().string(containsString("N –")));
		mvc.perform(get("/mtb-diagnoses/5/edit")).andExpect(status().isOk());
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
			.andExpect(content().string(containsString("<output>D-3</output>")))
			.andExpect(content().string(not(containsString("name=\"diagnosis.id\""))))
			// stored display values are kept in hidden inputs
			.andExpect(content().string(containsString("name=\"diagnosis.code.display\" value=\"Bronchialkarzinom Oberlappen\"")))
			.andExpect(content().string(containsString("value=\"2026-03-01\"")))
			.andExpect(content().string(containsString("<option value=\"exhausted\" selected=\"selected\">")))
			.andExpect(content().string(containsString("<option value=\"pathologic\" selected=\"selected\">")));
	}

	@Test
	void updateWithValidDataRedirects() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		mvc.perform(postForm("/mtb-diagnoses/3", validParams()))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses/3"));
		verify(service).update(eq(3L), any(Patient.class), any(MtbDiagnosis.class), any(), any());
	}

	@Test
	void updateWithInvalidDataReturns400() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		MultiValueMap<String, String> params = validParams();
		params.set("diagnosis.recordedOn", LocalDate.now().plusDays(1).toString());

		mvc.perform(postForm("/mtb-diagnoses/3", params))
			.andExpect(status().isBadRequest())
			.andExpect(model().attributeHasFieldErrors("form", "diagnosis.recordedOn"))
			.andExpect(content().string(containsString("<output>D-3</output>")));
		verify(service, never()).update(any(), any(), any(), any(), any());
	}

	@Test
	void updateOfUnknownDiagnosisReturns404() throws Exception {
		when(service.get(99L)).thenThrow(new MtbDiagnosisNotFoundException(99L));

		mvc.perform(postForm("/mtb-diagnoses/99", validParams())).andExpect(status().isNotFound());
		verify(service, never()).update(any(), any(), any(), any(), any());
	}

	@Test
	void deleteRedirectsToOverview() throws Exception {
		mvc.perform(post("/mtb-diagnoses/3/delete"))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses"));
		verify(service).delete(3L);
	}

	/** MTB-126: after deleting, back to the diagnosis' Molekulares Tumorboard. */
	@Test
	void deleteRedirectsToTheMolekularesTumorboard() throws Exception {
		when(episodes.navigationForDiagnosis(3L)).thenReturn(new EpisodeNavigation(5L, "P-1", null, List.of(), Map.of()));

		mvc.perform(post("/mtb-diagnoses/3/delete")).andExpect(redirectedUrl("/episodes/5"));
		verify(service).delete(3L);
	}

	/** MTB-126: the top banner has no Diagnoses link; Molekulare Tumorboards instead of Episodes. */
	@Test
	void bannerHasNoDiagnosesLink() throws Exception {
		String html = mvc.perform(get("/patients")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();
		String banner = html.substring(html.indexOf("<nav>"), html.indexOf("</nav>"));

		assertThat(banner).doesNotContain("href=\"/mtb-diagnoses\"", "Diagnoses", "Episodes")
			.contains("href=\"/episodes\">Molekulare Tumorboards</a>", "href=\"/patients\">Patients</a>");
	}

	// --- MTB-108: patient inputs, patient on top, section navigation -------------------------------

	static void addPatientParams(MultiValueMap<String, String> p) {
		p.add("patient.gender.code", "female");
		p.add("patient.birthDate", "1960-05-17");
		p.add("patient.vitalStatus.code", "deceased");
		p.add("patient.dateOfDeath", "2026-02-01");
		p.add("patient.age.value", "60");
		p.add("patient.age.unit", "Years");
		p.add("patient.healthInsurance.type.code", "GKV");
		p.add("patient.healthInsurance.reference.id", "101575519");
		p.add("patient.address.municipalityCode", "13003000");
		p.add("patient.managingSite.code", "UKR");
	}

	@Test
	void newFormHasNoPatientInput() throws Exception {
		String html = mvc.perform(get("/mtb-diagnoses/new").param("episode", "1"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();

		assertThat(html).as("MTB-126: no patient input").doesNotContain("name=\"patient.id\"");
		for (String name : List.of("patient.gender.code", "patient.birthDate", "patient.vitalStatus.code",
				"patient.dateOfDeath", "patient.age.value", "patient.age.unit", "patient.healthInsurance.type.code",
				"patient.healthInsurance.reference.id", "patient.address.municipalityCode",
				"patient.managingSite.code")) {
			assertThat(html).as("MTB-124: in the patient form now: " + name).doesNotContain("name=\"" + name + "\"");
		}
		assertThat(html).as("MTB-126: no patient section").doesNotContain("id=\"patient\"");
		assertThat(html).as("the diagnosis' patient ID is no input of its own")
			.doesNotContain("name=\"diagnosis.patient.id\"");
	}

	@Test
	void navigationLinksPointToSectionsOfTheSamePage() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		for (String url : List.of("/mtb-diagnoses/new?episode=1", "/mtb-diagnoses/3/edit")) {
			String html = mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
			String nav = html.substring(html.indexOf("<nav class=\"toc tree\""), html.indexOf("</nav>", html.indexOf("<nav class=\"toc tree\"")));
			Matcher links = Pattern.compile("href=\"#([a-z-]+)\"").matcher(nav);
			List<String> targets = new ArrayList<>();
			while (links.find()) {
				targets.add(links.group(1));
			}
			assertThat(targets).as(url).contains("diagnosis", "grading", "staging", "notes")
				.doesNotContain("patient");
			targets.forEach(t -> assertThat(html).as(url + " #" + t).contains("id=\"" + t + "\""));
			int previous = -1;
			for (String t : targets) {
				int at = html.indexOf("id=\"" + t + "\"");
				assertThat(at).as(url + ": links in page order, #" + t).isGreaterThan(previous);
				previous = at;
			}
		}
	}

	@Test
	void createKeepsTheStoredPatientDataAndIgnoresPostedPatientFields() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(8L);
		Patient stored = TestData.fullPatient("P-1").gender(new dev.pcvolkmer.mv64e.model.GenderCoding()
			.code(dev.pcvolkmer.mv64e.model.GenderCoding.CodeEnum.MALE));
		when(service.getPatient("P-1")).thenReturn(stored);
		MultiValueMap<String, String> params = validParams();
		addPatientParams(params);
		params.set("patient.birthDate", LocalDate.now().plusDays(1).toString());
		params.set("patient.age.value", "sixty");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isFound());

		Patient patient = createdPatient();
		assertThat(patient).as("the stored patient, unchanged").isSameAs(stored);
		assertThat(patient.getGender().getCode()).isEqualTo(dev.pcvolkmer.mv64e.model.GenderCoding.CodeEnum.MALE);
	}

	/** MTB-126: a posted patient ID is ignored; the patient is that of the Molekulares Tumorboard. */
	@Test
	void postedPatientIdIsIgnored() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(8L);
		when(episodes.get(4L)).thenReturn(new EpisodeForm("P-4", null));
		when(service.getPatient("P-4")).thenReturn(new Patient().id("P-4"));
		MultiValueMap<String, String> params = validParams();
		params.set("episodePk", "4");
		params.add("patient.id", "P-OTHER");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isFound());

		assertThat(createdPatient().getId()).isEqualTo("P-4");
		verify(service).create(any(), any(), any(), any(), eq(4L));
	}

	/** MTB-126: the diagnosis form has no patient field; it names the patient of its Molekulares Tumorboard. */
	@Test
	void diagnosisFormHasNoPatientField() throws Exception {
		EpisodeNavigation navigation = new EpisodeNavigation(1L, "P-1", null, List.of(), Map.of());
		when(episodes.navigation(1L)).thenReturn(navigation);
		when(episodes.patientNavigation("P-1")).thenReturn(new PatientNavigation(9L, "P-1", List.of(navigation)));

		mvc.perform(get("/mtb-diagnoses/new").param("episode", "1"))
			.andExpect(status().isOk())
			.andExpect(content().string(not(containsString("name=\"patient.id\""))))
			.andExpect(content().string(not(containsString("id=\"patient\""))))
			.andExpect(content().string(not(containsString("href=\"#patient\""))))
			.andExpect(content().string(containsString("href=\"/patients/9\"><code>P-1</code></a>")))
			.andExpect(content().string(containsString("(from the Molekulares Tumorboard)")));
	}

	@Test
	void editFormAndDetailShowOnlyThePatientIdWithLinksToThePatient() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		when(service.getPatient("P-1")).thenReturn(TestData.fullPatient("P-1"));
		EpisodeNavigation navigation = new EpisodeNavigation(5L, "P-1", null,
				List.of(new EpisodeNavigation.DiagnosisLink(3L, "C34.1")), Map.of());
		when(episodes.navigationForDiagnosis(3L)).thenReturn(navigation);
		when(episodes.patientNavigation("P-1")).thenReturn(new PatientNavigation(9L, "P-1", List.of(navigation)));

		mvc.perform(get("/mtb-diagnoses/3/edit"))
			.andExpect(status().isOk())
			.andExpect(content().string(not(containsString("name=\"patient.id\""))))
			.andExpect(content().string(containsString("href=\"/patients/9\"><code>P-1</code></a>")))
			.andExpect(content().string(not(containsString("name=\"patient.birthDate\""))));

		mvc.perform(get("/mtb-diagnoses/3"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"/patients/9\"><code>P-1</code></a>")))
			.andExpect(content().string(not(containsString("17.05.1960"))));
	}

	@Test
	void updateKeepsTheDiagnosisPatient() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		Patient stored = TestData.fullPatient("P-1");
		when(service.getPatient("P-1")).thenReturn(stored);
		MultiValueMap<String, String> params = validParams();
		params.set("patient.id", "P-NEW");
		addPatientParams(params);
		params.set("patient.id", "P-NEW");

		mvc.perform(postForm("/mtb-diagnoses/3", params)).andExpect(status().isFound());

		ArgumentCaptor<Patient> patient = ArgumentCaptor.forClass(Patient.class);
		verify(service).update(eq(3L), patient.capture(), any(MtbDiagnosis.class), any(), any());
		assertThat(patient.getValue()).isSameAs(stored);
	}

	// --- MTB-109: FHIR XML export --------------------------------------------------------------------

	@Test
	void detailPageOffersFhirExport() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));

		mvc.perform(get("/mtb-diagnoses/3"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"/mtb-diagnoses/3/fhir.xml\"")));
	}

	@Tag("fhir")
	@Test
	void fhirExportDownloadsXmlFile() throws Exception {
		byte[] xml = "<Bundle xmlns=\"http://hl7.org/fhir\"/>".getBytes(StandardCharsets.UTF_8);
		when(fhirExport.exportXml(3L)).thenReturn(new FhirXmlExport("MTB-diagnosis-D-3.xml", xml));

		mvc.perform(get("/mtb-diagnoses/3/fhir.xml"))
			.andExpect(status().isOk())
			.andExpect(header().string("Content-Type", "application/fhir+xml;charset=UTF-8"))
			.andExpect(header().string("Content-Disposition", "attachment; filename=\"MTB-diagnosis-D-3.xml\""))
			.andExpect(content().bytes(xml));
	}

	@Tag("fhir")
	@Test
	void fhirExportOfUnknownDiagnosisReturns404() throws Exception {
		when(fhirExport.exportXml(99L)).thenThrow(new MtbDiagnosisNotFoundException(99L));

		mvc.perform(get("/mtb-diagnoses/99/fhir.xml")).andExpect(status().isNotFound());
	}

	// --- MTB-119: validation with the MII FHIR validator ----------------------------------------------

	@Test
	void detailPageOffersFhirValidation() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));

		mvc.perform(get("/mtb-diagnoses/3"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"/mtb-diagnoses/3/validation\"")))
			.andExpect(content().string(containsString("Validate FHIR (MII)")));
	}

	@Tag("fhir")
	@Test
	void validationPageListsTheValidatorIssues() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		when(fhirValidation.validate(3L)).thenReturn(new FhirValidationResult("http://localhost:8083/validateResource", null,
				List.of(new FhirValidationIssue("error", "Bundle.entry[1].resource.code", "Code not in value set"),
						new FhirValidationIssue("warning", "Bundle.entry[0]", "dom-6"))));

		mvc.perform(get("/mtb-diagnoses/3/validation"))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/validation"))
			.andExpect(content().string(containsString("Not valid.")))
			.andExpect(content().string(containsString("1 error(s), 1 warning(s), 0 information")))
			.andExpect(content().string(containsString("Bundle.entry[1].resource.code")))
			.andExpect(content().string(containsString("Code not in value set")))
			.andExpect(content().string(containsString("http://localhost:8083/validateResource")))
			.andExpect(content().string(containsString("href=\"/mtb-diagnoses/3\"")));
	}

	@Tag("fhir")
	@Test
	void validationWithoutErrorsSaysValid() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		when(fhirValidation.validate(3L))
			.thenReturn(new FhirValidationResult("http://v/validateResource", null, List.of()));

		mvc.perform(get("/mtb-diagnoses/3/validation"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Valid: no errors.")))
			.andExpect(content().string(containsString("The validator reported no issues.")));
	}

	@Tag("fhir")
	@Test
	void validatorNotReachableAnswers502WithExplanation() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		when(fhirValidation.validate(3L)).thenReturn(FhirValidationResult.unavailable("http://v/validateResource",
				"The FHIR validator is not reachable at http://v/validateResource. Is it running?"));

		mvc.perform(get("/mtb-diagnoses/3/validation"))
			.andExpect(status().isBadGateway())
			.andExpect(content().string(containsString("The FHIR validator is not reachable")));
	}

	@Tag("fhir")
	@Test
	void validationOfUnknownDiagnosisReturns404() throws Exception {
		when(service.get(99L)).thenThrow(new MtbDiagnosisNotFoundException(99L));

		mvc.perform(get("/mtb-diagnoses/99/validation")).andExpect(status().isNotFound());
		verifyNoInteractions(fhirValidation);
	}

	@Test
	void formOffersBothTumorausbreitungen() throws Exception {
		mvc.perform(get("/mtb-diagnoses/new").param("episode", "1"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"#tumorausbreitung\"")))
			.andExpect(content().string(containsString("Tumorausbreitung Erstdiagnose")))
			.andExpect(content().string(containsString("Tumorausbreitung MTB")))
			.andExpect(content().string(containsString("name=\"tumorausbreitung.erstdiagnose.datum\"")))
			.andExpect(content().string(containsString("name=\"tumorausbreitung.molekularesTumorboard.wert\"")))
			.andExpect(content().string(containsString("<option value=\"128462008\">128462008 – Metastases</option>")));
	}

	@Test
	void createPassesTumorausbreitungToService() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(9L);
		MultiValueMap<String, String> params = validParams();
		params.add("tumorausbreitung.erstdiagnose.datum", "2025-11-03");
		params.add("tumorausbreitung.erstdiagnose.wert", "255127006");
		params.add("tumorausbreitung.molekularesTumorboard.datum", "");
		params.add("tumorausbreitung.molekularesTumorboard.wert", "");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(redirectedUrl("/mtb-diagnoses/9"));

		ArgumentCaptor<MiiDiagnoseTumorausbreitung> captor = ArgumentCaptor.forClass(MiiDiagnoseTumorausbreitung.class);
		verify(service).create(any(), any(), captor.capture(), any(), any());
		MiiTumorausbreitung ed = captor.getValue().getErstdiagnose();
		assertThat(ed.getZeitpunkt()).isEqualTo(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE);
		assertThat(ed.getDatum()).isEqualTo(java.time.LocalDate.of(2025, 11, 3));
		assertThat(ed.getWert()).isEqualTo("255127006");
		assertThat(ed.getWertAusValueSet()).isEqualTo(MiiTumorausbreitungWert.LOCAL_TUMOR_SPREAD);
		assertThat(captor.getValue().getMolekularesTumorboard().isEmpty()).isTrue();
	}

	@Test
	void tumorausbreitungWithValueButNoDateIsRejected() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("tumorausbreitung.molekularesTumorboard.wert", "128462008");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Enter both date and Tumorausbreitung, or neither")));
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	@Test
	void tumorausbreitungInTheFutureIsRejected() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("tumorausbreitung.erstdiagnose.datum", java.time.LocalDate.now().plusDays(2).toString());
		params.add("tumorausbreitung.erstdiagnose.wert", "261665006");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("Date must not be in the future")));
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	@Test
	void detailAndEditShowStoredTumorausbreitung() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		when(service.getTumorausbreitung(3L)).thenAnswer(call -> new MiiDiagnoseTumorausbreitung(
				new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, java.time.LocalDate.of(2025, 1, 2),
						MiiTumorausbreitungWert.NO_EVIDENCE_OF_TUMOR),
				new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD)));

		mvc.perform(get("/mtb-diagnoses/3"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("No evidence of tumor (SNOMED 58899004) · 02.01.2025")))
			.andExpect(content().string(containsString("Tumorausbreitung MTB")));
		mvc.perform(get("/mtb-diagnoses/3/edit"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("value=\"2025-01-02\"")))
			.andExpect(content().string(containsString("name=\"tumorausbreitung.erstdiagnose.wert\" value=\"58899004\"")));
	}

	@Test
	void formOffersWhoGradZns() throws Exception {
		mvc.perform(get("/mtb-diagnoses/new").param("episode", "1"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("href=\"#who-grad-zns\"")))
			.andExpect(content().string(containsString("name=\"whoGradZns.grad\"")))
			.andExpect(content().string(containsString("<option value=\"396925001\">396925001 – WHO grade IV</option>")));
	}

	@Test
	void createPassesWhoGradZnsToService() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(9L);
		MultiValueMap<String, String> params = validParams();
		params.add("whoGradZns.grad", "396924002");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(redirectedUrl("/mtb-diagnoses/9"));

		ArgumentCaptor<MiiWhoGradTumorZns> captor = ArgumentCaptor.forClass(MiiWhoGradTumorZns.class);
		verify(service).create(any(), any(), any(), captor.capture(), any());
		assertThat(captor.getValue().getGrad()).isEqualTo("396924002");
	}

	@Test
	void whoGradZnsOutsideTheValueSetIsAcceptedAsEntered() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(9L);
		MultiValueMap<String, String> params = validParams();
		params.add("whoGradZns.grad", "  WHO grade 2-3 ");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(redirectedUrl("/mtb-diagnoses/9"));

		ArgumentCaptor<MiiWhoGradTumorZns> captor = ArgumentCaptor.forClass(MiiWhoGradTumorZns.class);
		verify(service).create(any(), any(), any(), captor.capture(), any());
		assertThat(captor.getValue().getGrad()).isEqualTo("WHO grade 2-3");
		assertThat(captor.getValue().getGradAusValueSet()).isNull();
	}

	@Test
	void tooLongWhoGradZnsIsRejected() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("whoGradZns.grad", "x".repeat(101));

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(content().string(containsString("At most 100 characters")));
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	@Test
	void detailAndEditShowStoredWhoGradZns() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		when(service.getWhoGradZns(3L)).thenAnswer(call -> new MiiWhoGradTumorZns(MiiWhoGradZnsWert.GRADE_II));

		mvc.perform(get("/mtb-diagnoses/3"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("WHO grade II (SNOMED 396923008)")));
		mvc.perform(get("/mtb-diagnoses/3/edit"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"whoGradZns.grad\" value=\"396923008\"")));
	}

	@Test
	void codingFieldsOfferValueSetPickersAndSuggestions() throws Exception {
		MultiValueMap<String, String> params = validParams();
		mvc.perform(postForm("/mtb-diagnoses", params).param("action", "add-grading-code:0"))
			.andExpect(status().isOk())
			// one datalist per value set, for the browser's suggestions
			.andExpect(content().string(containsString("<datalist id=\"vs-tnm-t\">")))
			.andExpect(content().string(containsString("<datalist id=\"vs-grading\">")))
			.andExpect(content().string(containsString("<datalist id=\"vs-who-grad-zns\">")))
			// TNM and grading code fields are free text bound to their lists, with a picker next to them
			.andExpect(content().string(containsString("list=\"vs-tnm-n\" autocomplete=\"off\" id=\"diagnosis.staging.history0.tnmClassification.nodes.code\"")))
			.andExpect(content().string(containsString("list=\"vs-grading\" autocomplete=\"off\" id=\"diagnosis.grading.history0.codes0.code\"")))
			.andExpect(content().string(containsString("class=\"value-picker\" aria-label=\"Pick a suggested value\" data-value-set=\"tnm-m\"")))
			.andExpect(content().string(containsString("<option value=\"1\">1 – gut differenziert</option>")))
			.andExpect(content().string(matchesPattern("(?s).*/js/value-picker-[0-9a-f]{32}\\.js.*")));
	}

	@Test
	void everyPickerListsAllSuggestionsOfItsValueSet() throws Exception {
		String html = mvc.perform(postForm("/mtb-diagnoses", validParams()).param("action", "add-grading-code:0"))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

		Matcher picker = Pattern.compile("<select class=\"value-picker\"[^>]*data-value-set=\"([^\"]+)\">(.*?)</select>",
				Pattern.DOTALL).matcher(html);
		List<String> seen = new ArrayList<>();
		while (picker.find()) {
			String valueSet = picker.group(1);
			String options = picker.group(2);
			seen.add(valueSet);
			for (ValueSuggestions.Suggestion s : ValueSuggestions.ALL.get(valueSet)) {
				assertThat(options).as("picker %s", valueSet).contains("<option value=\"" + s.value() + "\"");
			}
		}
		assertThat(seen).contains("tnm-t", "tnm-n", "tnm-m", "grading", "tumorausbreitung", "who-grad-zns");
	}

	@Test
	void codeFieldsWithoutValueSetHaveNoPicker() throws Exception {
		String html = mvc.perform(get("/mtb-diagnoses/new").param("episode", "1")).andReturn().getResponse().getContentAsString();

		assertThat(html).contains("name=\"diagnosis.code.code\" value=\"\">")
			.doesNotContain("data-value-set=\"null\"");
	}

	@Test
	void tnmCodeOutsideTheSuggestionsIsAccepted() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(4L);
		MultiValueMap<String, String> params = validParams();
		params.set("diagnosis.staging.history[0].tnmClassification.tumor.code", "T2(m)");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(redirectedUrl("/mtb-diagnoses/4"));

		assertThat(createdDiagnosis().getStaging().getHistory().get(0).getTnmClassification().getTumor().getCode())
			.isEqualTo("T2(m)");
	}

	// MTB-114: a save button per form section; it saves and stays in the edit form at that section.

	@Test
	void everyFormSectionHasItsOwnSaveButton() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		for (String url : List.of("/mtb-diagnoses/new?episode=1", "/mtb-diagnoses/3/edit")) {
			String html = mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
			Matcher sections = Pattern.compile("<section class=\"card\" id=\"([a-z-]+)\">(.*?)</section>", Pattern.DOTALL)
				.matcher(html);
			List<String> ids = new ArrayList<>();
			while (sections.find()) {
				ids.add(sections.group(1));
				assertThat(sections.group(2)).as(url + " #" + sections.group(1))
					.contains("name=\"action\" value=\"save:" + sections.group(1) + "\"");
			}
			assertThat(ids).as(url).containsExactlyElementsOf(FormSections.IDS);
			assertThat(html).as(url).containsPattern("/js/scroll-position-[0-9a-f]{32}\\.js");
		}
	}

	@Test
	void sectionSaveOfNewDiagnosisStaysInEditFormAtThatSection() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(42L);
		MultiValueMap<String, String> params = validParams();
		params.add("action", "save:grading");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses/42/edit#grading"))
			.andExpect(flash().attribute("savedSection", "grading"));
		assertThat(createdDiagnosis().getGrading().getHistory().get(0).getCodes().get(0).getCode()).isEqualTo("G3");
	}

	@Test
	void sectionSaveOfStoredDiagnosisStaysInEditFormAtThatSection() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		MultiValueMap<String, String> params = validParams();
		params.add("action", "save:staging");

		mvc.perform(postForm("/mtb-diagnoses/3", params))
			.andExpect(status().isFound())
			.andExpect(redirectedUrl("/mtb-diagnoses/3/edit#staging"))
			.andExpect(flash().attribute("savedSection", "staging"))
			.andExpect(flash().attribute("message", "Diagnosis updated."));
		verify(service).update(eq(3L), any(Patient.class), any(MtbDiagnosis.class), any(), any());
	}

	@Test
	void editFormShowsSavedNextToTheSectionThatWasSaved() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));

		String html = mvc.perform(get("/mtb-diagnoses/3/edit").flashAttr("savedSection", "staging"))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();

		String staging = html.substring(html.indexOf("id=\"staging\""), html.indexOf("</section>", html.indexOf("id=\"staging\"")));
		assertThat(staging).contains("<span class=\"saved\" role=\"status\">Saved.</span>");
		assertThat(html.indexOf("class=\"saved\"")).isEqualTo(html.lastIndexOf("class=\"saved\""));
	}

	@Test
	void invalidSectionSaveShowsFormAgainWithoutSaving() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.set("diagnosis.recordedOn", LocalDate.now().plusDays(1).toString());
		params.add("action", "save:grading");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isBadRequest())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(model().attributeHasFieldErrors("form", "diagnosis.recordedOn"));
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	@Test
	void sectionSaveForUnknownSectionReturns400() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		for (String section : List.of("nowhere", "", "grading#x", "//evil.example")) {
			MultiValueMap<String, String> params = validParams();
			params.add("action", "save:" + section);
			mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(status().isBadRequest());
			mvc.perform(postForm("/mtb-diagnoses/3", params)).andExpect(status().isBadRequest());
		}
		verify(service, never()).create(any(), any(), any(), any(), any());
		verify(service, never()).update(any(), any(), any(), any(), any());
	}

	// MTB-115: the add buttons keep the scroll position. scroll-position.js remembers it for every button
	// whose action starts with "add-"; these tests pin that contract on the server side.

	@Test
	void everyAddButtonSubmitsAnAddAction() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		for (String url : List.of("/mtb-diagnoses/new?episode=1", "/mtb-diagnoses/3/edit")) {
			String html = mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
			Matcher buttons = Pattern.compile("<button[^>]*value=\"([^\"]*)\"[^>]*>\\+ Add[^<]*</button>").matcher(html);
			List<String> actions = new ArrayList<>();
			while (buttons.find()) {
				actions.add(buttons.group(1));
			}
			assertThat(actions).as(url).contains("add-type", "add-grading", "add-staging", "add-germline",
					"add-histology", "add-note");
			assertThat(actions).as(url).allMatch(a -> a.startsWith("add-"));
		}
	}

	@Test
	void formShownAfterAddLoadsTheScrollScript() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("action", "add-staging");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(content().string(matchesPattern("(?s).*/js/scroll-position-[0-9a-f]{32}\\.js.*")))
			.andExpect(content().string(containsString("name=\"diagnosis.staging.history[1].date\"")));
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	@Test
	void scrollScriptKeepsThePositionForAddButtons() throws Exception {
		mvc.perform(get("/js/scroll-position.js"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("var KEEP_POSITION = ['save:', 'add-', 'remove-'];")));
	}

	// MTB-117: the remove buttons keep the scroll position too (prefix "remove-" in KEEP_POSITION).

	@Test
	void everyRemoveButtonSubmitsARemoveAction() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		String html = mvc.perform(get("/mtb-diagnoses/3/edit")).andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();
		Matcher buttons = Pattern.compile("<button[^>]*class=\"link danger\"[^>]*>").matcher(html);
		List<String> actions = new ArrayList<>();
		while (buttons.find()) {
			Matcher value = Pattern.compile("value=\"([^\"]*)\"").matcher(buttons.group());
			assertThat(value.find()).as(buttons.group()).isTrue();
			actions.add(value.group(1));
		}
		assertThat(actions).isNotEmpty().allMatch(a -> a.startsWith("remove-"));
	}

	@Test
	void formShownAfterRemoveLoadsTheScrollScript() throws Exception {
		MultiValueMap<String, String> params = validParams();
		params.add("diagnosis.notes[0]", "first");
		params.add("diagnosis.notes[1]", "second");
		params.add("action", "remove-note:0");

		mvc.perform(postForm("/mtb-diagnoses", params))
			.andExpect(status().isOk())
			.andExpect(view().name("mtb-diagnoses/form"))
			.andExpect(content().string(matchesPattern("(?s).*/js/scroll-position-[0-9a-f]{32}\\.js.*")))
			.andExpect(content().string(containsString("second")))
			.andExpect(content().string(not(containsString(">first<"))));
		verify(service, never()).create(any(), any(), any(), any(), any());
	}

	// MTB-116: the restore must not show the top of the form first. The script runs in <head> without "defer",
	// hides the page until the position is restored, and switches the smooth scrolling of app.css off for it.
	// The behavior in the browser was checked with Playwright (see docs/reports/MTB-116-report.md).

	@Test
	void scrollScriptIsLoadedInHeadWithoutDefer() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		for (String url : List.of("/mtb-diagnoses/new?episode=1", "/mtb-diagnoses/3/edit")) {
			String html = mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
			String head = html.substring(0, html.indexOf("</head>"));
			Matcher script = Pattern.compile("<script[^>]*src=\"[^\"]*/js/scroll-position-[0-9a-f]{32}\\.js\"[^>]*>").matcher(head);
			assertThat(script.find()).as(url + ": scroll-position.js in <head>").isTrue();
			assertThat(script.group()).as(url).doesNotContain("defer").doesNotContain("async");
		}
	}

	@Test
	void scrollScriptRestoresBeforeShowingThePageAndWithoutAnimation() throws Exception {
		String js = mvc.perform(get("/js/scroll-position.js"))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();
		assertThat(js)
			.contains("root.style.scrollBehavior = 'auto';")
			.contains("root.style.visibility = 'hidden';")
			.contains("document.addEventListener('DOMContentLoaded', restoreAndShow);")
			.contains("setTimeout(restoreAndShow, 1000);");
	}

	/** MTB-132: plain save buttons too; the behavior was checked in a browser (docs/reports/MTB-132-report.md). */
	@Test
	void scrollScriptKeepsTheClickedSaveButtonInPlace() throws Exception {
		mvc.perform(get("/js/scroll-position.js"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("/^save(:|$)/.test(button.value)")))
			.andExpect(content().string(containsString("top: button.getBoundingClientRect().top")));
		mvc.perform(get("/css/app.css"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString(".position-kept .flash { position: fixed;")));
	}

	@Test
	void newDiagnosisForAnEpisodeTakesItsPatientAndShowsItsTree() throws Exception {
		when(episodes.get(5L)).thenReturn(new EpisodeForm("P-5", null));
		when(service.getPatient("P-5")).thenReturn(new Patient().id("P-5"));
		when(episodes.navigation(5L)).thenReturn(new EpisodeNavigation(5L, "P-5", null, List.of(), Map.of()));

		mvc.perform(get("/mtb-diagnoses/new").param("episode", "5"))
			.andExpect(status().isOk())
			.andExpect(content().string(not(containsString("name=\"patient.id\""))))
			.andExpect(content().string(containsString("name=\"episodePk\"")))
			.andExpect(content().string(containsString("href=\"/episodes/5/allgemein#vortherapie\"")))
			.andExpect(content().string(containsString("New diagnosis</summary>")));
	}

	@Test
	void createPassesTheEpisodeToTheService() throws Exception {
		when(service.create(any(), any(), any(), any(), any())).thenReturn(12L);
		MultiValueMap<String, String> params = validParams();
		params.set("episodePk", "5");

		mvc.perform(postForm("/mtb-diagnoses", params)).andExpect(redirectedUrl("/mtb-diagnoses/12"));

		verify(service).create(any(), any(), any(), any(), eq(5L));
	}

	@Test
	void editFormTreeHasTheCurrentDiagnosisWithSameAnchorsCollapsed() throws Exception {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		when(episodes.navigationForDiagnosis(3L)).thenReturn(new EpisodeNavigation(5L, "P-5", null,
				List.of(new EpisodeNavigation.DiagnosisLink(3L, "C34.1"), new EpisodeNavigation.DiagnosisLink(4L, "C78.0")),
				Map.of()));

		String html = mvc.perform(get("/mtb-diagnoses/3/edit")).andExpect(status().isOk()).andReturn().getResponse()
			.getContentAsString();

		assertThat(html).contains("href=\"/episodes/5/allgemein\"", "href=\"#grading\"",
				"href=\"/mtb-diagnoses/4/edit#grading\"", "href=\"/mtb-diagnoses/3\" class=\"current\"");
		// MTB-141: the current diagnosis is marked, but collapsed like every node when the page loads.
		int start = html.indexOf("<nav class=\"toc tree\"");
		assertThat(html.substring(start, html.indexOf("</nav>", start))).doesNotContain("<details open");
		String detail = mvc.perform(get("/mtb-diagnoses/3")).andReturn().getResponse().getContentAsString();
		assertThat(detail).as("detail page links to the form's sections").contains("href=\"/mtb-diagnoses/3/edit#grading\"")
			.doesNotContain("href=\"#grading\"");
	}

	// --- MTB-128: the diagnosis form on the Allgemein page of its Molekulares Tumorboard ----------------------

	private void stubAllgemeinOfDiagnosis3() {
		when(service.get(3L)).thenReturn(TestData.fullDiagnosis("D-3"));
		EpisodeNavigation navigation = new EpisodeNavigation(5L, "P-5", null,
				List.of(new EpisodeNavigation.DiagnosisLink(3L, "C34.1")), Map.of());
		when(episodes.navigationForDiagnosis(3L)).thenReturn(navigation);
		when(episodes.navigation(5L)).thenReturn(navigation);
	}

	@Test
	void savingOnTheAllgemeinPageReturnsThereAtTheDiagnosis() throws Exception {
		stubAllgemeinOfDiagnosis3();
		MultiValueMap<String, String> params = validParams();
		params.add("back", "allgemein");

		mvc.perform(postForm("/mtb-diagnoses/3", params))
			.andExpect(redirectedUrl("/episodes/5/allgemein#diagnosis-3-diagnosis"))
			.andExpect(flash().attribute("savedDiagnosis", 3L))
			.andExpect(flash().attribute("message", "Diagnosis updated."));
		verify(service).update(eq(3L), any(Patient.class), any(MtbDiagnosis.class), any(), any());
	}

	@Test
	void sectionSaveOnTheAllgemeinPageReturnsThereAtTheSection() throws Exception {
		stubAllgemeinOfDiagnosis3();
		MultiValueMap<String, String> params = validParams();
		params.add("back", "allgemein");
		params.add("action", "save:staging");

		mvc.perform(postForm("/mtb-diagnoses/3", params))
			.andExpect(redirectedUrl("/episodes/5/allgemein#diagnosis-3-staging"))
			.andExpect(flash().attribute("savedSection", "staging"))
			.andExpect(flash().attribute("savedDiagnosis", 3L));
	}

	@Test
	void rowActionAndErrorsOnTheAllgemeinPageStayThere() throws Exception {
		stubAllgemeinOfDiagnosis3();
		MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
		params.add("back", "allgemein");
		params.add("action", "add-grading");

		String html = mvc.perform(postForm("/mtb-diagnoses/3", params))
			.andExpect(status().isOk())
			.andExpect(view().name("episodes/allgemein"))
			.andReturn().getResponse().getContentAsString();
		assertThat(html).contains("id=\"diagnosis-3-grading\"", "name=\"diagnosis.grading.history[0].codes[0].code\"",
				"name=\"back\" value=\"allgemein\"", "id=\"einwilligung\"");

		params.set("action", "save");
		params.add("diagnosis.recordedOn", "2026-13-45");
		mvc.perform(postForm("/mtb-diagnoses/3", params))
			.andExpect(status().isBadRequest())
			.andExpect(view().name("episodes/allgemein"))
			.andExpect(model().attributeHasFieldErrors("diagnosisForm_3", "diagnosis.recordedOn"));
		verify(service, never()).update(any(), any(), any(), any(), any());
	}

	@Test
	void savedMarkOnTheAllgemeinPageOnlyInTheSavedDiagnosis() throws Exception {
		stubAllgemeinOfDiagnosis3();
		String html = mvc.perform(get("/episodes/5/allgemein").flashAttr("savedSection", "staging")
			.flashAttr("savedDiagnosis", 3L)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

		int staging = html.indexOf("id=\"diagnosis-3-staging\"");
		assertThat(html.substring(staging, html.indexOf("</section>", staging))).contains("class=\"saved\"");
		assertThat(html.indexOf("class=\"saved\"")).isEqualTo(html.lastIndexOf("class=\"saved\""));
	}

	@Test
	void unknownReturnPageOfTheDiagnosisFormIs400() throws Exception {
		stubAllgemeinOfDiagnosis3();
		MultiValueMap<String, String> params = validParams();
		params.add("back", "elsewhere");
		mvc.perform(postForm("/mtb-diagnoses/3", params)).andExpect(status().isBadRequest());
		verify(service, never()).update(any(), any(), any(), any(), any());
	}
}
