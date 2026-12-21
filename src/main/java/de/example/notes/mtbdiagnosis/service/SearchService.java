package de.example.notes.mtbdiagnosis.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.example.notes.mtbdiagnosis.domain.CodedValue;
import de.example.notes.mtbdiagnosis.domain.CodingValue;
import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.domain.MtbPatient;
import de.example.notes.mtbdiagnosis.domain.ReferenceValue;
import de.example.notes.mtbdiagnosis.domain.StagingEntry;
import de.example.notes.mtbdiagnosis.domain.TumorausbreitungValue;
import de.example.notes.mtbdiagnosis.domain.tumorboard.EpisodeOfCare;
import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.dto.episode.EpisodePartType;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.episode.PartField;
import de.example.notes.mtbdiagnosis.dto.episode.PartOption;
import de.example.notes.mtbdiagnosis.dto.search.SearchField;
import de.example.notes.mtbdiagnosis.dto.search.SearchHit;
import de.example.notes.mtbdiagnosis.dto.search.SearchResult;
import de.example.notes.mtbdiagnosis.repository.EpisodeOfCareRepository;
import de.example.notes.mtbdiagnosis.repository.MtbDiagnosisRepository;
import de.example.notes.mtbdiagnosis.repository.MtbPatientRepository;

/**
 * MTB-123: search for a value in every stored field of patients, their episodes of care, the episodes' first-degree
 * parts and the diagnoses. One field can be picked from {@link #fields()} (the search page's dropdown), or all fields
 * are searched. A value matches when it contains the search text, ignoring case; dates match as {@code dd.MM.yyyy}
 * and as {@code yyyy-MM-dd}. Coded values match by code and by label when a word of them starts with the search text
 * (so "male" does not find "Female"). The data is searched in memory, which suits the size
 * of this application's database.
 */
@Service
@Transactional(readOnly = true)
public class SearchService {

	/** At most this many hits are returned. */
	public static final int LIMIT = 500;

	private static final DateTimeFormatter GERMAN_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

	/** A shown value, the text it is matched against, and whether only word starts match (coded values). */
	record Value(String shown, String matchText, boolean wordStart) {

		Value(String shown, String matchText) {
			this(shown, matchText, false);
		}

		boolean matches(String needle) {
			String text = matchText.toLowerCase(Locale.ROOT);
			if (!wordStart || needle.isEmpty()) {
				return text.contains(needle);
			}
			for (String word : text.split("[\\s()]+")) {
				if (word.startsWith(needle)) {
					return true;
				}
			}
			return text.startsWith(needle);
		}
	}

	private record Field<T>(SearchField meta, Function<T, List<Value>> values) {
	}

	private static final String PATIENT = "Patient";

	private static final String EPISODE = "Molekulares Tumorboard";

	private static final String DIAGNOSIS = "Diagnosis";

	private final List<Field<MtbPatient>> patientFields = List.of(
			field("patient.id", PATIENT, "Patient ID", p -> text(p.getPatientId())),
			field("patient.gender", PATIENT, "Sex", p -> coded(p.getGender())),
			field("patient.birthDate", PATIENT, "Date of birth", p -> date(p.getBirthDate())),
			field("patient.dateOfDeath", PATIENT, "Date of death", p -> date(p.getDateOfDeath())),
			field("patient.vitalStatus", PATIENT, "Vital status", p -> coded(p.getVitalStatus())),
			field("patient.age", PATIENT, "Age",
					p -> p.getAgeValue() == null ? List.of()
							: text(p.getAgeValue().stripTrailingZeros().toPlainString()
									+ (p.getAgeUnit() == null ? "" : " " + p.getAgeUnit().getLabel()))),
			field("patient.healthInsuranceType", PATIENT, "Health insurance type",
					p -> coded(p.getHealthInsuranceType())),
			field("patient.healthInsuranceId", PATIENT, "Health insurance ID (IK)",
					p -> reference(p.getHealthInsurance())),
			field("patient.municipalityCode", PATIENT, "Municipality code (AGS)", p -> text(p.getMunicipalityCode())),
			field("patient.managingSite", PATIENT, "Managing site", p -> coding(p.getManagingSite())));

