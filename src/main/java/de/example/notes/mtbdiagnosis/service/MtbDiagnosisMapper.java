package de.example.notes.mtbdiagnosis.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.domain.CodedValue;
import de.example.notes.mtbdiagnosis.domain.CodingValue;
import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeCode;
import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeEntry;
import de.example.notes.mtbdiagnosis.domain.GradingEntry;
import de.example.notes.mtbdiagnosis.domain.GuidelineTreatmentStatusCode;
import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.domain.ReferenceValue;
import de.example.notes.mtbdiagnosis.domain.StagingEntry;
import de.example.notes.mtbdiagnosis.domain.StagingMethodCode;
import dev.pcvolkmer.mv64e.model.Coding;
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

/**
 * Maps between the MV64e DTO {@link dev.pcvolkmer.mv64e.model.MtbDiagnosis} and the entity
 * {@link MtbDiagnosis}.
 *
 * <p>Dates: the MV64e model uses {@link Date} for calendar dates ({@code yyyy-MM-dd} in JSON); the
 * entity stores {@link LocalDate}. Both directions use the JVM default time zone (midnight local
 * time), the same zone the web form uses to parse and print them.
 */
@Component
public class MtbDiagnosisMapper {

	private static final ZoneId ZONE = ZoneId.systemDefault();

	/** Copies all DTO values onto {@code target}; strings are trimmed and blanks stored as null. */
	public void copyToEntity(dev.pcvolkmer.mv64e.model.MtbDiagnosis dto, MtbDiagnosis target) {
		target.setDiagnosisId(clean(dto.getId()));
		target.setPatient(toReference(dto.getPatient()));
		target.setRecordedOn(toLocalDate(dto.getRecordedOn()));
		target.setCode(toCoding(dto.getCode()));
		target.setTopography(toCoding(dto.getTopography()));
		MtbDiagnosisGuidelineTreatmentStatusCoding status = dto.getGuidelineTreatmentStatus();
		target.setGuidelineTreatmentStatus(status == null || status.getCode() == null ? null
				: fromCode(GuidelineTreatmentStatusCode.class, status.getCode().getValue()));

		List<MtbDiagnosisTypeHistoryInner> types = dto.getType() == null ? null : dto.getType().getHistory();
		replace(target.getTypeHistory(), map(types, t -> new DiagnosisTypeEntry(
				fromCode(DiagnosisTypeCode.class, t.getValue().getCode().getValue()), toLocalDate(t.getDate()))));
		replace(target.getGermlineCodes(), map(dto.getGermlineCodes(), this::toCoding));
		List<TumorGrading> gradings = dto.getGrading() == null ? null : dto.getGrading().getHistory();
		replace(target.getGradingHistory(),
				map(gradings, g -> new GradingEntry(toLocalDate(g.getDate()), map(g.getCodes(), this::toCoding))));
		List<TumorStaging> stagings = dto.getStaging() == null ? null : dto.getStaging().getHistory();
		replace(target.getStagingHistory(), map(stagings, this::toStaging));
		replace(target.getHistology(), map(dto.getHistology(), this::toReference));
		replace(target.getNotes(),
				map(dto.getNotes(), this::clean).stream().filter(Objects::nonNull).toList());
	}

	/**
	 * The entity as MV64e DTO. Optional values that are not set (no grading, no notes, ...) are
	 * {@code null}, as in the MV64e model.
	 */
	public dev.pcvolkmer.mv64e.model.MtbDiagnosis toDto(MtbDiagnosis entity) {
		dev.pcvolkmer.mv64e.model.MtbDiagnosis dto = new dev.pcvolkmer.mv64e.model.MtbDiagnosis();
		dto.setId(entity.getDiagnosisId());
		dto.setPatient(toReferenceDto(entity.getPatient()));
		dto.setRecordedOn(toDate(entity.getRecordedOn()));
		dto.setCode(toCodingDto(entity.getCode()));
		dto.setTopography(toCodingDto(entity.getTopography()));
		if (entity.getGuidelineTreatmentStatus() != null) {
			dto.setGuidelineTreatmentStatus(new MtbDiagnosisGuidelineTreatmentStatusCoding()
				.code(MtbDiagnosisGuidelineTreatmentStatusCoding.CodeEnum
					.fromValue(entity.getGuidelineTreatmentStatus().getCode())));
		}
		dto.setType(new MtbDiagnosisType().history(new ArrayList<>(map(entity.getTypeHistory(),
				t -> new MtbDiagnosisTypeHistoryInner()
					.value(new MtbDiagnosisTypeCoding()
						.code(MtbDiagnosisTypeCoding.CodeEnum.fromValue(t.getValue().getCode())))
					.date(toDate(t.getDate()))))));
		if (!entity.getGermlineCodes().isEmpty()) {
			dto.setGermlineCodes(new LinkedHashSet<>(map(entity.getGermlineCodes(), this::toCodingDto)));
		}
		if (!entity.getGradingHistory().isEmpty()) {
			dto.setGrading(new MtbDiagnosisGrading().history(new ArrayList<>(map(entity.getGradingHistory(),
					g -> new TumorGrading().date(toDate(g.getDate()))
						.codes(new ArrayList<>(map(g.getCodes(), this::toCodingDto)))))));
		}
		if (!entity.getStagingHistory().isEmpty()) {
			dto.setStaging(
					new MtbDiagnosisStaging().history(new ArrayList<>(map(entity.getStagingHistory(), this::toStagingDto))));
		}
		dto.setHistology(nullIfEmpty(map(entity.getHistology(), this::toReferenceDto)));
		dto.setNotes(nullIfEmpty(entity.getNotes()));
		return dto;
	}

