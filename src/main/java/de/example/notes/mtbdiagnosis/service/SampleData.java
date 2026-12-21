package de.example.notes.mtbdiagnosis.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.dto.episode.EpisodeForm;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartRow;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.NgsBerichtParts;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.mii.MiiDiagnoseTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitung;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungWert;
import de.example.notes.mtbdiagnosis.dto.mii.MiiTumorausbreitungZeitpunkt;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradTumorZns;
import de.example.notes.mtbdiagnosis.dto.mii.MiiWhoGradZnsWert;
import dev.pcvolkmer.mv64e.model.Age;
import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.GenderCoding;
import dev.pcvolkmer.mv64e.model.HealthInsuranceTypeCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGrading;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisGuidelineTreatmentStatusCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisStaging;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisType;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeCoding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosisTypeHistoryInner;
import dev.pcvolkmer.mv64e.model.Patient;
import dev.pcvolkmer.mv64e.model.PatientAddress;
import dev.pcvolkmer.mv64e.model.PatientHealthInsurance;
import dev.pcvolkmer.mv64e.model.Reference;
import dev.pcvolkmer.mv64e.model.TumorGrading;
import dev.pcvolkmer.mv64e.model.TumorStaging;
import dev.pcvolkmer.mv64e.model.TumorStagingMethodCoding;
import dev.pcvolkmer.mv64e.model.TumorStagingTnmClassification;
import dev.pcvolkmer.mv64e.model.VitalStatusCoding;

/**
 * A few realistic, fictitious MTB cases (MTB-119), stored at application start when
 * {@code mtb.sample-data.enabled} is true (the default). A case is skipped when its patient
 * ({@value #ID_PREFIX}...) already has a diagnosis, so restarts and edited samples are left alone, and deleting a
 * sample diagnosis brings it back at the next start.
 *
 * <p>MTB-122: each sample case belongs to an episode of care; an episode that is still empty (no Anmeldedatum, no
 * entries) gets the example data of {@link SampleEpisodes}. Runs after {@link EpisodeLinking}.
 *
 * <p>The codes follow what the forms suggest and the MII FHIR validator accepts (decision 0012): ICD-10-GM 2026
 * with version, ICD-O-3 topography version 2019, UICC TNM (edition 8) and the MII grading codes. Displays are the
 * official ones of ICD-10-GM 2026 and ICD-O-3 (the validator checks them).
 */
