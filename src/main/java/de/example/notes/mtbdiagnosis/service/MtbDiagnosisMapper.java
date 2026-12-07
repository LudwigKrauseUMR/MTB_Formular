package de.example.notes.mtbdiagnosis.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.domain.CodingValue;
import de.example.notes.mtbdiagnosis.domain.DiagnosisTypeEntry;
import de.example.notes.mtbdiagnosis.domain.GradingEntry;
import de.example.notes.mtbdiagnosis.domain.MtbDiagnosis;
import de.example.notes.mtbdiagnosis.domain.ReferenceValue;
import de.example.notes.mtbdiagnosis.domain.StagingEntry;
import de.example.notes.mtbdiagnosis.dto.CodingForm;
import de.example.notes.mtbdiagnosis.dto.GradingEntryForm;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisForm;
import de.example.notes.mtbdiagnosis.dto.MtbDiagnosisSummary;
import de.example.notes.mtbdiagnosis.dto.ReferenceForm;
import de.example.notes.mtbdiagnosis.dto.StagingEntryForm;
import de.example.notes.mtbdiagnosis.dto.TnmForm;
import de.example.notes.mtbdiagnosis.dto.TypeEntryForm;

/** Maps between the web DTO {@link MtbDiagnosisForm} and the entity {@link MtbDiagnosis}. */
@Component
public class MtbDiagnosisMapper {

	/** Copies all form values onto {@code target}; strings are trimmed and blanks stored as null. */
	public void copyToEntity(MtbDiagnosisForm form, MtbDiagnosis target) {
		target.setDiagnosisId(clean(form.getId()));
		target.setPatient(toReference(form.getPatient()));
		target.setRecordedOn(form.getRecordedOn());
		target.setCode(toCoding(form.getCode()));
		target.setTopography(toCoding(form.getTopography()));
		target.setGuidelineTreatmentStatus(form.getGuidelineTreatmentStatus());

		replace(target.getTypeHistory(),
				form.getTypeHistory().stream().map(t -> new DiagnosisTypeEntry(t.getValue(), t.getDate())).toList());
		replace(target.getGermlineCodes(), form.getGermlineCodes().stream().map(this::toCoding).toList());
		replace(target.getGradingHistory(), form.getGradingHistory().stream()
			.map(g -> new GradingEntry(g.getDate(), g.getCodes().stream().map(this::toCoding).toList()))
			.toList());
		replace(target.getStagingHistory(), form.getStagingHistory().stream().map(this::toStaging).toList());
		replace(target.getHistology(), form.getHistology().stream().map(this::toReference).toList());
		replace(target.getNotes(), form.getNotes().stream().map(this::clean).filter(Objects::nonNull).toList());
	}

	public MtbDiagnosisForm toForm(MtbDiagnosis entity) {
		MtbDiagnosisForm form = new MtbDiagnosisForm();
		form.setId(entity.getDiagnosisId());
		form.setPatient(toReferenceForm(entity.getPatient()));
		form.setRecordedOn(entity.getRecordedOn());
		form.setCode(toCodingForm(entity.getCode()));
		form.setTopography(toCodingForm(entity.getTopography()));
		form.setGuidelineTreatmentStatus(entity.getGuidelineTreatmentStatus());
		entity.getTypeHistory().forEach(t -> form.getTypeHistory().add(new TypeEntryForm(t.getValue(), t.getDate())));
		entity.getGermlineCodes().forEach(c -> form.getGermlineCodes().add(toCodingForm(c)));
		entity.getGradingHistory().forEach(g -> {
			GradingEntryForm gf = new GradingEntryForm();
			gf.setDate(g.getDate());
			g.getCodes().forEach(c -> gf.getCodes().add(toCodingForm(c)));
			form.getGradingHistory().add(gf);
		});
		entity.getStagingHistory().forEach(s -> form.getStagingHistory().add(toStagingForm(s)));
		entity.getHistology().forEach(r -> form.getHistology().add(toReferenceForm(r)));
		form.getNotes().addAll(entity.getNotes());
		return form;
	}

	public MtbDiagnosisSummary toSummary(MtbDiagnosis entity) {
		return new MtbDiagnosisSummary(entity.getPk(), entity.getDiagnosisId(), entity.getPatient().getId(),
				entity.getCode().getCode(), entity.getCode().getDisplay(), entity.getRecordedOn());
	}

	private StagingEntry toStaging(StagingEntryForm s) {
		TnmForm tnm = s.getTnmClassification();
		boolean hasTnm = tnm != null && !tnm.isBlank();
		return new StagingEntry(s.getDate(), s.getMethod(), hasTnm ? toCoding(tnm.getTumor()) : null,
				hasTnm ? toCoding(tnm.getNodes()) : null, hasTnm ? toCoding(tnm.getMetastasis()) : null,
				s.getOtherClassifications().stream().map(this::toCoding).toList());
	}

	private StagingEntryForm toStagingForm(StagingEntry s) {
		StagingEntryForm form = new StagingEntryForm();
		form.setDate(s.getDate());
		form.setMethod(s.getMethod());
		if (s.getTnmTumor() != null) {
			TnmForm tnm = new TnmForm();
			tnm.setTumor(toCodingForm(s.getTnmTumor()));
			tnm.setNodes(toCodingForm(s.getTnmNodes()));
			tnm.setMetastasis(toCodingForm(s.getTnmMetastasis()));
			form.setTnmClassification(tnm);
		}
		s.getOtherClassifications().forEach(c -> form.getOtherClassifications().add(toCodingForm(c)));
		return form;
	}

	private CodingValue toCoding(CodingForm c) {
		return new CodingValue(clean(c.getCode()), clean(c.getDisplay()), clean(c.getSystem()),
				clean(c.getVersion()));
	}

	private CodingForm toCodingForm(CodingValue c) {
		return c == null ? new CodingForm() : new CodingForm(c.getCode(), c.getDisplay(), c.getSystem(), c.getVersion());
	}

	private ReferenceValue toReference(ReferenceForm r) {
		return new ReferenceValue(clean(r.getId()), clean(r.getDisplay()), clean(r.getSystem()), clean(r.getType()));
	}

	private ReferenceForm toReferenceForm(ReferenceValue r) {
		return r == null ? new ReferenceForm() : new ReferenceForm(r.getId(), r.getDisplay(), r.getSystem(), r.getType());
	}

	private String clean(String s) {
		if (s == null) {
			return null;
		}
		String trimmed = s.strip();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private static <T> void replace(List<T> target, List<T> values) {
		target.clear();
		target.addAll(values);
	}
}
