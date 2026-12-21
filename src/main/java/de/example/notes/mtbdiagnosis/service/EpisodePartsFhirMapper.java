package de.example.notes.mtbdiagnosis.service;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.Specimen;
import org.springframework.stereotype.Component;

import ca.uhn.fhir.model.api.TemporalPrecisionEnum;
import de.example.notes.mtbdiagnosis.domain.CodingValue;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Ecog;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Einwilligung;
import de.example.notes.mtbdiagnosis.domain.tumorboard.EpisodeOfCare;
import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Probe;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;

/**
 * MTB-125: FHIR resources for the episode parts Einwilligung, ECOG and Probe, following the profiles of the MII packages
 * in {@code data/mtb-packages} (MTB 2026.0.1, Onkologie 2026.0.3):
 * <ul>
 * <li>Einwilligung → Observation {@code mii-pr-mtb-consent-given}: status final, LOINC 105511-0 "Was consent given",
 * value one SNOMED coding (373066001 Yes / 373067005 No).</li>
 * <li>ECOG → Observation {@code mii-pr-onko-allgemeiner-leistungszustand-ecog}: SNOMED 423740007 (and LOINC 89262-0),
 * value from {@code mii-cs-onko-allgemeiner-leistungszustand-ecog}, effective = Datum.</li>
 * <li>Probe → Specimen {@code mii-pr-onko-specimen} (subject); with Tumorzellgehalt an Observation
 * {@code mii-pr-mtb-tumorzellgehalt}: category laboratory, LOINC 93356-4, value in % (UCUM), method from
 * {@code mii-cs-mtb-bestimmungsmethode-tumorzellgehalt}, specimen = the Probe.</li>
 * </ul>
 * MTB-129: NGS-Bericht entries are mapped by {@link NgsBerichtFhirMapper}.
 * Entries without the value a profile requires (none, after the form checks) are left out. Resource ids are name-based
 * UUIDs of the entry's key, so a repeated export gives the same ids.
 */
@Component
public class EpisodePartsFhirMapper {

	static final String CONSENT_CODE = "105511-0";

	static final String CONSENT_DISPLAY = "Was consent given";

	static final String ECOG_SNOMED_CODE = "423740007";

	static final String ECOG_LOINC_CODE = "89262-0";

	static final String TUMORZELLGEHALT_CODE = "93356-4";

	static final String TUMORZELLGEHALT_DISPLAY = "Cells with cytogenetic abnormality [#] in Blood or Tissue by Molecular genetics method";

	static final String OBSERVATION_CATEGORY = "http://terminology.hl7.org/CodeSystem/observation-category";

	static final String UCUM = "http://unitsofmeasure.org";

	private static final ZoneId ZONE = ZoneId.systemDefault();

	private final NgsBerichtFhirMapper ngsBerichtMapper;

	public EpisodePartsFhirMapper(NgsBerichtFhirMapper ngsBerichtMapper) {
		this.ngsBerichtMapper = ngsBerichtMapper;
	}

	/** All resources of the episode's Einwilligung, ECOG, Probe and NGS-Bericht entries, as Bundle entries with urn:uuid fullUrls. */
	public List<Bundle.BundleEntryComponent> entries(EpisodeOfCare episode, String patientReference) {
		List<Bundle.BundleEntryComponent> entries = new ArrayList<>();
		for (Einwilligung einwilligung : episode.getEinwilligungen()) {
			if (hasCode(einwilligung.getStatus())) {
				add(entries, consent(einwilligung, patientReference));
			}
		}
		for (Ecog ecog : episode.getEcogs()) {
			if (hasCode(ecog.getAllgemeinerLeistungszustand())) {
				add(entries, ecog(ecog, patientReference));
			}
		}
		for (Probe probe : episode.getProben()) {
			Specimen specimen = specimen(probe, patientReference);
			add(entries, specimen);
			if (probe.getTumorzellgehaltWert() != null && hasCode(probe.getTumorzellgehaltMethode())) {
				add(entries, tumorzellgehalt(probe, patientReference, "urn:uuid:" + specimen.getIdElement().getIdPart()));
			}
		}
		for (NgsBericht bericht : episode.getNgsBerichte()) {
			ngsBerichtMapper.resources(bericht, patientReference).forEach(resource -> add(entries, resource));
		}
		return entries;
	}

