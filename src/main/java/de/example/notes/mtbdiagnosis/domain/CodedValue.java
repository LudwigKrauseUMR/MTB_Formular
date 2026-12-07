package de.example.notes.mtbdiagnosis.domain;

/** Common contract for the fixed value sets of the MV64e model (enum code + human readable label). */
public interface CodedValue {

	/** The code as used in the MV64e JSON model, e.g. {@code non-exhausted}. */
	String getCode();

	/** Label shown in the user interface. */
	String getLabel();
}
