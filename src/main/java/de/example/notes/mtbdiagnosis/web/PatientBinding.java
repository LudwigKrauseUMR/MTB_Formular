package de.example.notes.mtbdiagnosis.web;

import java.beans.PropertyEditorSupport;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import org.springframework.beans.propertyeditors.CustomDateEditor;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;

import de.example.notes.mtbdiagnosis.domain.AgeUnitCode;
import de.example.notes.mtbdiagnosis.domain.CodedValue;
import de.example.notes.mtbdiagnosis.domain.GenderCode;
import de.example.notes.mtbdiagnosis.domain.HealthInsuranceTypeCode;
import de.example.notes.mtbdiagnosis.domain.VitalStatusCode;
import dev.pcvolkmer.mv64e.model.Age;
import dev.pcvolkmer.mv64e.model.GenderCoding;
import dev.pcvolkmer.mv64e.model.HealthInsuranceTypeCoding;
import dev.pcvolkmer.mv64e.model.VitalStatusCoding;

/**
 * Binding of the MV64e {@code Patient} in a form (MTB-108, moved to the patient form by MTB-124): trimmed strings,
 * {@code yyyy-MM-dd} dates, MV64e code enums by their code, and the choices of the coded fields.
 */
final class PatientBinding {

	/** Calendar dates in the form ({@code <input type="date">}) and in the MV64e JSON. */
	static final String DATE_PATTERN = "yyyy-MM-dd";

	private PatientBinding() {
	}

	static void registerEditors(WebDataBinder binder) {
		// Empty inputs become null, so optional fields are not stored as "".
		binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
		SimpleDateFormat dateFormat = new SimpleDateFormat(DATE_PATTERN);
		dateFormat.setLenient(false);
		binder.registerCustomEditor(Date.class, new CustomDateEditor(dateFormat, true, DATE_PATTERN.length()));
		binder.registerCustomEditor(GenderCoding.CodeEnum.class, codeEditor(GenderCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(VitalStatusCoding.CodeEnum.class, codeEditor(VitalStatusCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(HealthInsuranceTypeCoding.CodeEnum.class,
				codeEditor(HealthInsuranceTypeCoding.CodeEnum::fromValue));
		binder.registerCustomEditor(Age.UnitEnum.class, codeEditor(Age.UnitEnum::fromValue));
	}

	static void addReferenceData(Model model) {
		model.addAttribute("genders", GenderCode.values());
		model.addAttribute("vitalStatuses", VitalStatusCode.values());
		model.addAttribute("ageUnits", AgeUnitCode.values());
		model.addAttribute("insuranceTypes", HealthInsuranceTypeCode.values());
	}

	/** MV64e code to label, for showing the code enums of the DTO. */
	static Map<String, String> labels(CodedValue[] values) {
		Map<String, String> labels = new LinkedHashMap<>();
		Arrays.stream(values).forEach(v -> labels.put(v.getCode(), v.getLabel()));
		return labels;
	}

	/** Binds an MV64e code enum from and prints it as its code, e.g. "non-exhausted". */
	static <E extends Enum<E>> PropertyEditorSupport codeEditor(Function<String, E> fromValue) {
		return new PropertyEditorSupport() {
			@Override
			public void setAsText(String text) {
				setValue(text == null || text.isBlank() ? null : fromValue.apply(text.strip()));
			}

			@Override
			public String getAsText() {
				return getValue() == null ? "" : getValue().toString();
			}
		};
	}
}
