package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import ca.uhn.fhir.context.FhirContext;
import de.example.notes.mtbdiagnosis.dto.FhirValidationResult;

/** The validator is a mock HTTP server; the export is a mock: no Spring context needed. */
@Tag("fhir")
class FhirValidationServiceTest {

	static final String URL = "http://validator.test/validateResource";

	static final String EXPORT = "<Bundle xmlns=\"http://hl7.org/fhir\"/>";

	static final MediaType FHIR_XML = MediaType.parseMediaType("application/fhir+xml");

	MockRestServiceServer server;

	MtbFhirExportService export = mock(MtbFhirExportService.class);

	FhirValidationService validation;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		validation = new FhirValidationService(export, FhirContext.forR4Cached(), builder.build(), URL);
		when(export.exportXml(1L)).thenReturn(new FhirXmlExport("x.xml", EXPORT.getBytes(StandardCharsets.UTF_8)));
	}

	static String outcome(String... issues) {
		return "<OperationOutcome xmlns=\"http://hl7.org/fhir\">" + String.join("", issues) + "</OperationOutcome>";
	}

	static String issue(String severity, String expression, String text) {
		return "<issue><severity value=\"" + severity + "\"/><code value=\"processing\"/><details><text value=\"" + text
				+ "\"/></details><expression value=\"" + expression + "\"/></issue>";
	}

	@Test
	void postsTheExportAndReadsTheIssuesMostSevereFirst() {
		server.expect(requestTo(URL))
			.andExpect(method(HttpMethod.POST))
			.andExpect(header("Content-Type", "application/fhir+xml"))
			.andExpect(header("Accept", "application/fhir+xml"))
			.andExpect(content().string(EXPORT))
			.andRespond(withSuccess(outcome(issue("information", "Bundle.entry[0]", "Info"),
					issue("warning", "Bundle.entry[1]", "Warn"), issue("error", "Bundle.entry[2].code", "Bad code")), FHIR_XML));

		FhirValidationResult result = validation.validate(1L);

		server.verify();
		assertThat(result.isAvailable()).isTrue();
		assertThat(result.isValid()).isFalse();
		assertThat(result.validatorUrl()).isEqualTo(URL);
		assertThat(result.issues()).extracting(i -> i.severity()).containsExactly("error", "warning", "information");
		assertThat(result.issues().get(0).location()).isEqualTo("Bundle.entry[2].code");
		assertThat(result.issues().get(0).message()).isEqualTo("Bad code");
		assertThat(result.count("error")).isEqualTo(1);
	}

	@Test
	void onlyWarningsIsValid() {
		server.expect(requestTo(URL)).andRespond(withSuccess(outcome(issue("warning", "Bundle", "dom-6")), FHIR_XML));

		assertThat(validation.validate(1L).isValid()).isTrue();
	}

	@Test
	void validatorNotRunningIsReportedNotThrown() {
		server.expect(requestTo(URL)).andRespond(withException(new ConnectException("Connection refused")));

		FhirValidationResult result = validation.validate(1L);

		assertThat(result.isAvailable()).isFalse();
		assertThat(result.isValid()).isFalse();
		assertThat(result.problem()).contains("not reachable", URL);
	}

	@Test
	void rejectedRequestWithOperationOutcomeShowsItsIssues() {
		server.expect(requestTo(URL))
			.andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(FHIR_XML)
				.body(outcome(issue("fatal", "Bundle", "Unable to parse"))));

		FhirValidationResult result = validation.validate(1L);

		assertThat(result.isAvailable()).isTrue();
		assertThat(result.issues()).singleElement().satisfies(i -> assertThat(i.isError()).isTrue());
	}

	@Test
	void answerWithoutOperationOutcomeIsAProblem() {
		server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.NOT_FOUND).body("<html>404</html>"));

		FhirValidationResult result = validation.validate(1L);

		assertThat(result.isAvailable()).isFalse();
		assertThat(result.problem()).contains("HTTP 404");
	}

	@Test
	void unknownDiagnosisIsNotSent() {
		when(export.exportXml(9L)).thenThrow(new MtbDiagnosisNotFoundException(9L));

		assertThatThrownBy(() -> validation.validate(9L)).isInstanceOf(MtbDiagnosisNotFoundException.class);
		server.verify();
	}

	/** MTB-128: the Molekulares Tumorboard's export is sent the same way. */
	@Test
	void validatesTheTumorboardExport() {
		when(export.exportEpisodeXml(5L)).thenReturn(new FhirXmlExport("t.xml", EXPORT.getBytes(StandardCharsets.UTF_8)));
		server.expect(requestTo(URL))
			.andExpect(method(HttpMethod.POST))
			.andExpect(content().string(EXPORT))
			.andRespond(withSuccess(outcome(issue("warning", "Bundle.entry[1]", "Warn")), FHIR_XML));

		FhirValidationResult result = validation.validateEpisode(5L);

		server.verify();
		assertThat(result.isValid()).isTrue();
		assertThat(result.issues()).extracting(i -> i.message()).containsExactly("Warn");
	}
}