	private StagingEntry toStaging(TumorStaging s) {
		TumorStagingTnmClassification tnm = s.getTnmClassification();
		return new StagingEntry(toLocalDate(s.getDate()),
				fromCode(StagingMethodCode.class, s.getMethod().getCode().getValue()),
				tnm == null ? null : toCoding(tnm.getTumor()), tnm == null ? null : toCoding(tnm.getNodes()),
				tnm == null ? null : toCoding(tnm.getMetastasis()), map(s.getOtherClassifications(), this::toCoding));
	}

	private TumorStaging toStagingDto(StagingEntry s) {
		TumorStaging dto = new TumorStaging().date(toDate(s.getDate()))
			.method(new TumorStagingMethodCoding()
				.code(TumorStagingMethodCoding.CodeEnum.fromValue(s.getMethod().getCode())));
		if (s.getTnmTumor() != null) {
			dto.setTnmClassification(new TumorStagingTnmClassification().tumor(toCodingDto(s.getTnmTumor()))
				.nodes(toCodingDto(s.getTnmNodes()))
				.metastasis(toCodingDto(s.getTnmMetastasis())));
		}
		dto.setOtherClassifications(nullIfEmpty(map(s.getOtherClassifications(), this::toCodingDto)));
		return dto;
	}

	private CodingValue toCoding(Coding c) {
		return c == null ? null
				: new CodingValue(clean(c.getCode()), clean(c.getDisplay()), clean(c.getSystem()), clean(c.getVersion()));
	}

	private Coding toCodingDto(CodingValue c) {
		return c == null ? null
				: new Coding().code(c.getCode()).display(c.getDisplay()).system(c.getSystem()).version(c.getVersion());
	}

	private ReferenceValue toReference(Reference r) {
		return r == null ? null
				: new ReferenceValue(clean(r.getId()), clean(r.getDisplay()), clean(r.getSystem()), clean(r.getType()));
	}

	private Reference toReferenceDto(ReferenceValue r) {
		return r == null ? null
				: new Reference().id(r.getId()).display(r.getDisplay()).system(r.getSystem()).type(r.getType());
	}

	private static LocalDate toLocalDate(Date date) {
		return date == null ? null : date.toInstant().atZone(ZONE).toLocalDate();
	}

	private static Date toDate(LocalDate date) {
		return date == null ? null : Date.from(date.atStartOfDay(ZONE).toInstant());
	}

	/** The domain enum constant whose MV64e code is {@code code}. */
	private static <E extends Enum<E> & CodedValue> E fromCode(Class<E> type, String code) {
		for (E value : type.getEnumConstants()) {
			if (value.getCode().equals(code)) {
				return value;
			}
		}
		throw new IllegalArgumentException("Unknown " + type.getSimpleName() + " code '" + code + "'");
	}

	private String clean(String s) {
		if (s == null) {
			return null;
		}
		String trimmed = s.strip();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private static <S, T> List<T> map(Collection<S> source, Function<S, T> mapping) {
		return source == null ? List.of() : source.stream().map(mapping).toList();
	}

	private static <T> List<T> nullIfEmpty(List<T> values) {
		return values.isEmpty() ? null : new ArrayList<>(values);
	}

	private static <T> void replace(List<T> target, List<T> values) {
		target.clear();
		target.addAll(values);
	}
}
