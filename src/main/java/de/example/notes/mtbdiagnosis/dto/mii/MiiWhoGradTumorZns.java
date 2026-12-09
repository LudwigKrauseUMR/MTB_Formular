package de.example.notes.mtbdiagnosis.dto.mii;

import jakarta.validation.constraints.Size;

/**
 * WHO grade of a central nervous system tumor (profile {@code mii-pr-mtb-who-grad-tumor-zns}, an
 * Observation; MII KDS MTB {@value MiiMtbRelease#VERSION}). It belongs to a diagnosis through the stage
 * slice {@code WHOGradZNS} (0..1) of profile {@code mii-pr-mtb-diagnose-primaertumor}. The profile's only
 * data element is {@code value[x]}; {@code null} means "not given".
 */
public class MiiWhoGradTumorZns {

	/**
	 * {@code Observation.value[x]}: a SNOMED CT code. Free text since MTB-112; the ValueSet
	 * ({@link MiiWhoGradZnsWert}) is offered as suggestions, not enforced.
	 */
	@Size(max = 100, message = "At most 100 characters")
	private String grad;

	public MiiWhoGradTumorZns() {
	}

	public MiiWhoGradTumorZns(String grad) {
		this.grad = grad;
	}

	public MiiWhoGradTumorZns(MiiWhoGradZnsWert grad) {
		this(grad.getSnomedCode());
	}

	public String getGrad() {
		return grad;
	}

	public void setGrad(String grad) {
		this.grad = grad;
	}

	/** The ValueSet entry for {@link #getGrad()}, or {@code null} when the code is not in it. */
	public MiiWhoGradZnsWert getGradAusValueSet() {
		return grad == null ? null : MiiWhoGradZnsWert.findBySnomedCode(grad);
	}

	/** Nothing entered. */
	public boolean isEmpty() {
		return grad == null;
	}
}
