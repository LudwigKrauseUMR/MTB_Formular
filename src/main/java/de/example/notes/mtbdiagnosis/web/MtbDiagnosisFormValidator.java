package de.example.notes.mtbdiagnosis.web;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.SmartValidator;

import dev.pcvolkmer.mv64e.model.Coding;
import dev.pcvolkmer.mv64e.model.MtbDiagnosis;
import dev.pcvolkmer.mv64e.model.TumorStaging;
import dev.pcvolkmer.mv64e.model.TumorStagingTnmClassification;

/**
 * Validates an MV64e {@link MtbDiagnosis} entered in the form: the jakarta.validation constraints
 * declared for the MV64e DTOs in {@code META-INF/validation/mv64e-mtb-diagnosis.xml}, plus the rules
 * that XML cannot express (per-row germline codes, the all-or-nothing TNM classification).
 *
 * <p>Call {@link DiagnosisFormSupport#normalize} first, so empty optional parts are {@code null}.
 */
@Component
public class MtbDiagnosisFormValidator {

	private final SmartValidator beanValidator;

	public MtbDiagnosisFormValidator(SmartValidator beanValidator) {
		this.beanValidator = beanValidator;
	}

	public void validate(MtbDiagnosis diagnosis, Errors errors) {
		beanValidator.validate(diagnosis, errors);
		validateGermlineCodes(diagnosis, errors);
		if (diagnosis.getStaging() != null && diagnosis.getStaging().getHistory() != null) {
			List<TumorStaging> staging = diagnosis.getStaging().getHistory();
			for (int i = 0; i < staging.size(); i++) {
				if (staging.get(i) != null) {
					validateTnm(staging.get(i).getTnmClassification(),
							"staging.history[" + i + "].tnmClassification", errors);
				}
			}
		}
	}

	/**
	 * Germline codes are a set, which jakarta.validation reports without a row index; validate each
	 * element under its row path ({@code germlineCodes[i]}) instead.
	 */
	private void validateGermlineCodes(MtbDiagnosis diagnosis, Errors errors) {
		if (diagnosis.getGermlineCodes() == null) {
			return;
		}
		int i = 0;
		for (Coding coding : diagnosis.getGermlineCodes()) {
			errors.pushNestedPath(GermlineCodesBinding.FIELD + "[" + i + "]");
			try {
				beanValidator.validate(coding, errors);
			}
			finally {
				errors.popNestedPath();
			}
			i++;
		}
	}

	/** TNM is optional, but when any part is given, T, N and M all need a code. */
	private void validateTnm(TumorStagingTnmClassification tnm, String path, Errors errors) {
		if (DiagnosisFormSupport.isBlank(tnm)) {
			return;
		}
		requireCode(tnm.getTumor(), path + ".tumor.code", "T", errors);
		requireCode(tnm.getNodes(), path + ".nodes.code", "N", errors);
		requireCode(tnm.getMetastasis(), path + ".metastasis.code", "M", errors);
	}

	private void requireCode(Coding coding, String field, String part, Errors errors) {
		if (coding == null || coding.getCode() == null || coding.getCode().isBlank()) {
			errors.rejectValue(field, "tnm.incomplete", part + " is required when a TNM classification is entered");
		}
	}
}
