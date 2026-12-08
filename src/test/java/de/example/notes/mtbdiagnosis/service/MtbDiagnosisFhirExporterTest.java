package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.namespace.NamespaceContext;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import de.example.notes.mtbdiagnosis.TestData;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.Reference;

class MtbDiagnosisFhirExporterTest {

	static final String ID = "0b8c1f4e-1111-4a2b-9c3d-123456789abc";

	final MtbDiagnosisFhirExporter exporter = new MtbDiagnosisFhirExporter();

	@Test
	void fullDiagnosisBecomesProfiledCondition() throws Exception {
		Document doc = parse(exporter.toXml(TestData.fullDiagnosis(ID)));
		XPath x = xpath();

		Element root = doc.getDocumentElement();
		assertThat(root.getNamespaceURI()).isEqualTo("http://hl7.org/fhir");
		assertThat(root.getLocalName()).isEqualTo("Condition");
		assertThat(x.evaluate("/f:Condition/f:id/@value", doc)).isEqualTo(ID);
		assertThat(x.evaluate("/f:Condition/f:meta/f:profile/@value", doc)).isEqualTo(
				"https://www.medizininformatik-initiative.de/fhir/ext/modul-mtb/StructureDefinition/mii-pr-mtb-diagnose-primaertumor|2027.0.0-ballot.1");
		assertThat(x.evaluate("/f:Condition/f:text/f:status/@value", doc)).isEqualTo("generated");
		assertThat(x.evaluate("/f:Condition/f:text/h:div/h:p", doc)).contains("C34.1").contains("P-1");
		assertThat(x.evaluate(
				"/f:Condition/f:extension[@url='http://hl7.org/fhir/StructureDefinition/condition-assertedDate']/f:valueDateTime/@value",
				doc))
			.isEqualTo("2026-03-01");
		assertThat(x.evaluate("/f:Condition/f:category/f:coding/f:system/@value", doc)).isEqualTo("http://snomed.info/sct");
		assertThat(x.evaluate("/f:Condition/f:category/f:coding/f:code/@value", doc)).isEqualTo("55342001");
		assertThat(x.evaluate("/f:Condition/f:code/f:coding/f:system/@value", doc))
			.isEqualTo("http://fhir.de/CodeSystem/bfarm/icd-10-gm");
		assertThat(x.evaluate("/f:Condition/f:code/f:coding/f:version/@value", doc)).isEqualTo("2026");
		assertThat(x.evaluate("/f:Condition/f:code/f:coding/f:code/@value", doc)).isEqualTo("C34.1");
		assertThat(x.evaluate("/f:Condition/f:code/f:coding/f:display/@value", doc))
			.isEqualTo("Bronchialkarzinom Oberlappen");
		assertThat(x.evaluate("/f:Condition/f:bodySite/f:coding/f:system/@value", doc))
			.isEqualTo("http://terminology.hl7.org/CodeSystem/icd-o-3");
		assertThat(x.evaluate("/f:Condition/f:bodySite/f:coding/f:code/@value", doc)).isEqualTo("C34.1");
		assertThat(x.evaluate("/f:Condition/f:subject/f:reference/@value", doc)).isEqualTo("Patient/P-1");
		assertThat(x.evaluate("/f:Condition/f:subject/f:display/@value", doc)).isEqualTo("Patient One");
		assertThat(x.evaluate("/f:Condition/f:recordedDate/@value", doc)).isEqualTo("2026-03-01");
		assertThat(x.evaluate("/f:Condition/f:note/f:text/@value", doc)).isEqualTo("First note");
		assertThat(x.evaluate("count(/f:Condition/f:stage)", doc)).isEqualTo("0");
	}

	@Test
	void elementsFollowFhirConditionOrder() throws Exception {
		Document doc = parse(exporter.toXml(TestData.fullDiagnosis(ID)));
		assertThat(childNames(doc.getDocumentElement())).containsExactly("id", "meta", "text", "extension",
				"category", "code", "bodySite", "subject", "recordedDate", "note");
		Element coding = (Element) xpath().evaluate("/f:Condition/f:code/f:coding", doc, XPathConstants.NODE);
		assertThat(childNames(coding)).containsExactly("system", "version", "code", "display");
	}

	@Test
	void optionalPartsAreLeftOut() throws Exception {
		MtbDiagnosis d = minimal();
		Document doc = parse(exporter.toXml(d));
		assertThat(childNames(doc.getDocumentElement())).containsExactly("id", "meta", "text", "extension",
				"category", "code", "subject", "recordedDate");
		assertThat(xpath().evaluate("count(/f:Condition/f:code//f:display | /f:Condition/f:subject/f:display)", doc))
			.isEqualTo("0");
	}

