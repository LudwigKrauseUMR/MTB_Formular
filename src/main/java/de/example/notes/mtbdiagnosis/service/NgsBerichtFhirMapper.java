package de.example.notes.mtbdiagnosis.service;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Function;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Procedure;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.StringType;
import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;

/**
 * MTB-129: FHIR resources of an NGS-Bericht whose direct parts are simple texts (MII MTB 2026.0.1):
 * <ul>
 * <li>NGS_Bericht → DiagnosticReport {@code mii-pr-mtb-ngs-bericht}: status final, category GE, LOINC 51969-4, issued =
 * Erstellungsdatum.</li>
 * <li>TMB, HRD_Score, BRCAness, MSI, the variants and Ploidie → one Observation "NGS-Ergebnisse" in {@code result} with
 * one component per filled text ({@code valueString}), coded as in the part's MII profile. It claims no profile: the MII
 * profiles of the parts need structured values. It is one Observation because in MTB 2026.0.1 the slice
 * {@code result:Tumorzellgehalt} (at most one) accepts any Observation, so an Observation per part is rejected with
 * "matches more than one slice" (decision 0022).</li>
 * <li>NGS_QC and NGS_Metadaten → notes of one Procedure {@code mii-pr-mtb-genomic-study}, which the report refers to
 * with the extension {@code mii-ex-mtb-ngs-bericht-genomic-study}.</li>
 * </ul>
 * Empty parts are left out; an entry without any value is not exported.
 */
@Component
public class NgsBerichtFhirMapper {

	static final String REPORT_CODE = "51969-4";

	private static final String V2_DIAGNOSTIC_SERVICE = "http://terminology.hl7.org/CodeSystem/v2-0074";

	private static final Coding GENETICS = new Coding(V2_DIAGNOSTIC_SERVICE, "GE", "Genetics");

	private static final Coding VARIANT_CODE = new Coding(MiiMtbRelease.LOINC, "69548-6", "Genetic variant assessment");

	/** One text of the report that becomes a component; {@code code} may be null. */
	private record Finding(String name, Coding code, Function<NgsBericht, String> text) {
	}

	/** Ploidie has no code: its profile's NCIt code system is on no terminology server. */
	private static final List<Finding> FINDINGS = List.of(new Finding("TMB", loinc("94076-7"), NgsBericht::getTmb),
			new Finding("HRD-Score", loinc("107286-7"), NgsBericht::getHrdScore),
			new Finding("BRCAness", new Coding(MiiMtbRelease.MOLEKULARE_BIOMARKER_CODE_SYSTEM, "brcaness", "BRCAness"),
					NgsBericht::getBrcaness),
			new Finding("MSI", loinc("81695-9"), NgsBericht::getMsi),
			new Finding("Einfache Variante", VARIANT_CODE, NgsBericht::getEinfacheVariante),
			new Finding("RNA-Seq", VARIANT_CODE, NgsBericht::getRnaSeq),
			new Finding("RNA-Fusion", VARIANT_CODE, NgsBericht::getRnaFusion),
			new Finding("DNA-Fusion", VARIANT_CODE, NgsBericht::getDnaFusion),
			new Finding("Ploidie", null, NgsBericht::getPloidie),
			new Finding("Copy-Number-Variante", VARIANT_CODE, NgsBericht::getCnv));

	/** The report followed by the resources it refers to; empty when the entry has no value. */
	List<Resource> resources(NgsBericht bericht, String patientReference) {
		DiagnosticReport report = report(bericht, patientReference);
		List<Resource> resources = new ArrayList<>();
		resources.add(report);

		if (hasText(bericht.getNgsQc()) || hasText(bericht.getNgsMetadaten())) {
			Procedure study = genomicStudy(bericht, patientReference);
			resources.add(study);
			report.addExtension(new Extension(MiiMtbRelease.NGS_BERICHT_GENOMIC_STUDY_EXTENSION, reference(study)));
		}
		Observation results = results(bericht, patientReference);
		if (results.hasComponent()) {
			resources.add(results);
			report.addResult(reference(results));
		}
		return resources.size() == 1 && bericht.getErstellungsdatum() == null ? List.of() : resources;
	}

	private static DiagnosticReport report(NgsBericht bericht, String patientReference) {
		DiagnosticReport report = new DiagnosticReport();
		report.setId(EpisodePartsFhirMapper.id("ngs-bericht", bericht.getPk()));
		report.getMeta().addProfile(MiiMtbRelease.NGS_BERICHT_PROFILE);
		report.setStatus(DiagnosticReport.DiagnosticReportStatus.FINAL);
		report.addCategory().addCoding(GENETICS.copy());
		report.getCode().addCoding(new Coding(MiiMtbRelease.LOINC, REPORT_CODE, "Genetic analysis report"));
		report.setSubject(new Reference(patientReference));
		if (bericht.getErstellungsdatum() != null) {
			report.setIssued(Date.from(bericht.getErstellungsdatum().atStartOfDay(ZoneId.systemDefault()).toInstant()));
		}
		return report;
	}

	private static Procedure genomicStudy(NgsBericht bericht, String patientReference) {
		Procedure study = new Procedure();
		study.setId(EpisodePartsFhirMapper.id("ngs-genomic-study", bericht.getPk()));
		study.getMeta().addProfile(MiiMtbRelease.GENOMIC_STUDY_PROFILE);
		study.setStatus(Procedure.ProcedureStatus.COMPLETED);
		study.setCategory(new CodeableConcept().addCoding(laboratory()));
		study.setSubject(new Reference(patientReference));
		if (hasText(bericht.getNgsQc())) {
			study.addNote().setText("NGS-QC: " + bericht.getNgsQc());
		}
		if (hasText(bericht.getNgsMetadaten())) {
			study.addNote().setText("NGS-Metadaten: " + bericht.getNgsMetadaten());
		}
		return study;
	}

	private static Observation results(NgsBericht bericht, String patientReference) {
		Observation observation = new Observation();
		observation.setId(EpisodePartsFhirMapper.id("ngs-ergebnisse", bericht.getPk()));
		observation.setStatus(Observation.ObservationStatus.FINAL);
		observation.addCategory().addCoding(laboratory());
		observation.addCategory().addCoding(GENETICS.copy());
		observation.getCode().setText("NGS-Ergebnisse");
		observation.setSubject(new Reference(patientReference));
		for (Finding finding : FINDINGS) {
			String text = finding.text().apply(bericht);
			if (hasText(text)) {
				CodeableConcept code = new CodeableConcept().setText(finding.name());
				if (finding.code() != null) {
					code.addCoding(finding.code().copy());
				}
				observation.addComponent().setCode(code).setValue(new StringType(text));
			}
		}
		return observation;
	}

	private static Coding laboratory() {
		return new Coding(EpisodePartsFhirMapper.OBSERVATION_CATEGORY, "laboratory", "Laboratory");
	}

	private static Coding loinc(String code) {
		return new Coding().setSystem(MiiMtbRelease.LOINC).setCode(code);
	}

	private static Reference reference(Resource resource) {
		return new Reference("urn:uuid:" + resource.getIdElement().getIdPart());
	}

	private static boolean hasText(String text) {
		return text != null && !text.isBlank();
	}
}