	Observation consent(Einwilligung einwilligung, String patientReference) {
		Observation observation = observation("einwilligung", einwilligung.getPk(), MiiMtbRelease.CONSENT_GIVEN_PROFILE,
				patientReference);
		observation.getCode().addCoding(new Coding(MiiMtbRelease.LOINC, CONSENT_CODE, CONSENT_DISPLAY));
		CodingValue status = einwilligung.getStatus();
		observation.setValue(new CodeableConcept().addCoding(new Coding(MiiMtbRelease.SNOMED, status.getCode(),
				status.getDisplay())));
		return observation;
	}

	Observation ecog(Ecog ecog, String patientReference) {
		Observation observation = observation("ecog", ecog.getPk(), MiiMtbRelease.ECOG_PROFILE, patientReference);
		observation.getCode()
			.addCoding(new Coding().setSystem(MiiMtbRelease.SNOMED).setCode(ECOG_SNOMED_CODE))
			.addCoding(new Coding().setSystem(MiiMtbRelease.LOINC).setCode(ECOG_LOINC_CODE));
		if (ecog.getDatum() != null) {
			observation.setEffective(new DateTimeType(date(ecog.getDatum()), TemporalPrecisionEnum.DAY));
		}
		observation.setValue(new CodeableConcept().addCoding(new Coding().setSystem(MiiMtbRelease.ECOG_CODE_SYSTEM)
			.setCode(ecog.getAllgemeinerLeistungszustand().getCode())));
		return observation;
	}

	Specimen specimen(Probe probe, String patientReference) {
		Specimen specimen = new Specimen();
		specimen.setId(id("probe", probe.getPk()));
		specimen.getMeta().addProfile(MiiMtbRelease.SPECIMEN_PROFILE);
		specimen.setSubject(new Reference(patientReference));
		return specimen;
	}

	Observation tumorzellgehalt(Probe probe, String patientReference, String specimenReference) {
		Observation observation = observation("tumorzellgehalt", probe.getPk(), MiiMtbRelease.TUMORZELLGEHALT_PROFILE,
				patientReference);
		observation.addCategory().addCoding(new Coding(OBSERVATION_CATEGORY, "laboratory", "Laboratory"));
		observation.getCode().addCoding(new Coding(MiiMtbRelease.LOINC, TUMORZELLGEHALT_CODE, TUMORZELLGEHALT_DISPLAY));
		observation.setValue(new Quantity().setValue(probe.getTumorzellgehaltWert())
			.setUnit("percent")
			.setSystem(UCUM)
			.setCode("%"));
		CodingValue method = probe.getTumorzellgehaltMethode();
		observation.setMethod(new CodeableConcept().addCoding(new Coding(
				MiiMtbRelease.TUMORZELLGEHALT_METHOD_CODE_SYSTEM, method.getCode(), method.getDisplay())));
		observation.setSpecimen(new Reference(specimenReference));
		return observation;
	}

	private static Observation observation(String kind, Long pk, String profile, String patientReference) {
		Observation observation = new Observation();
		observation.setId(id(kind, pk));
		observation.getMeta().addProfile(profile);
		observation.setStatus(Observation.ObservationStatus.FINAL);
		observation.setSubject(new Reference(patientReference));
		return observation;
	}

	/** Stable resource id: name-based UUID of the part kind and the entry's key. */
	static String id(String kind, Long pk) {
		return UUID.nameUUIDFromBytes(("episode-part:" + kind + ":" + pk).getBytes(StandardCharsets.UTF_8)).toString();
	}

	private static void add(List<Bundle.BundleEntryComponent> entries, Resource resource) {
		entries.add(new Bundle.BundleEntryComponent().setFullUrl("urn:uuid:" + resource.getIdElement().getIdPart())
			.setResource(resource));
	}

	private static boolean hasCode(CodingValue coding) {
		return coding != null && coding.getCode() != null && !coding.getCode().isBlank();
	}

	private static Date date(java.time.LocalDate date) {
		return Date.from(date.atStartOfDay(ZONE).toInstant());
	}
}
