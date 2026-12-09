package de.example.notes.mtbdiagnosis.dto.mii;

import jakarta.validation.Valid;

/**
 * The Tumorausbreitungen that belong to one diagnosis (MV64e {@code MtbDiagnosis}): at most one at the
 * first diagnosis and one at the molecular tumor board, as the stage slices {@code ErstdiagnoseZeitpunkt}
 * and {@code MolekularesTumorboardZeitpunkt} (0..1 each) of profile {@code mii-pr-mtb-diagnose-primaertumor}
 * allow. Both objects always exist; an empty one ({@link MiiTumorausbreitung#isEmpty()}) means "not given".
 */
public class MiiDiagnoseTumorausbreitung {

	@Valid
	private final MiiTumorausbreitung erstdiagnose;

	@Valid
	private final MiiTumorausbreitung molekularesTumorboard;

	public MiiDiagnoseTumorausbreitung() {
		this(new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE),
				new MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD));
	}

	public MiiDiagnoseTumorausbreitung(MiiTumorausbreitung erstdiagnose, MiiTumorausbreitung molekularesTumorboard) {
		if (erstdiagnose.getZeitpunkt() != MiiTumorausbreitungZeitpunkt.ERSTDIAGNOSE
				|| molekularesTumorboard.getZeitpunkt() != MiiTumorausbreitungZeitpunkt.MOLEKULARES_TUMORBOARD) {
			throw new IllegalArgumentException("Tumorausbreitung time points do not match their slots");
		}
		this.erstdiagnose = erstdiagnose;
		this.molekularesTumorboard = molekularesTumorboard;
	}

	public MiiTumorausbreitung getErstdiagnose() {
		return erstdiagnose;
	}

	public MiiTumorausbreitung getMolekularesTumorboard() {
		return molekularesTumorboard;
	}
}
