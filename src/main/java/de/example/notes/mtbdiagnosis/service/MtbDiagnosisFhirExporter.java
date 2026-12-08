package de.example.notes.mtbdiagnosis.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.Reference;

/**
 * Writes an MV64e diagnosis as FHIR R4 XML {@code Condition} conforming to the MII MTB profile
 * {@value #PROFILE} (StructureDefinition-mii-pr-mtb-diagnose-primaertumor, MII MTB package
 * 2027.0.0-ballot.1).
 *
 * <p>Elements follow the order of the FHIR R4 Condition definition, as FHIR XML requires. The profile's
 * mandatory elements that come from entered data are the recorded date (→ {@code recordedDate} and the
 * {@code condition-assertedDate} extension) and the ICD-10-GM code with its year version (→ the
 * {@code icd10-gm} slice of {@code code.coding}); {@link #missingFields} lists what is missing.
 */
@Component
public class MtbDiagnosisFhirExporter {

	static final String FHIR_NS = "http://hl7.org/fhir";

	static final String XHTML_NS = "http://www.w3.org/1999/xhtml";

	static final String PROFILE = "https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/StructureDefinition/mii-pr-mtb-diagnose-primaertumor";

	static final String PROFILE_VERSION = "2027.0.0-ballot.1";

	static final String ASSERTED_DATE_URL = "http://hl7.org/fhir/StructureDefinition/condition-assertedDate";

	static final String SNOMED = "http://snomed.info/sct";

	static final String ICD10_GM = "http://fhir.de/CodeSystem/bfarm/icd-10-gm";

	/** ICD-O-3 as the profile's {@code bodySite.coding:icd-o-3} slice names it. */
	static final String ICD_O_3 = "http://terminology.hl7.org/CodeSystem/icd-o-3";

	/** ICD-O-3 as the form stores it (MV64e convention). */
	static final String ICD_O_3_OID = "urn:oid:2.16.840.1.113883.6.43.1";

	/** FHIR {@code id} datatype. */
	private static final Pattern FHIR_ID = Pattern.compile("[A-Za-z0-9\\-.]{1,64}");

	/** ICD-10-GM version: always the four-digit year (profile, {@code code.coding:icd10-gm.version}). */
	private static final Pattern YEAR = Pattern.compile("\\d{4}");

	private static final ZoneId ZONE = ZoneId.systemDefault();

	/**
	 * What the profile requires but {@code diagnosis} does not have, as sentences for the user; empty
	 * when the diagnosis can be exported.
	 */
	public List<String> missingFields(MtbDiagnosis diagnosis) {
		List<String> missing = new ArrayList<>();
		if (diagnosis.getPatient() == null || isBlank(diagnosis.getPatient().getId())) {
			missing.add("patient ID");
		}
		if (diagnosis.getRecordedOn() == null) {
			missing.add("recorded on (date)");
		}
		Coding code = diagnosis.getCode();
		if (code == null || isBlank(code.getCode())) {
			missing.add("diagnosis code (ICD-10-GM)");
		}
		else {
			if (code.getSystem() != null && !ICD10_GM.equals(code.getSystem())) {
				missing.add("diagnosis code from ICD-10-GM (stored system: " + code.getSystem() + ")");
			}
			if (code.getVersion() == null || !YEAR.matcher(code.getVersion()).matches()) {
				missing.add("ICD-10-GM version (four-digit year, e.g. 2026)");
			}
		}
		return missing;
	}

	/**
	 * The diagnosis as FHIR XML (UTF-8). Call only when {@link #missingFields} is empty.
	 * @throws MtbDiagnosisNotExportableException when required data is missing
	 */
	public byte[] toXml(MtbDiagnosis diagnosis) {
		List<String> missing = missingFields(diagnosis);
		if (!missing.isEmpty()) {
			throw new MtbDiagnosisNotExportableException(missing);
		}
		Document doc = newDocument();
		Element condition = doc.createElementNS(FHIR_NS, "Condition");
		condition.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns", FHIR_NS);
		doc.appendChild(condition);

		if (diagnosis.getId() != null && FHIR_ID.matcher(diagnosis.getId()).matches()) {
			value(condition, "id", diagnosis.getId());
		}
		Element meta = child(condition, "meta");
		value(meta, "profile", PROFILE + "|" + PROFILE_VERSION);
		narrative(condition, diagnosis);

		String recorded = fhirDate(diagnosis.getRecordedOn());
		Element asserted = child(condition, "extension");
		asserted.setAttribute("url", ASSERTED_DATE_URL);
		value(asserted, "valueDateTime", recorded);

		coding(child(child(condition, "category"), "coding"), SNOMED, null, "55342001", "Neoplastic disease");

		Coding code = diagnosis.getCode();
		coding(child(child(condition, "code"), "coding"), ICD10_GM, code.getVersion(), code.getCode(),
				code.getDisplay());

		Coding topography = diagnosis.getTopography();
		if (topography != null && !isBlank(topography.getCode())) {
			coding(child(child(condition, "bodySite"), "coding"), topographySystem(topography.getSystem()),
					topography.getVersion(), topography.getCode(), topography.getDisplay());
		}

		subject(child(condition, "subject"), diagnosis.getPatient());
		value(condition, "recordedDate", recorded);

		if (diagnosis.getNotes() != null) {
			diagnosis.getNotes()
				.stream()
				.filter(note -> !isBlank(note))
				.forEach(note -> value(child(condition, "note"), "text", note));
		}
		return serialize(doc);
	}

