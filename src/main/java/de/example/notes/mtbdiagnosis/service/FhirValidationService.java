package de.example.notes.mtbdiagnosis.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.OperationOutcome;
import org.hl7.fhir.r4.model.StringType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.DataFormatException;
import de.example.notes.mtbdiagnosis.dto.FhirValidationIssue;
import de.example.notes.mtbdiagnosis.dto.FhirValidationResult;

/**
 * Validates the FHIR export of a diagnosis with the MII FHIR validator
 * (https://github.com/medizininformatik-initiative/mii-fhir-validator, MTB-119): posts the XML of
 * {@link MtbFhirExportService#exportXml} to its {@code /validateResource} endpoint and reads the returned
 * {@code OperationOutcome}. The validator is an external service at {@code mtb.fhir-validator.url}; this class
 * never starts it.
 */
@Service
public class FhirValidationService {

	private static final Logger log = LoggerFactory.getLogger(FhirValidationService.class);

	static final MediaType FHIR_XML = MediaType.parseMediaType("application/fhir+xml");

	/** Most severe first, as the validator's own UI lists them. */
	private static final Map<String, Integer> SEVERITY_ORDER = Map.of("fatal", 0, "error", 1, "warning", 2,
			"information", 3);

	private final MtbFhirExportService export;

	private final FhirContext fhirContext;

	private final RestClient restClient;

	private final String validatorUrl;

	public FhirValidationService(MtbFhirExportService export, FhirContext fhirContext, RestClient fhirValidatorRestClient,
			@Value("${mtb.fhir-validator.url:http://localhost:8083/validateResource}") String validatorUrl) {
		this.export = export;
		this.fhirContext = fhirContext;
		this.restClient = fhirValidatorRestClient;
		this.validatorUrl = validatorUrl;
	}

	/**
	 * Validates the export of diagnosis {@code pk}. Throws {@link MtbDiagnosisNotFoundException} for an unknown
	 * diagnosis; a validator that is not reachable or answers with something other than an OperationOutcome gives
	 * a result with a {@link FhirValidationResult#problem()}.
	 */
	public FhirValidationResult validate(Long pk) {
		return validateXml(export.exportXml(pk).content());
	}

	/**
	 * MTB-128: validates the export of the whole Molekulares Tumorboard (episode of care) {@code episodePk}; throws
	 * {@link EpisodeNotFoundException} for an unknown one.
	 */
	public FhirValidationResult validateEpisode(Long episodePk) {
		return validateXml(export.exportEpisodeXml(episodePk).content());
	}

	private FhirValidationResult validateXml(byte[] xml) {
		String body;
		try {
			body = restClient.post()
				.uri(validatorUrl)
				.contentType(FHIR_XML)
				.accept(FHIR_XML)
				.body(xml)
				.retrieve()
				.body(String.class);
		}
		catch (RestClientResponseException e) {
			// The validator may answer a rejected request with an OperationOutcome too: show it if so.
			body = e.getResponseBodyAsString();
			if (!looksLikeOperationOutcome(body)) {
				log.warn("FHIR validator at {} answered HTTP {}", validatorUrl, e.getStatusCode().value());
				return FhirValidationResult.unavailable(validatorUrl,
						"The FHIR validator answered HTTP " + e.getStatusCode().value() + " without a validation result.");
			}
		}
		catch (ResourceAccessException e) {
			log.warn("FHIR validator at {} not reachable: {}", validatorUrl, e.getMessage());
			return FhirValidationResult.unavailable(validatorUrl,
					"The FHIR validator is not reachable at " + validatorUrl + ". Is it running?");
		}
		catch (RestClientException e) {
			log.warn("FHIR validator at {} failed: {}", validatorUrl, e.getMessage());
			return FhirValidationResult.unavailable(validatorUrl, "The request to the FHIR validator failed.");
		}
		return parse(body);
	}

	private FhirValidationResult parse(String body) {
		if (!looksLikeOperationOutcome(body)) {
			return FhirValidationResult.unavailable(validatorUrl, "The FHIR validator returned no OperationOutcome.");
		}
		OperationOutcome outcome;
		try {
			outcome = fhirContext.newXmlParser().parseResource(OperationOutcome.class, body);
		}
		catch (DataFormatException e) {
			log.warn("Unreadable OperationOutcome from FHIR validator at {}: {}", validatorUrl, e.getMessage());
			return FhirValidationResult.unavailable(validatorUrl, "The FHIR validator returned an unreadable OperationOutcome.");
		}
		List<FhirValidationIssue> issues = outcome.getIssue()
			.stream()
			.map(FhirValidationService::toIssue)
			.sorted(Comparator.comparing(i -> SEVERITY_ORDER.getOrDefault(i.severity(), 4)))
			.toList();
		return new FhirValidationResult(validatorUrl, null, issues);
	}

	private static FhirValidationIssue toIssue(OperationOutcome.OperationOutcomeIssueComponent issue) {
		String severity = issue.getSeverity() == null ? "information" : issue.getSeverity().toCode();
		String location = issue.getExpression().stream().map(StringType::getValue).findFirst()
			.orElse(issue.getLocation().stream().map(StringType::getValue).findFirst().orElse(""));
		String message = issue.getDetails().hasText() ? issue.getDetails().getText() : issue.getDiagnostics();
		return new FhirValidationIssue(severity, location, message == null ? "" : message);
	}

	private static boolean looksLikeOperationOutcome(String body) {
		return body != null && body.contains("<OperationOutcome");
	}
}
