package de.example.notes.mtbdiagnosis.service;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Condition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.uhn.fhir.context.FhirContext;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.Patient;

/**
 * Exports one stored diagnosis with its patient as FHIR R4 XML: a {@code Bundle} of type
 * {@code collection} with the {@code Patient} and the {@code Condition} (MTB-109). Not validated.
 */
@Service
@Transactional(readOnly = true)
public class MtbFhirExportService {

	private final MtbDiagnosisService diagnoses;

	private final MtbFhirMapper mapper;

	private final FhirContext fhirContext;

	public MtbFhirExportService(MtbDiagnosisService diagnoses, MtbFhirMapper mapper, FhirContext fhirContext) {
		this.diagnoses = diagnoses;
		this.mapper = mapper;
		this.fhirContext = fhirContext;
	}

	/** The diagnosis {@code pk} and its patient as FHIR resources in a collection Bundle. */
	public Bundle toBundle(Long pk) {
		MtbDiagnosis diagnosis = diagnoses.get(pk);
		String patientId = diagnosis.getPatient() == null ? null : diagnosis.getPatient().getId();
		Patient patient = diagnoses.getPatient(patientId);

		Bundle bundle = new Bundle().setType(Bundle.BundleType.COLLECTION);
		bundle.setTimestamp(new Date());
		String patientUrl = "urn:uuid:" + mapper.patientResourceId(patient.getId());
		bundle.addEntry().setFullUrl(patientUrl).setResource(mapper.toFhirPatient(patient));
		Condition condition = mapper.toFhirCondition(diagnosis, patientUrl);
		bundle.addEntry().setFullUrl("urn:uuid:" + diagnosis.getId()).setResource(condition);
		return bundle;
	}

	/** {@link #toBundle} as pretty-printed FHIR XML (UTF-8), with a file name for the download. */
	public FhirXmlExport exportXml(Long pk) {
		Bundle bundle = toBundle(pk);
		String xml = fhirContext.newXmlParser().setPrettyPrint(true).encodeResourceToString(bundle);
		String id = bundle.getEntry().get(1).getResource().getIdElement().getIdPart();
		String name = "MTB-diagnosis-" + (id == null ? pk.toString() : id);
		return new FhirXmlExport(name + ".xml", xml.getBytes(StandardCharsets.UTF_8));
	}
}