	private final List<Field<EpisodeOfCare>> episodeFields = List.of(
			field("episode.anmeldedatum", EPISODE, "Anmeldedatum", e -> date(e.getAnmeldedatum())));

	private final List<Field<MtbDiagnosis>> diagnosisFields = List.of(
			field("diagnosis.id", DIAGNOSIS, "Diagnosis ID", d -> text(d.getDiagnosisId())),
			field("diagnosis.recordedOn", DIAGNOSIS, "Recorded on", d -> date(d.getRecordedOn())),
			field("diagnosis.code", DIAGNOSIS, "Diagnosis code (ICD-10)", d -> coding(d.getCode())),
			field("diagnosis.codeVersion", DIAGNOSIS, "ICD-10 version",
					d -> d.getCode() == null ? List.of() : text(d.getCode().getVersion())),
			field("diagnosis.topography", DIAGNOSIS, "Topography (ICD-O-3-T)", d -> coding(d.getTopography())),
			field("diagnosis.type", DIAGNOSIS, "Diagnosis type",
					d -> each(d.getTypeHistory(), t -> coded(t.getValue()))),
			field("diagnosis.typeDate", DIAGNOSIS, "Diagnosis type date",
					d -> each(d.getTypeHistory(), t -> date(t.getDate()))),
			field("diagnosis.gradingDate", DIAGNOSIS, "Grading date",
					d -> each(d.getGradingHistory(), g -> date(g.getDate()))),
			field("diagnosis.grading", DIAGNOSIS, "Grading code",
					d -> each(d.getGradingHistory(), g -> each(g.getCodes(), SearchService::coding))),
			field("diagnosis.stagingDate", DIAGNOSIS, "Staging date",
					d -> each(d.getStagingHistory(), s -> date(s.getDate()))),
			field("diagnosis.stagingMethod", DIAGNOSIS, "Staging method",
					d -> each(d.getStagingHistory(), s -> coded(s.getMethod()))),
			field("diagnosis.stagingT", DIAGNOSIS, "Stage: TNM T", d -> staging(d, StagingEntry::getTnmTumor)),
			field("diagnosis.stagingN", DIAGNOSIS, "Stage: TNM N", d -> staging(d, StagingEntry::getTnmNodes)),
			field("diagnosis.stagingM", DIAGNOSIS, "Stage: TNM M", d -> staging(d, StagingEntry::getTnmMetastasis)),
			field("diagnosis.stagingOther", DIAGNOSIS, "Stage: other classification",
					d -> each(d.getStagingHistory(), s -> each(s.getOtherClassifications(), SearchService::coding))),
			field("diagnosis.guidelineTreatmentStatus", DIAGNOSIS, "Guideline treatment status",
					d -> coded(d.getGuidelineTreatmentStatus())),
			field("diagnosis.tumorausbreitungErstdiagnose", DIAGNOSIS, "Tumorausbreitung Erstdiagnose",
					d -> tumorausbreitung(d.getTumorausbreitungErstdiagnose())),
			field("diagnosis.tumorausbreitungMtb", DIAGNOSIS, "Tumorausbreitung MTB",
					d -> tumorausbreitung(d.getTumorausbreitungMtb())),
			field("diagnosis.whoGradZns", DIAGNOSIS, "WHO grade ZNS", d -> text(d.getWhoGradZnsSnomed())),
			field("diagnosis.germline", DIAGNOSIS, "Germline code",
					d -> each(d.getGermlineCodes(), SearchService::coding)),
			field("diagnosis.histology", DIAGNOSIS, "Histology", d -> each(d.getHistology(), SearchService::reference)),
			field("diagnosis.notes", DIAGNOSIS, "Notes", d -> each(d.getNotes(), SearchService::text)));

	private final MtbPatientRepository patients;

	private final EpisodeOfCareRepository episodes;

	private final MtbDiagnosisRepository diagnoses;

	public SearchService(MtbPatientRepository patients, EpisodeOfCareRepository episodes,
			MtbDiagnosisRepository diagnoses) {
		this.patients = patients;
		this.episodes = episodes;
		this.diagnoses = diagnoses;
	}