	/** File name for the export, e.g. {@code Condition-<diagnosis id>.xml}. */
	public String fileName(MtbDiagnosis diagnosis) {
		String id = diagnosis.getId() == null ? "" : diagnosis.getId().replaceAll("[^A-Za-z0-9\\-.]", "_");
		return id.isEmpty() ? "Condition.xml" : "Condition-" + id + ".xml";
	}

	/** Patient as relative reference when its ID is a valid FHIR id, otherwise as logical identifier. */
	private void subject(Element subject, Reference patient) {
		String id = patient.getId().strip();
		if (FHIR_ID.matcher(id).matches()) {
			value(subject, "reference", "Patient/" + id);
		}
		else {
			value(subject, "type", "Patient");
			Element identifier = child(subject, "identifier");
			if (!isBlank(patient.getSystem())) {
				value(identifier, "system", patient.getSystem());
			}
			value(identifier, "value", id);
		}
		if (!isBlank(patient.getDisplay())) {
			value(subject, "display", patient.getDisplay());
		}
	}

	/** Short human-readable summary (FHIR invariant dom-6 recommends a narrative). */
	private void narrative(Element condition, MtbDiagnosis diagnosis) {
		Element text = child(condition, "text");
		value(text, "status", "generated");
		Element div = condition.getOwnerDocument().createElementNS(XHTML_NS, "div");
		div.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns", XHTML_NS);
		text.appendChild(div);
		Coding code = diagnosis.getCode();
		StringBuilder summary = new StringBuilder("Diagnose ").append(code.getCode());
		if (!isBlank(code.getDisplay())) {
			summary.append(" (").append(code.getDisplay()).append(')');
		}
		summary.append(", ICD-10-GM ").append(code.getVersion());
		summary.append("; Patient ").append(diagnosis.getPatient().getId().strip());
		summary.append("; erfasst am ").append(fhirDate(diagnosis.getRecordedOn()));
		Element p = condition.getOwnerDocument().createElementNS(XHTML_NS, "p");
		p.setTextContent(summary.toString());
		div.appendChild(p);
	}

	private static String topographySystem(String stored) {
		return stored == null || ICD_O_3_OID.equals(stored) ? ICD_O_3 : stored;
	}

	private static void coding(Element coding, String system, String version, String code, String display) {
		value(coding, "system", system);
		if (!isBlank(version)) {
			value(coding, "version", version);
		}
		value(coding, "code", code.strip());
		if (!isBlank(display)) {
			value(coding, "display", display);
		}
	}

	private static Element child(Element parent, String name) {
		Element element = parent.getOwnerDocument().createElementNS(FHIR_NS, name);
		parent.appendChild(element);
		return element;
	}

	/** A FHIR primitive: {@code <name value="..."/>}. */
	private static void value(Element parent, String name, String value) {
		child(parent, name).setAttribute("value", value);
	}

	/** Calendar date in the JVM default time zone, as everywhere in the application (decision 0004). */
	private static String fhirDate(Date date) {
		LocalDate local = date.toInstant().atZone(ZONE).toLocalDate();
		return local.toString();
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}

	private static Document newDocument() {
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			factory.setNamespaceAware(true);
			factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			return factory.newDocumentBuilder().newDocument();
		}
		catch (ParserConfigurationException e) {
			throw new IllegalStateException("No XML document builder available", e);
		}
	}

	private static byte[] serialize(Document doc) {
		try {
			TransformerFactory factory = TransformerFactory.newInstance();
			factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			Transformer transformer = factory.newTransformer();
			transformer.setOutputProperty(OutputKeys.ENCODING, StandardCharsets.UTF_8.name());
			transformer.setOutputProperty(OutputKeys.INDENT, "yes");
			transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
			doc.setXmlStandalone(true);
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			transformer.transform(new DOMSource(doc), new StreamResult(out));
			return out.toByteArray();
		}
		catch (TransformerException e) {
			throw new IllegalStateException("Could not write FHIR XML", e);
		}
	}
}
