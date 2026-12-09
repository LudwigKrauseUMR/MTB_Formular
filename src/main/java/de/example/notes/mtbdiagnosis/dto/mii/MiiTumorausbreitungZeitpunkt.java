package de.example.notes.mtbdiagnosis.dto.mii;

/**
 * When a Tumorausbreitung was assessed. The MII model tells the two apart twice: by the Observation's
 * {@code category} slice (profile {@code mii-pr-mtb-tumorausbreitung}) and by the Condition's
 * {@code stage} slice (profile {@code mii-pr-mtb-diagnose-primaertumor}) that references it.
 */
public enum MiiTumorausbreitungZeitpunkt {

	/** "Tumorausbreitung Erstdiagnose": slices {@code ErstdiagnoseZeitpunkt}. */
	ERSTDIAGNOSE("Tumorausbreitung Erstdiagnose", "473302008", "Aware of diagnosis",
			MiiMtbRelease.NCIT, "C19251", "Stage at Diagnosis"),

	/** "Tumorausbreitung MTB": slices {@code MolekularesTumorboardZeitpunkt}. */
	MOLEKULARES_TUMORBOARD("Tumorausbreitung MTB", "93771000119109", "Diagnosis deferred",
			MiiMtbRelease.SNOMED, "93771000119109", "Diagnosis deferred");

	private final String label;

	private final String categoryCode;

	private final String categoryDisplay;

	private final String stageTypeSystem;

	private final String stageTypeCode;

	private final String stageTypeDisplay;

	MiiTumorausbreitungZeitpunkt(String label, String categoryCode, String categoryDisplay, String stageTypeSystem,
			String stageTypeCode, String stageTypeDisplay) {
		this.label = label;
		this.categoryCode = categoryCode;
		this.categoryDisplay = categoryDisplay;
		this.stageTypeSystem = stageTypeSystem;
		this.stageTypeCode = stageTypeCode;
		this.stageTypeDisplay = stageTypeDisplay;
	}

	public String getLabel() {
		return label;
	}

	/** {@code Observation.category.coding} (SNOMED CT). */
	public String getCategoryCode() {
		return categoryCode;
	}

	public String getCategoryDisplay() {
		return categoryDisplay;
	}

	/** {@code Condition.stage.type.coding} system. */
	public String getStageTypeSystem() {
		return stageTypeSystem;
	}

	public String getStageTypeCode() {
		return stageTypeCode;
	}

	public String getStageTypeDisplay() {
		return stageTypeDisplay;
	}
}
