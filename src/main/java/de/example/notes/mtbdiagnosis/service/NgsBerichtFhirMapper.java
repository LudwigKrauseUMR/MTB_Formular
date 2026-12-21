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
 * <li>TMB, HRD_Score, BRCAness, MSI, Ploidie and the variants → one Observation each in {@code result}, with the text
 * as {@code valueString} and the code of the part's MII profile. The profile itself is claimed only where it allows
 * such a value (BRCAness, Einfache Variante, RNA-Seq, CNV). TMB, MSI and HRD-Score profiles need a number, the fusion
 * profiles need coded components, and Ploidie needs a code of a system no terminology server has.</li>
 * <li>NGS_QC and NGS_Metadaten → notes of one Procedure {@code mii-pr-mtb-genomic-study}, which the report refers to
 * with the extension {@code mii-ex-mtb-ngs-bericht-genomic-study}.</li>
 * </ul>
 * Empty parts are left out; an entry without any value is not exported.
 */
@Component
public class NgsBerichtFhirMapper {

	static final String REPORT_CODE = "51969-4";

	private static final String V2_DIAGNOSTIC_SERVICE = "http://terminology.hl7.org/CodeSystem/v2-0074";

	private static final String GENOMICS_TBD_CODES = "http://hl7.org/fhir/uv/genomics-reporting/CodeSystem/tbd-codes-cs";

	private static final Coding GENETICS = new Coding(V2_DIAGNOSTIC_SERVICE, "GE", "Genetics");

	private static final Coding BIOMARKER = new Coding().setSystem(GENOMICS_TBD_CODES).setCode("biomarker-category");

	private static final Coding VARIANT_CODE = new Coding(MiiMtbRelease.LOINC, "69548-6", "Genetic variant assessment");

	/** One text of the report that becomes an Observation; {@code code} and {@code profile} may be null. */
	private record Finding(String kind, String name, Coding category, Coding code, String profile,
			Function<NgsBericht, String> text) {
	}

	private static final List<Finding> FINDINGS = List.of(
			new Finding("tmb", "TMB", BIOMARKER, loinc("94076-7"), null, NgsBericht::getTmb),
			new Finding("hrd-score", "HRD-Score", BIOMARKER, loinc("107286-7"), null, NgsBericht::getHrdScore),
			new Finding("brcaness", "BRCAness", BIOMARKER,
					new Coding(MiiMtbRelease.MOLEKULARE_BIOMARKER_CODE_SYSTEM, "brcaness", "BRCAness"),
					MiiMtbRelease.BRCANESS_PROFILE, NgsBericht::getBrcaness),
			new Finding("msi", "MSI", BIOMARKER, loinc("81695-9"), null, NgsBericht::getMsi),
			new Finding("einfache-variante", "Einfache Variante", GENETICS, VARIANT_CODE,
					MiiMtbRelease.EINFACHE_VARIANTE_PROFILE, NgsBericht::getEinfacheVariante),
			new Finding("rna-seq", "RNA-Seq", GENETICS, VARIANT_CODE, MiiMtbRelease.RNA_SEQ_PROFILE,
					NgsBericht::getRnaSeq),
			new Finding("rna-fusion", "RNA-Fusion", GENETICS, VARIANT_CODE, null, NgsBericht::getRnaFusion),
			new Finding("dna-fusion", "DNA-Fusion", GENETICS, VARIANT_CODE, null, NgsBericht::getDnaFusion),
			new Finding("ploidie", "Ploidie", BIOMARKER, null, null, NgsBericht::getPloidie),
			new Finding("cnv", "Copy-Number-Variante", GENETICS, VARIANT_CODE,
					MiiMtbRelease.COPY_NUMBER_VARIANT_PROFILE, NgsBericht::getCnv));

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
		for (Finding finding : FINDINGS) {
			String text = finding.text().apply(bericht);
			if (hasText(text)) {
				Observation observation = observation(bericht, finding, text, patientReference);
				resources.add(observation);
				report.addResult(reference(observation));
			}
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

	private static Observation observation(NgsBericht bericht, Finding finding, String text, String patientReference) {
		Observation observation = new Observation();
		observation.setId(EpisodePartsFhirMapper.id("ngs-" + finding.kind(), bericht.getPk()));
		if (finding.profile() != null) {
			observation.getMeta().addProfile(finding.profile());
		}
		observation.setStatus(Observation.ObservationStatus.FINAL);
		observation.addCategory().addCoding(laboratory());
		observation.addCategory().addCoding(finding.category().copy());
		observation.getCode().setText(finding.name());
		if (finding.code() != null) {
			observation.getCode().addCoding(finding.code().copy());
		}
		observation.setSubject(new Reference(patientReference));
		observation.setValue(new StringType(text));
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
