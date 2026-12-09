/**
 * DTOs derived from the FHIR definitions of the <b>MII Kerndatensatzmodul Molekulares Tumorboard</b>
 * (Medizininformatik-Initiative, package {@code de.medizininformatikinitiative.kerndatensatz.mtb},
 * release {@value de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease#VERSION}).
 *
 * <p><b>Not part of the MV64e DTO library.</b> The vendored classes in {@code dev.pcvolkmer.mv64e.model}
 * ({@code libs/mtb64e-dto-library}, by Paul-Christian Volkmer) model the DNPM MV64e data set and are
 * read-only. The MII publishes no DTOs for this module (only FHIR profiles), so the classes here are our
 * own code, written by hand from the profiles named in each class. They complement the MV64e
 * {@code MtbDiagnosis} where the MII model has data that MV64e does not.
 *
 * <p>Sources (release v2026.0.1, github.com/medizininformatik-initiative/kerndatensatzmodul-molekulares-tumorboard):
 * <ul>
 * <li>{@value de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease#TUMORAUSBREITUNG_PROFILE}</li>
 * <li>{@value de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease#TUMORAUSBREITUNG_VALUE_SET}</li>
 * <li>{@value de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease#DIAGNOSE_PRIMAERTUMOR_PROFILE}
 * (stage slices {@code ErstdiagnoseZeitpunkt}, {@code MolekularesTumorboardZeitpunkt} and {@code WHOGradZNS})</li>
 * <li>{@value de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease#WHO_GRAD_ZNS_PROFILE}</li>
 * <li>{@value de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease#WHO_GRAD_ZNS_VALUE_SET}</li>
 * </ul>
 */
package de.example.notes.mtbdiagnosis.dto.mii;