	/** Every searchable field, grouped: Patient, Episode, the episode's parts (model order), Diagnosis. */
	public List<SearchField> fields() {
		List<SearchField> fields = new ArrayList<>();
		patientFields.forEach(f -> fields.add(f.meta()));
		episodeFields.forEach(f -> fields.add(f.meta()));
		diagnosisFields.forEach(f -> fields.add(f.meta()));
		for (EpisodePartType type : EpisodePartType.values()) {
			for (PartField field : type.getFields()) {
				fields.add(partField(type, field));
			}
			if (type == EpisodePartType.NGS_BERICHT) {
				for (NgsPartType ngsType : NgsPartType.values()) {
					ngsType.getFields().forEach(field -> fields.add(ngsField(ngsType, field)));
				}
			}
		}
		return fields;
	}

	/** Whether {@code key} names a searchable field. */
	public boolean isField(String key) {
		return fields().stream().anyMatch(f -> f.key().equals(key));
	}

	/**
	 * The values that contain {@code query} (ignoring case), in field {@code fieldKey} or, when it is null or blank,
	 * in every field. A blank query with a field lists every stored value of that field. Order: patient by ID, then
	 * patient, episodes and their parts, diagnoses.
	 */
	public SearchResult search(String fieldKey, String query) {
		String field = fieldKey == null || fieldKey.isBlank() ? null : fieldKey;
		String needle = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
		List<SearchHit> hits = new ArrayList<>();
		for (MtbPatient patient : patients.findAllByOrderByPatientIdAsc()) {
			Hits found = new Hits(patient, field, needle, hits);
			found.check(patientFields, patient, PATIENT, "/patients/" + patient.getPk());
			for (EpisodeOfCare episode : episodes.findByPatient_PatientIdOrderByPkAsc(patient.getPatientId())) {
				String name = episodeName(episode);
				found.check(episodeFields, episode, name, "/episodes/" + episode.getPk());
				for (EpisodePartType type : EpisodePartType.values()) {
					List<?> parts = EpisodeService.parts(episode, type);
					for (int i = 0; i < parts.size(); i++) {
						var bean = PropertyAccessorFactory.forBeanPropertyAccess(parts.get(i));
						String location = name + " › " + type.getLabel() + " " + (i + 1);
						String link = "/episodes/" + episode.getPk() + "/parts/" + type.getSlug();
						for (PartField partField : type.getFields()) {
							Object value = bean.getPropertyValue(partField.key());
							found.add(partField(type, partField), location, link, partValue(value));
						}
						if (parts.get(i) instanceof NgsBericht bericht) {
							found.checkNgsParts(bericht, location, link);
						}
					}
				}
			}
			for (MtbDiagnosis diagnosis : diagnoses.findByPatient_IdOrderByPkAsc(patient.getPatientId())) {
				String name = "Diagnosis " + (diagnosis.getCode() != null && diagnosis.getCode().getCode() != null
						? diagnosis.getCode().getCode() : diagnosis.getDiagnosisId());
				found.check(diagnosisFields, diagnosis, name, "/mtb-diagnoses/" + diagnosis.getPk());
			}
			if (hits.size() > LIMIT) {
				break;
			}
		}
		boolean truncated = hits.size() > LIMIT;
		return new SearchResult(truncated ? List.copyOf(hits.subList(0, LIMIT)) : hits, truncated, LIMIT);
	}

	/** Collects the hits of one patient. */
	private static final class Hits {

		private final MtbPatient patient;

		private final String field;

		private final String needle;

		private final List<SearchHit> hits;

		Hits(MtbPatient patient, String field, String needle, List<SearchHit> hits) {
			this.patient = patient;
			this.field = field;
			this.needle = needle;
			this.hits = hits;
		}

		<T> void check(List<Field<T>> fields, T entity, String location, String link) {
			for (Field<T> f : fields) {
				if (field == null || field.equals(f.meta().key())) {
					add(f.meta(), location, link, f.values().apply(entity));
				}
			}
		}

		/** MTB-131: the structured parts of an NGS-Bericht; the link leads to the part's section. */
		void checkNgsParts(NgsBericht bericht, String location, String link) {
			for (NgsPartType type : NgsPartType.values()) {
				for (Object part : NgsBerichtService.parts(bericht, type)) {
					var bean = PropertyAccessorFactory.forBeanPropertyAccess(part);
					for (PartField partField : type.getFields()) {
						add(ngsField(type, partField), location + " › " + type.getLabel(), link + "#ngs-" + bericht.getPk() + "-"
								+ type.getSlug(), ngsValue(partField, bean.getPropertyValue(partField.key())));
					}
				}
			}
		}

