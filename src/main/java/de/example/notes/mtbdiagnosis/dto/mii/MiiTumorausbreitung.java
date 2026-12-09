package de.example.notes.mtbdiagnosis.dto.mii;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * One Tumorausbreitung (profile {@code mii-pr-mtb-tumorausbreitung}, an Observation): when it was
 * assessed ({@code effective[x]}), what it is ({@code value[x]}) and at which time point
 * ({@code category}). The time point is fixed when the object is created.
 */
public class MiiTumorausbreitung {

	private final MiiTumorausbreitungZeitpunkt zeitpunkt;

	/** {@code Observation.effective[x]}: date of the assessment. */
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	@PastOrPresent(message = "Date must not be in the future")
	private LocalDate datum;

	/**
	 * {@code Observation.value[x]}: a SNOMED CT code. Free text since MTB-112; the ValueSet
	 * ({@link MiiTumorausbreitungWert}) is offered as suggestions, not enforced.
	 */
	@Size(max = 100, message = "At most 100 characters")
	private String wert;

	public MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt zeitpunkt) {
		this.zeitpunkt = zeitpunkt;
	}

	public MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt zeitpunkt, LocalDate datum, String wert) {
		this(zeitpunkt);
		this.datum = datum;
		this.wert = wert;
	}

	public MiiTumorausbreitung(MiiTumorausbreitungZeitpunkt zeitpunkt, LocalDate datum, MiiTumorausbreitungWert wert) {
		this(zeitpunkt, datum, wert.getSnomedCode());
	}

	public MiiTumorausbreitungZeitpunkt getZeitpunkt() {
		return zeitpunkt;
	}

	public LocalDate getDatum() {
		return datum;
	}

	public void setDatum(LocalDate datum) {
		this.datum = datum;
	}

	public String getWert() {
		return wert;
	}

	public void setWert(String wert) {
		this.wert = wert;
	}

	/** The ValueSet entry for {@link #getWert()}, or {@code null} when the code is not in it. */
	public MiiTumorausbreitungWert getWertAusValueSet() {
		return wert == null ? null : MiiTumorausbreitungWert.findBySnomedCode(wert);
	}

	/**
	 * The profile requires both {@code effective[x]} and {@code value[x]} (1..1): either both are given or
	 * neither.
	 */
	@AssertTrue(message = "Enter both date and Tumorausbreitung, or neither")
	public boolean isComplete() {
		return (datum == null) == (wert == null);
	}

	/** Nothing entered. */
	public boolean isEmpty() {
		return datum == null && wert == null;
	}
}
