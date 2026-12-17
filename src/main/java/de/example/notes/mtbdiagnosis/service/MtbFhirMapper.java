package de.example.notes.mtbdiagnosis.service;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.hl7.fhir.r4.model.Address;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.BooleanType;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DateType;
import org.hl7.fhir.r4.model.Enumerations.AdministrativeGender;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Component;

import ca.uhn.fhir.model.api.TemporalPrecisionEnum;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;
import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.Patient;
import dev.pcvolkmer.mv64e.model.TumorGrading;
import dev.pcvolkmer.mv64e.model.TumorStaging;
import dev.pcvolkmer.mv64e.model.TumorStagingTnmClassification;
import dev.pcvolkmer.mv64e.model.VitalStatusCoding;

/**
 * Maps the MV64e DTOs {@link Patient} and {@link MtbDiagnosis} to plain FHIR R4 resources (HAPI FHIR
 * model classes): {@link org.hl7.fhir.r4.model.Patient} and {@link Condition}.
 *
 * <p>Since MTB-118 the resources claim the MII profiles that the MII FHIR validator checks: the Patient always
 * claims MII Person {@value #PATIENT_PROFILE} (KDS Base 2026.0.1), the Condition claims
 * {@link MiiMtbRelease#DIAGNOSE_PRIMAERTUMOR_PROFILE} when the data the profile requires is there (see
 * {@link #conformsToDiagnosePrimaertumor}). Code systems and extensions follow the German base profiles and the
 * MII oncology module. Calendar dates are written with day precision in the JVM default time zone, as
 * everywhere in the application (decision 0004).
 */
@Component
public class MtbFhirMapper {

	static final String ICD10_GM = "http://fhir.de/CodeSystem/bfarm/icd-10-gm";

	/** ICD-O-3 as FHIR names it; the form stores the OID {@value #ICD_O_3_OID}. */
	static final String ICD_O_3 = "http://terminology.hl7.org/CodeSystem/icd-o-3";

	static final String ICD_O_3_OID = "urn:oid:2.16.840.1.113883.6.43.1";

	static final String SNOMED = "http://snomed.info/sct";

	/** MII KDS Person, profile Patient (KDS Base 2026.0.1, as loaded by the MII FHIR validator). */
	static final String PATIENT_PROFILE = "https://www.medizininformatik-initiative.de/fhir/core/modul-person/StructureDefinition/Patient";

	/** UICC TNM as MII KDS Onkologie 2026.0.3 names it; the form stores {@value #TNM_SYSTEM_FORM}. */
	static final String TNM_SYSTEM = "https://www.uicc.org/resources/tnm";

	static final String TNM_SYSTEM_FORM = "UICC";

	/** Tumour grading of MII KDS Onkologie 2026.0.3, the value set the form suggests for grading codes. */
	static final String GRADING_SYSTEM = "https://www.medizininformatik-initiative.de/fhir/ext/modul-onko/CodeSystem/mii-cs-onko-grading";

	/** Condition extension {@code Feststellungsdatum} of the primary tumour profile, 1..1 there. */
	static final String ASSERTED_DATE_EXTENSION = "http://hl7.org/fhir/StructureDefinition/condition-assertedDate";

	/** Identifier type "MR" (medical record number): the patient ID is the slice {@code pid} of MII Person. */
	static final String IDENTIFIER_TYPE_SYSTEM = "http://terminology.hl7.org/CodeSystem/v2-0203";

	/** Amtlicher Gemeindeschlüssel on an address (German base profile). */
	static final String AGS_EXTENSION = "http://fhir.de/StructureDefinition/destatis/ags";

	static final String AGS_SYSTEM = "http://fhir.de/sid/destatis/ags";

	/** Patient IDs of this application: a local identifier system, as no institutional one is configured. */
	static final String PATIENT_ID_SYSTEM = "urn:mtb-formular:patient-id";

	/** Diagnosis IDs of this application (generated UUIDs). */
	static final String DIAGNOSIS_ID_SYSTEM = "urn:mtb-formular:diagnosis-id";

	/** A lowercase UUID, as {@code urn:uuid:} fullUrls in a Bundle require. */
	private static final Pattern UUID_LOWERCASE = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

