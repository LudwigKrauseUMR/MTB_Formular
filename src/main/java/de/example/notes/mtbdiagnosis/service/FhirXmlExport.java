package de.example.notes.mtbdiagnosis.service;

/** One exported diagnosis: the FHIR XML document (UTF-8) and the file name to offer for download. */
public record FhirXmlExport(String fileName, byte[] content) {
}
