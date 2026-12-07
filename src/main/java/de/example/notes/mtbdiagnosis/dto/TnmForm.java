package de.example.notes.mtbdiagnosis.dto;

/**
 * Form counterpart of {@code TumorStagingTnmClassification}. Optional as a whole: either all three
 * codes are given or none (checked by {@code MtbDiagnosisFormValidator}).
 */
public class TnmForm {

	private CodingForm tumor = CodingForm.withSystem(MtbDiagnosisForm.TNM_SYSTEM);

	private CodingForm nodes = CodingForm.withSystem(MtbDiagnosisForm.TNM_SYSTEM);

	private CodingForm metastasis = CodingForm.withSystem(MtbDiagnosisForm.TNM_SYSTEM);

	public boolean isBlank() {
		return tumor.isBlank() && nodes.isBlank() && metastasis.isBlank();
	}

	public CodingForm getTumor() {
		return tumor;
	}

	public void setTumor(CodingForm tumor) {
		this.tumor = tumor;
	}

	public CodingForm getNodes() {
		return nodes;
	}

	public void setNodes(CodingForm nodes) {
		this.nodes = nodes;
	}

	public CodingForm getMetastasis() {
		return metastasis;
	}

	public void setMetastasis(CodingForm metastasis) {
		this.metastasis = metastasis;
	}
}