@Component
@Order(1)
public class SampleData implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(SampleData.class);

	static final String ID_PREFIX = "SAMPLE-";

	private static final String ICD10_GM = "http://fhir.de/CodeSystem/bfarm/icd-10-gm";

	private static final String ICD_O_3 = "urn:oid:2.16.840.1.113883.6.43.1";

	private static final String UICC = "UICC";

	private static final String TNM_EDITION = "8";

	private final MtbDiagnosisService service;

	private final EpisodeService episodes;

	private final NgsBerichtService ngsBerichte;

	private final boolean enabled;

	public SampleData(MtbDiagnosisService service, EpisodeService episodes, NgsBerichtService ngsBerichte,
			@Value("${mtb.sample-data.enabled:true}") boolean enabled) {
		this.service = service;
		this.episodes = episodes;
		this.ngsBerichte = ngsBerichte;
		this.enabled = enabled;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (enabled) {
			int created = loadMissing();
			if (created > 0) {
				log.info("Stored {} sample case(s) ({}...)", created, ID_PREFIX);
			}
			int filled = loadMissingEpisodeData();
			if (filled > 0) {
				log.info("Stored example episode data for {} sample case(s)", filled);
			}
			int upgraded = upgradeExportedExampleParts();
			if (upgraded > 0) {
				log.info("Replaced {} outdated sample entry list(s) (Einwilligung, ECOG, Probe) with valid examples", upgraded);
			}
			int completed = completeNgsBerichte();
			if (completed > 0) {
				log.info("Added example values to {} sample NGS-Bericht(e)", completed);
			}
		}
	}

	/** Stores every sample case whose patient has no diagnosis yet; returns how many were stored. */
	public int loadMissing() {
		int created = 0;
		for (SampleCase c : cases()) {
			if (!service.hasDiagnosis(c.patient().getId())) {
				service.create(c.patient(), c.diagnosis(), c.tumorausbreitung(), c.whoGradZns());
				created++;
			}
		}
		return created;
	}

	/**
	 * MTB-122: fills the episode of every sample patient that has a diagnosis and an empty episode with the example
	 * data of {@link SampleEpisodes}; returns how many episodes were filled. Edited episodes are left alone.
	 */
	public int loadMissingEpisodeData() {
		int filled = 0;
		for (Map.Entry<String, SampleEpisodes.SampleEpisode> sample : SampleEpisodes.byPatientId().entrySet()) {
			if (!service.hasDiagnosis(sample.getKey())) {
				continue;
			}
			Long episode = episodes.episodeOfPatient(sample.getKey());
			if (episodes.isEmpty(episode)) {
				episodes.update(episode,
						new EpisodeForm(sample.getKey(), sample.getValue().anmeldedatum()));
				sample.getValue().parts().forEach((type, rows) -> episodes.saveParts(episode, type, rows));
				List<NgsBerichtParts> stored = ngsBerichte.getAll(episode);
				for (int i = 0; i < stored.size(); i++) {
					Long bericht = stored.get(i).pk();
					sample.getValue().ngsParts().get(i)
						.forEach((type, rows) -> ngsBerichte.saveParts(episode, bericht, type, rows));
				}
				filled++;
			}
		}
		return filled;
	}

	/**
	 * MTB-125: Einwilligung, ECOG and Probe are exported to FHIR and must fit their profiles. In the episode of a
	 * sample patient, a list of such entries with an entry that does not pass the form's checks (the MTB-122 examples:
	 * status "active", ECOG without score, Tumorzellgehalt as fraction) is replaced by the current examples. Lists
	 * whose entries all pass are left alone; other patients are never touched. Returns how many lists were replaced.
	 */
	public int upgradeExportedExampleParts() {
		int replaced = 0;
		for (Map.Entry<String, SampleEpisodes.SampleEpisode> sample : SampleEpisodes.byPatientId().entrySet()) {
			if (!service.hasDiagnosis(sample.getKey())) {
				continue;
			}
			Long episode = episodes.episodeOfPatient(sample.getKey());
			for (EpisodePartType type : EpisodePartType.values()) {
				if (!type.isExported()) {
					continue;
				}
				List<EpisodePartRow> stored = episodes.getParts(episode, type);
				boolean outdated = stored.stream().anyMatch(row -> !PartValues.isComplete(type, row.getValues()));
				if (outdated) {
					episodes.saveParts(episode, type, sample.getValue().parts().getOrDefault(type, List.of()));
					replaced++;
				}
			}
		}
		return replaced;
	}

	/**
	 * MTB-130/MTB-131: gives the NGS-Berichte of sample patients stored by an earlier version (without, or with only
	 * simple texts) the missing example values. Only an NGS-Bericht that still is the example is completed: same
	 * Erstellungsdatum and no value that differs from it, in its own fields and in its structured parts; edited ones
	 * and other patients are left alone. Returns how many NGS-Berichte were completed.
	 */
	public int completeNgsBerichte() {
		int completed = 0;
		for (Map.Entry<String, SampleEpisodes.SampleEpisode> sample : SampleEpisodes.byPatientId().entrySet()) {
			if (!service.hasDiagnosis(sample.getKey())) {
				continue;
			}
			Long episode = episodes.episodeOfPatient(sample.getKey());
			List<EpisodePartRow> examples = sample.getValue().parts().getOrDefault(EpisodePartType.NGS_BERICHT, List.of());
			List<EpisodePartRow> rows = episodes.getParts(episode, EpisodePartType.NGS_BERICHT);
			for (NgsBerichtParts stored : ngsBerichte.getAll(episode)) {
				EpisodePartRow row = rows.stream().filter(r -> stored.pk().equals(r.getPk())).findFirst().orElseThrow();
				for (int i = 0; i < examples.size(); i++) {
					Map<NgsPartType, List<EpisodePartRow>> parts = sample.getValue().ngsParts().get(i);
					Map<String, String> example = examples.get(i).getValues();
					if (example.get("erstellungsdatum").equals(row.getValues().get("erstellungsdatum"))
							&& isPartOf(row, examples.get(i)) && isPartOf(stored.parts(), parts)) {
						if (complete(episode, stored, parts, row, examples.get(i), rows)) {
							completed++;
						}
						break;
					}
				}
			}
		}
		return completed;
	}

	/** Stores the missing example values of one NGS-Bericht; returns whether there were any. */
	private boolean complete(Long episode, NgsBerichtParts stored, Map<NgsPartType, List<EpisodePartRow>> parts,
			EpisodePartRow row, EpisodePartRow example, List<EpisodePartRow> rows) {
		boolean changed = false;
		if (!isPartOf(example, row)) {
			row.setValues(new LinkedHashMap<>(example.getValues()));
			episodes.saveParts(episode, EpisodePartType.NGS_BERICHT, rows);
			changed = true;
		}
		for (Map.Entry<NgsPartType, List<EpisodePartRow>> part : parts.entrySet()) {
			List<EpisodePartRow> storedRows = stored.parts().get(part.getKey());
			if (storedRows.isEmpty() || !isPartOf(part.getValue().get(0), storedRows.get(0))) {
				ngsBerichte.saveParts(episode, stored.pk(), part.getKey(), part.getValue());
				changed = true;
			}
		}
		return changed;
	}

	/** Whether every stored structured entry only holds values of the example. */
	private static boolean isPartOf(Map<NgsPartType, List<EpisodePartRow>> stored,
			Map<NgsPartType, List<EpisodePartRow>> example) {
		return stored.entrySet().stream().allMatch(part -> {
			List<EpisodePartRow> rows = part.getValue();
			List<EpisodePartRow> exampleRows = example.getOrDefault(part.getKey(), List.of());
			return rows.isEmpty() || rows.size() == 1 && !exampleRows.isEmpty() && isPartOf(rows.get(0), exampleRows.get(0));
		});
	}

	/** Whether every value of {@code row} is the same in {@code other}. */
	private static boolean isPartOf(EpisodePartRow row, EpisodePartRow other) {
		return row.getValues()
			.entrySet()
			.stream()
			.filter(field -> field.getValue() != null && !field.getValue().isBlank())
			.allMatch(field -> field.getValue().equals(other.getValues().get(field.getKey())));
	}

	/** The sample cases, built fresh on every call (the DTOs are mutable). */
	static List<SampleCase> cases() {
		return List.of(glioblastoma(), lungCancer(), colorectalCancer(), breastCancer());
	}

	record SampleCase(Patient patient, MtbDiagnosis diagnosis, MiiDiagnoseTumorausbreitung tumorausbreitung,
			MiiWhoGradTumorZns whoGradZns) {
	}

	/** Glioblastoma, IDH wild type, frontal lobe; WHO grade 4; recurrence presented at the MTB. */
	private static SampleCase glioblastoma() {
		Patient patient = patient("SAMPLE-GBM-01", GenderCoding.CodeEnum.MALE, LocalDate.of(1968, 9, 14), 57,
				HealthInsuranceTypeCoding.CodeEnum.GKV, "109519005", "AOK Nordost", "13003000");
		MtbDiagnosis d = diagnosis(patient, LocalDate.of(2025, 11, 4),
				code("C71.1", "Bösartige Neubildung: Frontallappen", ICD10_GM, "2026"),
				code("C71.1", "Frontallappen", ICD_O_3, "2019"));
		d.setType(types(type(MtbDiagnosisTypeCoding.CodeEnum.MAIN, LocalDate.of(2025, 11, 4))));
		d.setGrading(grading(grade(LocalDate.of(2025, 11, 12), "4")));
		d.setHistology(histology("HIST-2025-11873"));
		d.setGuidelineTreatmentStatus(guideline(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum.EXHAUSTED));
		d.setNotes(notes("Glioblastom, IDH-Wildtyp, MGMT-Promotor unmethyliert. Resektion und Radiochemotherapie nach Stupp.",
				"Rezidiv 09/2026, Vorstellung im MTB zur Therapieempfehlung."));
		return new SampleCase(patient, d,
				new MiiDiagnoseTumorausbreitung(
						ausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, LocalDate.of(2025, 11, 4),
								MiiTumorausbreitungWert.LOCAL_TUMOR_SPREAD),
						ausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD, LocalDate.of(2026, 10, 8),
								MiiTumorausbreitungWert.LOCAL_TUMOR_SPREAD)),
				new MiiWhoGradTumorZns(MiiWhoGradZnsWert.GRADE_IV));
	}

	/** Non-small cell lung cancer (adenocarcinoma), upper lobe; metastasised at the MTB. */
	private static SampleCase lungCancer() {
		Patient patient = patient("SAMPLE-NSCLC-01", GenderCoding.CodeEnum.FEMALE, LocalDate.of(1959, 2, 3), 67,
				HealthInsuranceTypeCoding.CodeEnum.GKV, "101575519", "Techniker Krankenkasse", "13004000");
		MtbDiagnosis d = diagnosis(patient, LocalDate.of(2025, 6, 17),
				code("C34.1", "Bösartige Neubildung: Oberlappen (-Bronchus)", ICD10_GM, "2026"),
				code("C34.1", "Lungenoberlappen", ICD_O_3, "2019"));
		d.setType(types(type(MtbDiagnosisTypeCoding.CodeEnum.MAIN, LocalDate.of(2025, 6, 17))));
		d.setStaging(staging(stage(LocalDate.of(2025, 6, 30), TumorStagingMethodCoding.CodeEnum.CLINICAL, "T2a", "N2", "M0"),
				stage(LocalDate.of(2026, 8, 12), TumorStagingMethodCoding.CodeEnum.CLINICAL, "T2a", "N2", "M1b")));
		d.setGrading(grading(grade(LocalDate.of(2025, 6, 24), "3")));
		d.setHistology(histology("HIST-2025-05211", "MOL-2026-00342"));
		d.setGuidelineTreatmentStatus(guideline(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum.EXHAUSTED));
		d.setNotes(notes("Adenokarzinom, PD-L1 TPS 5 %. Progress unter Chemoimmuntherapie, ossäre Metastase.",
				"NGS-Panel: KRAS G12C."));
		return new SampleCase(patient, d,
				new MiiDiagnoseTumorausbreitung(
						ausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, LocalDate.of(2025, 6, 30),
								MiiTumorausbreitungWert.LOCAL_TUMOR_SPREAD),
						ausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD, LocalDate.of(2026, 8, 27),
								MiiTumorausbreitungWert.METASTASES)),
				new MiiWhoGradTumorZns());
	}

	/** Sigmoid colon carcinoma, metastasised to the liver at diagnosis; family history of colorectal cancer. */
	private static SampleCase colorectalCancer() {
		Patient patient = patient("SAMPLE-CRC-01", GenderCoding.CodeEnum.MALE, LocalDate.of(1974, 12, 1), 52,
				HealthInsuranceTypeCoding.CodeEnum.PKV, null, null, "13075039");
		MtbDiagnosis d = diagnosis(patient, LocalDate.of(2026, 1, 20),
				code("C18.7", "Bösartige Neubildung: Colon sigmoideum", ICD10_GM, "2026"),
				code("C18.7", "Colon sigmoideum", ICD_O_3, "2019"));
		d.setType(types(type(MtbDiagnosisTypeCoding.CodeEnum.MAIN, LocalDate.of(2026, 1, 20))));
		d.setStaging(staging(stage(LocalDate.of(2026, 2, 3), TumorStagingMethodCoding.CodeEnum.PATHOLOGIC, "T3", "N1b", "M1a")));
		d.setGrading(grading(grade(LocalDate.of(2026, 2, 3), "2")));
		d.setGermlineCodes(new LinkedHashSet<>(List.of(code("Z80.0", "Bösartige Neubildung der Verdauungsorgane in der Familienanamnese", ICD10_GM, "2026"))));
		d.setHistology(histology("HIST-2026-00788"));
		d.setGuidelineTreatmentStatus(guideline(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum.NON_EXHAUSTED));
		d.setNotes(notes("Adenokarzinom, RAS/BRAF-Wildtyp, MSS. Synchrone Lebermetastasen."));
		return new SampleCase(patient, d,
				new MiiDiagnoseTumorausbreitung(
						ausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, LocalDate.of(2026, 2, 3),
								MiiTumorausbreitungWert.METASTASES),
						new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD)),
				new MiiWhoGradTumorZns());
	}

	/** Breast cancer, upper outer quadrant, BRCA1 carrier; the patient has died. */
	private static SampleCase breastCancer() {
		Patient patient = patient("SAMPLE-BC-01", GenderCoding.CodeEnum.FEMALE, LocalDate.of(1981, 4, 27), 45,
				HealthInsuranceTypeCoding.CodeEnum.GKV, "109519005", "AOK Nordost", "13074087");
		patient.setVitalStatus(new VitalStatusCoding().code(VitalStatusCoding.CodeEnum.DECEASED));
		patient.setDateOfDeath(date(LocalDate.of(2026, 11, 30)));
		MtbDiagnosis d = diagnosis(patient, LocalDate.of(2024, 3, 8),
				code("C50.4", "Bösartige Neubildung: Oberer äußerer Quadrant der Brustdrüse", ICD10_GM, "2026"),
				code("C50.4", "Oberer äußerer Quadrant der Brust", ICD_O_3, "2019"));
		d.setType(types(type(MtbDiagnosisTypeCoding.CodeEnum.MAIN, LocalDate.of(2024, 3, 8))));
		d.setStaging(staging(stage(LocalDate.of(2024, 4, 2), TumorStagingMethodCoding.CodeEnum.PATHOLOGIC, "T2", "N1a", "M0"),
				stage(LocalDate.of(2026, 2, 19), TumorStagingMethodCoding.CodeEnum.CLINICAL, "T2", "N1a", "M1")));
		d.setGrading(grading(grade(LocalDate.of(2024, 4, 2), "3")));
		d.setGermlineCodes(new LinkedHashSet<>(List.of(code("Z80.3", "Bösartige Neubildung der Brustdrüse [Mamma] in der Familienanamnese", ICD10_GM, "2026"))));
		d.setHistology(histology("HIST-2024-02215"));
		d.setGuidelineTreatmentStatus(guideline(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum.EXHAUSTED));
		d.setNotes(notes("Triple-negatives Mammakarzinom, BRCA1-Keimbahnmutation.", "Hepatische und ossäre Metastasierung 02/2026."));
		return new SampleCase(patient, d,
				new MiiDiagnoseTumorausbreitung(
						ausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE, LocalDate.of(2024, 4, 2),
								MiiTumorausbreitungWert.LOCAL_TUMOR_SPREAD),
						ausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD, LocalDate.of(2026, 3, 5),
								MiiTumorausbreitungWert.METASTASES)),
				new MiiWhoGradTumorZns());
	}

	private static Patient patient(String id, GenderCoding.CodeEnum gender, LocalDate birthDate, int age,
			HealthInsuranceTypeCoding.CodeEnum insuranceType, String insuranceIk, String insuranceName,
			String municipalityCode) {
		PatientHealthInsurance insurance = new PatientHealthInsurance()
			.type(new HealthInsuranceTypeCoding().code(insuranceType));
		if (insuranceIk != null) {
			insurance.setReference(new Reference().id(insuranceIk).display(insuranceName).type("HealthInsurance"));
		}
		return new Patient().id(id)
			.gender(new GenderCoding().code(gender))
			.birthDate(date(birthDate))
			.vitalStatus(new VitalStatusCoding().code(VitalStatusCoding.CodeEnum.ALIVE))
			.age(new Age().value(BigDecimal.valueOf(age)).unit(Age.UnitEnum.YEARS))
			.healthInsurance(insurance)
			.address(new PatientAddress().municipalityCode(municipalityCode))
			.managingSite(code("UMR", "Universitätsmedizin Rostock", null, null));
	}

	private static MtbDiagnosis diagnosis(Patient patient, LocalDate recordedOn, Coding code, Coding topography) {
		MtbDiagnosis d = new MtbDiagnosis();
		d.setPatient(new Reference().id(patient.getId()).type("Patient"));
		d.setRecordedOn(date(recordedOn));
		d.setCode(code);
		d.setTopography(topography);
		return d;
	}

	private static Coding code(String code, String display, String system, String version) {
		return new Coding().code(code).display(display).system(system).version(version);
	}

	private static MtbDiagnosisType types(MtbDiagnosisTypeHistoryInner... entries) {
		return new MtbDiagnosisType().history(new ArrayList<>(List.of(entries)));
	}

	private static MtbDiagnosisTypeHistoryInner type(MtbDiagnosisTypeCoding.CodeEnum code, LocalDate date) {
		return new MtbDiagnosisTypeHistoryInner().value(new MtbDiagnosisTypeCoding().code(code)).date(date(date));
	}

	private static MtbDiagnosisGrading grading(TumorGrading... entries) {
		return new MtbDiagnosisGrading().history(new ArrayList<>(List.of(entries)));
	}

	/** A grading with an MII grading code (system left empty, as the form does). */
	private static TumorGrading grade(LocalDate date, String code) {
		return new TumorGrading().date(date(date)).codes(new ArrayList<>(List.of(code(code, null, null, null))));
	}

	private static MtbDiagnosisStaging staging(TumorStaging... entries) {
		return new MtbDiagnosisStaging().history(new ArrayList<>(List.of(entries)));
	}

	private static TumorStaging stage(LocalDate date, TumorStagingMethodCoding.CodeEnum method, String t, String n, String m) {
		return new TumorStaging().date(date(date))
			.method(new TumorStagingMethodCoding().code(method))
			.tnmClassification(new TumorStagingTnmClassification().tumor(code(t, null, UICC, TNM_EDITION))
				.nodes(code(n, null, UICC, TNM_EDITION))
				.metastasis(code(m, null, UICC, TNM_EDITION)));
	}

	private static List<Reference> histology(String... reportIds) {
		List<Reference> references = new ArrayList<>();
		for (String id : reportIds) {
			references.add(new Reference().id(id).display("Befund " + id).type("HistologyReport"));
		}
		return references;
	}

	private static MtbDiagnosisGuidelineTreatmentStatusCoding guideline(
			MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum code) {
		return new MtbDiagnosisGuidelineTreatmentStatusCoding().code(code);
	}

	private static List<String> notes(String... notes) {
		return new ArrayList<>(List.of(notes));
	}

	private static MiiTumorausbreitung ausbreitung(MiiTumorausbreitungZeitpunkt zeitpunkt, LocalDate datum,
			MiiTumorausbreitungWert wert) {
		return new MiiTumorausbreitung(zeitpunkt, datum, wert);
	}

	/** A calendar date as the MV64e model holds it (midnight, JVM default time zone; decision 0004). */
	private static Date date(LocalDate date) {
		return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
	}
}