	@Test
	void patientIdThatIsNoFhirIdBecomesIdentifier() throws Exception {
		MtbDiagnosis d = minimal();
		d.setPatient(new Reference().id("P 1/2").system("urn:patients"));
		Document doc = parse(exporter.toXml(d));
		XPath x = xpath();
		assertThat(x.evaluate("count(/f:Condition/f:subject/f:reference)", doc)).isEqualTo("0");
		assertThat(x.evaluate("/f:Condition/f:subject/f:type/@value", doc)).isEqualTo("Patient");
		assertThat(x.evaluate("/f:Condition/f:subject/f:identifier/f:system/@value", doc)).isEqualTo("urn:patients");
		assertThat(x.evaluate("/f:Condition/f:subject/f:identifier/f:value/@value", doc)).isEqualTo("P 1/2");
	}

	@Test
	void specialCharactersAreEscaped() throws Exception {
		MtbDiagnosis d = minimal();
		d.setNotes(new ArrayList<>(List.of("a < b & \"c\"")));
		Document doc = parse(exporter.toXml(d));
		assertThat(xpath().evaluate("/f:Condition/f:note/f:text/@value", doc)).isEqualTo("a < b & \"c\"");
	}

	@Test
	void missingRequiredDataIsReported() {
		MtbDiagnosis d = new MtbDiagnosis();
		d.setPatient(new Reference().id("P-1"));
		assertThat(exporter.missingFields(d)).containsExactly("recorded on (date)", "diagnosis code (ICD-10-GM)");

		d.setRecordedOn(TestData.date(2026, 3, 1));
		d.setCode(TestData.coding("C34.1", null, "http://example.org/other", null));
		assertThat(exporter.missingFields(d)).hasSize(2)
			.anySatisfy(m -> assertThat(m).startsWith("diagnosis code from ICD-10-GM"))
			.anySatisfy(m -> assertThat(m).startsWith("ICD-10-GM version"));

		d.setCode(TestData.coding("C34.1", null, TestData.ICD10_SYSTEM, "26"));
		assertThat(exporter.missingFields(d)).singleElement().asString().startsWith("ICD-10-GM version");

		assertThatThrownBy(() -> exporter.toXml(d)).isInstanceOf(MtbDiagnosisNotExportableException.class)
			.hasMessageContaining("ICD-10-GM version");
		assertThat(exporter.missingFields(minimal())).isEmpty();
	}

	@Test
	void fileNameUsesDiagnosisId() {
		assertThat(exporter.fileName(TestData.fullDiagnosis(ID))).isEqualTo("Condition-" + ID + ".xml");
		assertThat(exporter.fileName(new MtbDiagnosis())).isEqualTo("Condition.xml");
	}

	/** Only what the profile requires. */
	static MtbDiagnosis minimal() {
		MtbDiagnosis d = new MtbDiagnosis();
		d.setId(ID);
		d.setPatient(new Reference().id("P-1"));
		d.setRecordedOn(TestData.date(2026, 3, 1));
		d.setCode(TestData.coding("C34.1", null, TestData.ICD10_SYSTEM, "2026"));
		return d;
	}

	static Document parse(byte[] xml) throws Exception {
		DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
		factory.setNamespaceAware(true);
		factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
		return factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
	}

	static XPath xpath() {
		XPath xpath = XPathFactory.newInstance().newXPath();
		xpath.setNamespaceContext(new NamespaceContext() {
			@Override
			public String getNamespaceURI(String prefix) {
				return switch (prefix) {
					case "f" -> "http://hl7.org/fhir";
					case "h" -> "http://www.w3.org/1999/xhtml";
					default -> XMLConstants.NULL_NS_URI;
				};
			}

			@Override
			public String getPrefix(String uri) {
				return null;
			}

			@Override
			public java.util.Iterator<String> getPrefixes(String uri) {
				return null;
			}
		});
		return xpath;
	}

	static List<String> childNames(Element element) {
		List<String> names = new ArrayList<>();
		NodeList children = element.getChildNodes();
		for (int i = 0; i < children.getLength(); i++) {
			Node child = children.item(i);
			if (child.getNodeType() == Node.ELEMENT_NODE) {
				names.add(child.getLocalName());
			}
		}
		return names;
	}
}