	/**
	 * The FHIR resource id of the patient with this patient ID: a name-based UUID, so the same patient ID
	 * always gives the same resource id (and {@code urn:uuid:} fullUrl in a Bundle).
	 */
	public String patientResourceId(String patientId) {
		return UUID.nameUUIDFromBytes(("patient:" + patientId).getBytes(StandardCharsets.UTF_8)).toString();
	}

	/**
	 * The FHIR resource id of the diagnosis with this diagnosis ID: the ID itself when it is a lowercase UUID
	 * (as generated since decision 0005), otherwise a name-based UUID of it, so that the {@code urn:uuid:}
	 * fullUrl is valid also for older IDs such as "234".
	 */
	public String conditionResourceId(String diagnosisId) {
		if (diagnosisId != null && UUID_LOWERCASE.matcher(diagnosisId).matches()) {
			return diagnosisId;
		}
		return UUID.nameUUIDFromBytes(("diagnosis:" + diagnosisId).getBytes(StandardCharsets.UTF_8)).toString();
	}

	/** The patient; its resource id is {@link #patientResourceId}, the patient ID is an identifier. */
	public org.hl7.fhir.r4.model.Patient toFhirPatient(Patient dto) {
		org.hl7.fhir.r4.model.Patient patient = new org.hl7.fhir.r4.model.Patient();
		patient.setId(patientResourceId(dto.getId()));
		patient.getMeta().addProfile(PATIENT_PROFILE);
		if (!isBlank(dto.getId())) {
			Identifier identifier = patient.addIdentifier().setSystem(PATIENT_ID_SYSTEM).setValue(dto.getId());
			identifier.getType().addCoding(new org.hl7.fhir.r4.model.Coding(IDENTIFIER_TYPE_SYSTEM, "MR", null));
		}
		if (dto.getGender() != null && dto.getGender().getCode() != null) {
			patient.setGender(AdministrativeGender.fromCode(dto.getGender().getCode().getValue()));
		}
		if (dto.getBirthDate() != null) {
			patient.setBirthDateElement(new DateType(dto.getBirthDate(), TemporalPrecisionEnum.DAY));
		}
		if (dto.getDateOfDeath() != null) {
			patient.setDeceased(new DateTimeType(dto.getDateOfDeath(), TemporalPrecisionEnum.DAY));
		}
		else if (dto.getVitalStatus() != null && dto.getVitalStatus().getCode() != null) {
			patient.setDeceased(new BooleanType(dto.getVitalStatus().getCode() == VitalStatusCoding.CodeEnum.DECEASED));
		}
		if (dto.getAddress() != null && !isBlank(dto.getAddress().getMunicipalityCode())) {
			// The German base profile allows the AGS extension on Address.city only.
			Address address = patient.addAddress();
			address.getCityElement().addExtension(AGS_EXTENSION,
					new org.hl7.fhir.r4.model.Coding(AGS_SYSTEM, dto.getAddress().getMunicipalityCode(), null));
		}
		Coding site = dto.getManagingSite();
		if (site != null && !isBlank(site.getCode())) {
			Reference organization = new Reference().setType("Organization")
				.setIdentifier(new Identifier().setSystem(site.getSystem()).setValue(site.getCode()));
			if (!isBlank(site.getDisplay())) {
				organization.setDisplay(site.getDisplay());
			}
			patient.setManagingOrganization(organization);
		}
		return patient;
	}

