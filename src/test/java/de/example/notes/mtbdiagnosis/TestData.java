package de.example.notes.mtbdiagnosis;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;

import dev.pcvolkmer.mv64e.model.Age;
import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.GenderCoding;
import dev.pcvolkmer.mv64e.model.HealthInsuranceTypeCoding;
import dev.pcvolkmer.mv64e.model.Patient;
import dev.pcvolkmer.mv64e.model.PatientAddress;
import dev.pcvolkmer.mv64e.model.PatientHealthInsurance;
import dev.pcvolkmer.mv64e.model.VitalStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGrading;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisStaging;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisType;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeHistoryInner;
import dev.pcvolkmer.mv64e.model.Reference;
import dev.pcvolkmer.mv64e.model.TumorGrading;
import dev.pcvolkmer.mv64e.model.TumorStaging;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;
import dev.pcvolkmer.mv64e.model.TumorStagingTnmClassification;

public final class TestData {

	public static final String ICD10_SYSTEM = "http://fhir.de/CodeSystem/bfarm/icd-10-gm";
	public static final String ICDO3_SYSTEM = "urn:oid:2.16.840.1.113883.6.43.1";

	private TestData() {
	}

	/** A calendar date as the MV64e model holds it (midnight, JVM default time zone). */
	public static Date date(int year, int month, int day) {
		return Date.from(LocalDate.of(year, month, day).atStartOfDay(ZoneId.systemDefault()).toInstant());
	}

	public static Coding coding(String code, String display, String system, String version) {
		return new Coding().code(code).display(display).system(system).version(version);
	}

	public static MtbDiagnosisTypeHistoryInner typeEntry(MtbDiagnosisTypeCoding.CodeEnum code, Date date) {
		return new MtbDiagnosisTypeHistoryInner().value(new MtbDiagnosisTypeCoding().code(code)).date(date);
	}

	/** An MV64e diagnosis with every field filled in. */
	public static MtbDiagnosis fullDiagnosis(String id) {
		MtbDiagnosis d = new MtbDiagnosis();
		d.setId(id);
		d.setPatient(new Reference().id("P-1").display("Patient One").system("urn:patients").type("Patient"));
		d.setRecordedOn(date(2026, 3, 1));
		d.setCode(coding("C34.1", "Bronchialkarzinom Oberlappen", ICD10_SYSTEM, "2026"));
		d.setTopography(coding("C34.1", "Oberlappen", ICDO3_SYSTEM, null));
		d.setType(new MtbDiagnosisType().history(new ArrayList<>(
				List.of(typeEntry(MtbDiagnosisTypeCoding.CodeEnum.MAIN, date(2026, 3, 1))))));
		d.setGermlineCodes(new LinkedHashSet<>(List.of(coding("Z80.1", null, ICD10_SYSTEM, null))));
		d.setGrading(new MtbDiagnosisGrading().history(new ArrayList<>(List.of(new TumorGrading().date(date(2026, 3, 2))
			.codes(new ArrayList<>(List.of(coding("G3", "poorly differentiated", "grading", null))))))));
		d.setStaging(new MtbDiagnosisStaging().history(new ArrayList<>(List.of(new TumorStaging().date(date(2026, 3, 3))
			.method(new TumorStagingMethodCoding().code(TumorStagingMethodCoding.CodeEnum.PATHOLOGIC))
			.tnmClassification(new TumorStagingTnmClassification().tumor(coding("T2", null, "UICC", null))
				.nodes(coding("N1", null, "UICC", null))
				.metastasis(coding("M0", null, "UICC", null)))
			.otherClassifications(new ArrayList<>(List.of(coding("IIB", "UICC stage", "UICC", "8"))))))));
		d.setHistology(new ArrayList<>(List.of(new Reference().id("H-1").display("Histology report").type("HistologyReport"))));
		d.setGuidelineTreatmentStatus(new MtbDiagnosisGuidelineTreatmentStatusCoding()
			.code(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum.EXHAUSTED));
		d.setNotes(new ArrayList<>(List.of("First note")));
		return d;
	}

	/** An MV64e patient with every field filled in. */
	public static Patient fullPatient(String id) {
		return new Patient().id(id)
			.gender(new GenderCoding().code(GenderCoding.CodeEnum.FEMALE))
			.birthDate(date(1960, 5, 17))
			.vitalStatus(new VitalStatusCoding().code(VitalStatusCoding.CodeEnum.ALIVE))
			.age(new Age().value(new BigDecimal("60")).unit(Age.UnitEnum.YEARS))
			.healthInsurance(new PatientHealthInsurance()
				.type(new HealthInsuranceTypeCoding().code(HealthInsuranceTypeCoding.CodeEnum.GKV))
				.reference(new Reference().id("101575519").display("AOK").type("HealthInsurance")))
			.address(new PatientAddress().municipalityCode("13003000"))
			.managingSite(coding("UKR", "Universitätsmedizin Rostock", "sites", null));
	}

	/** A patient with only the ID the diagnosis refers to. */
	public static Patient patientFor(MtbDiagnosis diagnosis) {
		return new Patient().id(diagnosis.getPatient().getId());
	}
}