		void add(SearchField meta, String location, String link, List<Value> values) {
			if (field != null && !field.equals(meta.key())) {
				return;
			}
			for (Value value : values) {
				if (value.matches(needle)) {
					hits.add(new SearchHit(patient.getPk(), patient.getPatientId(), location, link,
							(PATIENT.equals(meta.group()) || EPISODE.equals(meta.group()) || DIAGNOSIS.equals(meta.group())
									? "" : meta.group() + ": ") + meta.label(),
							value.shown()));
				}
			}
		}
	}

	private static SearchField partField(EpisodePartType type, PartField field) {
		return new SearchField(type.getSlug() + "." + field.key(), type.getLabel(), field.label());
	}

	private static SearchField ngsField(NgsPartType type, PartField field) {
		return new SearchField(EpisodePartType.NGS_BERICHT.getSlug() + "." + type.getSlug() + "." + field.key(),
				EpisodePartType.NGS_BERICHT.getLabel(), type.getLabel() + ": " + field.label());
	}

	/** A dropdown choice is shown and found by its label, which contains the code; other values as stored. */
	private static List<Value> ngsValue(PartField field, Object value) {
		String text = PartValues.format(value);
		return text == null ? List.of() : text(field.option(text).map(PartOption::label).orElse(text));
	}

	private static List<Value> partValue(Object value) {
		if (value instanceof LocalDate date) {
			return date(date);
		}
		return text(PartValues.format(value));
	}

	private static String episodeName(EpisodeOfCare episode) {
		return "Molekulares Tumorboard " + (episode.getAnmeldedatum() == null ? "#" + episode.getPk()
				: GERMAN_DATE.format(episode.getAnmeldedatum()));
	}

	private static <T> Field<T> field(String key, String group, String label, Function<T, List<Value>> values) {
		return new Field<>(new SearchField(key, group, label), values);
	}

	private static List<Value> text(String text) {
		return text == null || text.isBlank() ? List.of() : List.of(new Value(text, text));
	}

	private static List<Value> date(LocalDate date) {
		if (date == null) {
			return List.of();
		}
		String shown = GERMAN_DATE.format(date);
		return List.of(new Value(shown, shown + " " + date));
	}

	private static List<Value> coded(CodedValue value) {
		return value == null ? List.of()
				: List.of(new Value(value.getLabel() + " (" + value.getCode() + ")", value.getLabel() + " " + value.getCode(),
						true));
	}

	private static List<Value> coding(CodingValue coding) {
		if (coding == null || coding.getCode() == null && coding.getDisplay() == null) {
			return List.of();
		}
		String shown = Stream.of(coding.getCode(), coding.getDisplay()).filter(Objects::nonNull)
			.reduce((a, b) -> a + " – " + b).orElse("");
		return List.of(new Value(shown, shown));
	}

	private static List<Value> reference(ReferenceValue reference) {
		if (reference == null || reference.getId() == null && reference.getDisplay() == null) {
			return List.of();
		}
		String shown = Stream.of(reference.getId(), reference.getDisplay()).filter(Objects::nonNull)
			.reduce((a, b) -> a + " – " + b).orElse("");
		return List.of(new Value(shown, shown));
	}

	private static List<Value> tumorausbreitung(TumorausbreitungValue value) {
		if (value == null) {
			return List.of();
		}
		List<Value> values = new ArrayList<>(text(value.getWertSnomed()));
		values.addAll(date(value.getDatum()));
		return values;
	}

	private static List<Value> staging(MtbDiagnosis diagnosis, Function<StagingEntry, CodingValue> part) {
		return each(diagnosis.getStagingHistory(), s -> coding(part.apply(s)));
	}

	private static <T> List<Value> each(Collection<T> items, Function<T, List<Value>> values) {
		return Optional.ofNullable(items).orElse(List.of()).stream().filter(Objects::nonNull)
			.flatMap(item -> values.apply(item).stream()).toList();
	}
}