	/**
	 * The diagnosis as Condition about the patient at {@code patientReference} (a fullUrl or a relative
	 * reference).
	 */
	public Condition toFhirCondition(MtbDiagnosis dto, String patientReference) {
		Condition condition = new Condition();
		condition.setId(conditionResourceId(dto.getId()));
		if (!isBlank(dto.getId())) {
			condition.addIdentifier().setSystem(DIAGNOSIS_ID_SYSTEM).setValue(dto.getId());
		}
		condition.addCategory().addCoding(new org.hl7.fhir.r4.model.Coding(SNOMED, "55342001", "Neoplastic disease"));
		if (dto.getCode() != null && !isBlank(dto.getCode().getCode())) {
			condition.setCode(new CodeableConcept(coding(dto.getCode(), ICD10_GM)));
		}
		if (dto.getTopography() != null && !isBlank(dto.getTopography().getCode())) {
			Coding topography = dto.getTopography();
			String system = topography.getSystem() == null || ICD_O_3_OID.equals(topography.getSystem()) ? ICD_O_3
					: topography.getSystem();
			condition.addBodySite(new CodeableConcept(coding(topography, null).setSystem(system)));
		}
		Reference subject = new Reference(patientReference);
		if (dto.getPatient() != null && !isBlank(dto.getPatient().getDisplay())) {
			subject.setDisplay(dto.getPatient().getDisplay());
		}
		condition.setSubject(subject);
		if (dto.getRecordedOn() != null) {
			condition.setRecordedDateElement(dateTime(dto.getRecordedOn()));
			// MV64e recordedOn is the date the diagnosis was made: the profile's Feststellungsdatum.
			condition.addExtension(ASSERTED_DATE_EXTENSION, dateTime(dto.getRecordedOn()));
		}
		if (dto.getStaging() != null && dto.getStaging().getHistory() != null) {
			dto.getStaging().getHistory().forEach(s -> addStaging(condition, s));
		}
		if (dto.getGrading() != null && dto.getGrading().getHistory() != null) {
			dto.getGrading().getHistory().forEach(g -> addGrading(condition, g));
		}
		if (dto.getHistology() != null) {
			// One evidence element with all reports: the primary tumour profile allows evidence 0..1.
			dto.getHistology().stream().filter(h -> h != null && !isBlank(h.getId())).forEach(h -> {
				Reference report = new Reference().setType("DiagnosticReport")
					.setIdentifier(new Identifier().setSystem(h.getSystem()).setValue(h.getId()));
				if (!isBlank(h.getDisplay())) {
					report.setDisplay(h.getDisplay());
				}
				(condition.hasEvidence() ? condition.getEvidenceFirstRep() : condition.addEvidence()).addDetail(report);
			});
		}
		if (dto.getNotes() != null) {
			dto.getNotes().stream().filter(n -> !isBlank(n)).forEach(n -> condition.addNote(new Annotation().setText(n)));
		}
		if (conformsToDiagnosePrimaertumor(dto)) {
			condition.getMeta().addProfile(MiiMtbRelease.DIAGNOSE_PRIMAERTUMOR_PROFILE);
		}
		return condition;
	}

	/**
	 * Whether the diagnosis has what {@code mii-pr-mtb-diagnose-primaertumor} requires and the form leaves
	 * optional: an ICD-10-GM code with its version, and the date of diagnosis ({@code recordedDate} and the
	 * extension {@code Feststellungsdatum}, both 1..1). Without them the profile is not claimed, so the export
	 * stays valid R4.
	 */
	static boolean conformsToDiagnosePrimaertumor(MtbDiagnosis dto) {
		Coding code = dto.getCode();
		return dto.getRecordedOn() != null && code != null && !isBlank(code.getCode()) && !isBlank(code.getVersion())
				&& (isBlank(code.getSystem()) || ICD10_GM.equals(code.getSystem()));
	}

	/** One staging entry as {@code Condition.stage}: TNM and other classifications in the summary. */
	private void addStaging(Condition condition, TumorStaging staging) {
		Condition.ConditionStageComponent stage = condition.addStage();
		CodeableConcept summary = new CodeableConcept();
		TumorStagingTnmClassification tnm = staging.getTnmClassification();
		List<Coding> tnmCodes = tnm == null ? List.of()
				: Stream.of(tnm.getTumor(), tnm.getNodes(), tnm.getMetastasis()).filter(c -> c != null && !isBlank(c.getCode())).toList();
		List<Coding> others = staging.getOtherClassifications() == null ? List.of()
				: staging.getOtherClassifications().stream().filter(c -> c != null && !isBlank(c.getCode())).toList();
		tnmCodes.forEach(c -> summary.addCoding(tnmCoding(c)));
		others.forEach(c -> summary.addCoding(tnmCoding(c)));
		StringBuilder text = new StringBuilder("Staging");
		if (staging.getMethod() != null && staging.getMethod().getCode() != null) {
			text.append(" (").append(staging.getMethod().getCode().getValue()).append(')');
		}
		if (staging.getDate() != null) {
			text.append(' ').append(dateTime(staging.getDate()).getValueAsString());
		}
		if (!tnmCodes.isEmpty()) {
			text.append(": ").append(tnmCodes.stream().map(Coding::getCode).collect(Collectors.joining(" ")));
		}
		// The TNM edition, dropped from the codings (see withoutVersionIn).
		text.append(versions(Stream.concat(tnmCodes.stream(), others.stream())
			.filter(c -> TNM_SYSTEM.equals(tnmCoding(c).getSystem()))
			.toList()));
		summary.setText(text.toString());
		stage.setSummary(summary);
		stage.setType(new CodeableConcept().setText(staging.getMethod() != null && staging.getMethod().getCode() != null
				? "TNM " + staging.getMethod().getCode().getValue() : "TNM"));
	}

