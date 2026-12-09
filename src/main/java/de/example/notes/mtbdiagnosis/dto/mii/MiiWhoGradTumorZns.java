package de.example.notes.mtbdiagnosis.dto.mii;

/**
 * WHO grade of a central nervous system tumor (profile {@code mii-pr-mtb-who-grad-tumor-zns}, an
 * Observation; MII KDS MTB {@value MiiMtbRelease#VERSION}). It belongs to a diagnosis through the stage
 * slice {@code WHOGradZNS} (0..1) of profile {@code mii-pr-mtb-diagnose-primaertumor}. The profile's only
 * data element is {@code value[x]}; {@code null} means "not given".
 */
public class MiiWhoGradTumorZns {

	/** {@code Observation.value[x]}. */
	private MiiWhoGradZnsWert grad;

	public MiiWhoGradTumorZns() {
	}

	public MiiWhoGradTumorZns(MiiWhoGradZnsWert grad) {
		this.grad = grad;
	}

	public MiiWhoGradZnsWert getGrad() {
		return grad;
	}

	public void setGrad(MiiWhoGradZnsWert grad) {
		this.grad = grad;
	}

	/** Nothing entered. */
	public boolean isEmpty() {
		return grad == null;
	}
}
