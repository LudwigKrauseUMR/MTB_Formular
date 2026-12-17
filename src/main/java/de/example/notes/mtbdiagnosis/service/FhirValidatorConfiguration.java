package de.example.notes.mtbdiagnosis.service;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * The HTTP client for the MII FHIR validator (MTB-119). Spring's {@link RestClient} on the JDK HTTP client, so
 * no further dependency is needed. Validating a Bundle with terminology lookups can take a while, hence the long
 * read timeout; the connect timeout is short so that a validator that is not running is reported quickly.
 */
@Configuration(proxyBeanMethods = false)
class FhirValidatorConfiguration {

	@Bean
	RestClient fhirValidatorRestClient(@Value("${mtb.fhir-validator.connect-timeout:5s}") Duration connectTimeout,
			@Value("${mtb.fhir-validator.read-timeout:180s}") Duration readTimeout) {
		HttpClient httpClient = HttpClient.newBuilder().connectTimeout(connectTimeout).build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(readTimeout);
		return RestClient.builder().requestFactory(requestFactory).build();
	}
}