	/** One grading entry as {@code Condition.stage} with type "Grading". */
	private void addGrading(Condition condition, TumorGrading grading) {
		Condition.ConditionStageComponent stage = condition.addStage();
		CodeableConcept summary = new CodeableConcept();
		if (grading.getCodes() != null) {
			grading.getCodes().stream().filter(c -> c != null && !isBlank(c.getCode()))
				.forEach(c -> summary.addCoding(withoutVersionIn(coding(c, GRADING_SYSTEM), GRADING_SYSTEM)));
		}
		summary.setText((grading.getDate() == null ? "Grading" : "Grading " + dateTime(grading.getDate()).getValueAsString())
				+ versions(grading.getCodes() == null ? List.of()
						: grading.getCodes().stream().filter(c -> c != null && !isBlank(c.getCode())).toList()));
		stage.setSummary(summary);
		stage.setType(new CodeableConcept().setText("Grading"));
	}

	/** A TNM coding: the form's system "UICC" (or none) becomes the UICC TNM URL of MII KDS Onkologie. */
	private static org.hl7.fhir.r4.model.Coding tnmCoding(Coding c) {
		org.hl7.fhir.r4.model.Coding coding = coding(c, TNM_SYSTEM);
		if (TNM_SYSTEM_FORM.equals(coding.getSystem())) {
			coding.setSystem(TNM_SYSTEM);
		}
		return withoutVersionIn(coding, TNM_SYSTEM);
	}

	/**
	 * Drops the version of a coding in {@code system}: the form's version of TNM and grading codes is the
	 * edition of the classification (e.g. TNM 8), not a version of the MII CodeSystem, and the validator
	 * rejects codings that name a CodeSystem version it does not know. The edition goes into the summary text
	 * instead (see {@link #versions}).
	 */
	private static org.hl7.fhir.r4.model.Coding withoutVersionIn(org.hl7.fhir.r4.model.Coding coding, String system) {
		if (system.equals(coding.getSystem())) {
			coding.setVersion(null);
		}
		return coding;
	}

	/** " (version 8)" for the distinct versions of {@code codes}, or "" when they have none. */
	private static String versions(List<Coding> codes) {
		String versions = codes.stream().map(Coding::getVersion).filter(v -> !isBlank(v)).map(String::strip).distinct()
			.collect(Collectors.joining(", "));
		return versions.isEmpty() ? "" : " (version " + versions + ")";
	}

	/** A FHIR Coding from an MV64e coding; {@code defaultSystem} when it has no system of its own. */
	private static org.hl7.fhir.r4.model.Coding coding(Coding c, String defaultSystem) {
		org.hl7.fhir.r4.model.Coding coding = new org.hl7.fhir.r4.model.Coding();
		String system = isBlank(c.getSystem()) ? defaultSystem : c.getSystem();
		if (!isBlank(system)) {
			coding.setSystem(system);
		}
		if (!isBlank(c.getVersion())) {
			coding.setVersion(c.getVersion());
		}
		coding.setCode(c.getCode().strip());
		if (!isBlank(c.getDisplay())) {
			coding.setDisplay(c.getDisplay());
		}
		return coding;
	}

	private static DateTimeType dateTime(Date date) {
		return new DateTimeType(date, TemporalPrecisionEnum.DAY);
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}
