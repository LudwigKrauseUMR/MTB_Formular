package de.example.notes.mtbdiagnosis.service;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.hl7.fhir.r4.model.BooleanType;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.IntegerType;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Procedure;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Ratio;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.StringType;
import org.hl7.fhir.r4.model.Type;
import org.springframework.stereotype.Component;

import de.example.notes.mtbdiagnosis.domain.tumorboard.Brcaness;
import de.example.notes.mtbdiagnosis.domain.tumorboard.HrdScore;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Msi;
import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsMetadaten;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Sequenzierkit;
import de.example.notes.mtbdiagnosis.domain.tumorboard.LibraryPraeparationskit;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Sequenziergeraet;
import de.example.notes.mtbdiagnosis.domain.tumorboard.DnaFusion;
import de.example.notes.mtbdiagnosis.domain.tumorboard.DnaFusionPartner;
import de.example.notes.mtbdiagnosis.domain.tumorboard.RnaFusion;
import de.example.notes.mtbdiagnosis.domain.tumorboard.RnaFusionPartner;
import de.example.notes.mtbdiagnosis.domain.tumorboard.CopyNumberVariante;
import de.example.notes.mtbdiagnosis.domain.tumorboard.EinfacheVariante;
import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsQc;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Ploidie;
import de.example.notes.mtbdiagnosis.domain.tumorboard.RnaSeq;
import de.example.notes.mtbdiagnosis.domain.tumorboard.Tmb;
import de.example.notes.mtbdiagnosis.dto.episode.NgsPartType;
import de.example.notes.mtbdiagnosis.dto.episode.PartOption;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;

/**
 * MTB-129/MTB-131: maps an NGS-Bericht to FHIR R4 (MII MTB 2026.0.1), decisions 0022 and 0023.
 * <ul>
 * <li>NGS_Bericht → DiagnosticReport {@code mii-pr-mtb-ngs-bericht}, {@code issued} = Erstellungsdatum.</li>
 * <li>TMB, HRD_Score, BRCAness, MSI, Ploidie → one Observation each with its MII profile; RNA_Seq → one Observation per
 * entry with the HL7 profile {@code variant}, because {@code mii-pr-mtb-rna-seq} rejects every component.</li>
 * <li>One Observation "NGS-Ergebnisse" is the report's {@code result}. It lists those Observations in
 * {@code hasMember}; MTB-139: entries that only hold a text are its notes. The report does not refer to them
 * directly: the slices of {@code result} overlap, which the validator rejects.</li>
 * <li>MTB-135: NGS_Metadaten → the Procedure {@code mii-pr-mtb-genomic-study-analysis} of the report (method type,
 * genome build, kits and sequencer as Device {@code genomic-study-device}); NGS_QC (MTB-131) → the same Procedure
 * {@code mii-pr-mtb-genomic-study-analysis}, in the HL7 metrics extension: the MII QC extension is not allowed on a
 * Procedure by its own definition.</li>
 * </ul>
 * Empty parts are left out; an entry without any value is not exported.
 */
@Component
public class NgsBerichtFhirMapper {

	static final String REPORT_CODE = "51969-4";

	private static final String V2_DIAGNOSTIC_SERVICE = "http://terminology.hl7.org/CodeSystem/v2-0074";

	private static final String DATA_ABSENT_REASON = "http://terminology.hl7.org/CodeSystem/data-absent-reason";

	private static final Coding GENETICS = new Coding(V2_DIAGNOSTIC_SERVICE, "GE", "Genetics");

	private static final Coding BIOMARKER = new Coding()
		.setSystem("http://hl7.org/fhir/uv/genomics-reporting/CodeSystem/tbd-codes-cs")
		.setCode("biomarker-category");

	private static final Coding VARIANT_CODE = new Coding(MiiMtbRelease.LOINC, "69548-6", "Genetic variant assessment");

	private static final String UCUM = "http://unitsofmeasure.org";

	private static final java.util.regex.Pattern HGNC_ID = java.util.regex.Pattern.compile("(?i)(HGNC:\\d+)\\s*(.*)");

	/** The report followed by the resources it refers to; empty when the entry has no value. */
	List<Resource> resources(NgsBericht bericht, String patientReference) {
		DiagnosticReport report = report(bericht, patientReference);
		List<Resource> resources = new ArrayList<>();
		resources.add(report);
		NgsMetadaten metadaten = NgsBerichtService.metadaten(bericht);
		if (metadaten != null || !bericht.getNgsQcs().isEmpty()) {
			Procedure study = genomicStudy(bericht, patientReference);
			resources.add(study);
			report.addExtension(new Extension(MiiMtbRelease.NGS_BERICHT_GENOMIC_STUDY_EXTENSION, reference(study)));
			List<Device> devices = metadaten == null ? List.of() : devices(metadaten);
			Procedure analysis = analysis(bericht, metadaten, devices, patientReference);
			resources.add(analysis);
			resources.addAll(devices);
			study.addExtension(new Extension(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-ext",
					reference(analysis)));
		}
		List<Observation> parts = parts(bericht, patientReference);
		Observation results = results(bericht, parts, patientReference);
		// MTB-139: also with notes only (text-only entries, e.g. an Einfache Variante moved from the simple text).
		if (results.hasComponent() || results.hasHasMember() || results.hasNote()) {
			resources.add(results);
			resources.addAll(parts);
			report.addResult(reference(results));
		}
		return resources.size() == 1 && bericht.getErstellungsdatum() == null ? List.of() : resources;
	}

	private static DiagnosticReport report(NgsBericht bericht, String patientReference) {
		DiagnosticReport report = new DiagnosticReport();
		report.setId(EpisodePartsFhirMapper.id("ngs-bericht", bericht.getPk()));
		report.getMeta().addProfile(MiiMtbRelease.NGS_BERICHT_PROFILE);
		report.setStatus(DiagnosticReport.DiagnosticReportStatus.FINAL);
		report.addCategory().addCoding(GENETICS.copy());
		report.getCode().addCoding(new Coding(MiiMtbRelease.LOINC, REPORT_CODE, "Genetic analysis report"));
		report.setSubject(new Reference(patientReference));
		if (bericht.getErstellungsdatum() != null) {
			report.setIssued(Date.from(bericht.getErstellungsdatum().atStartOfDay(ZoneId.systemDefault()).toInstant()));
		}
		return report;
	}

	private static Procedure genomicStudy(NgsBericht bericht, String patientReference) {
		return procedure("ngs-genomic-study", bericht.getPk(), MiiMtbRelease.GENOMIC_STUDY_PROFILE, patientReference);
	}

	/**
	 * MTB-135: the analysis of the report: NGS_Metadaten (method type, reference genome, date, kits and sequencer as
	 * devices; Fragmentierung, Pipeline and Bemerkung, which have no element, as notes) and the metrics of its NGS_QC.
	 */
	private static Procedure analysis(NgsBericht bericht, NgsMetadaten metadaten, List<Device> devices,
			String patientReference) {
		Procedure analysis = procedure("ngs-analysis", bericht.getPk(), MiiMtbRelease.GENOMIC_STUDY_ANALYSIS_PROFILE,
				patientReference);
		if (metadaten != null) {
			if (hasText(metadaten.getArtSequenzierungCode())) {
				analysis.addExtension(new Extension(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-method-type",
						new CodeableConcept().addCoding(methodType(metadaten.getArtSequenzierungCode()))));
			}
			if (hasText(metadaten.getReferenzgenom())) {
				analysis.addExtension(new Extension(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-genome-build",
						genomeBuild(metadaten.getReferenzgenom())));
			}
			if (metadaten.getErstellungsdatum() != null) {
				analysis.setPerformed(new DateTimeType(metadaten.getErstellungsdatum().toString()));
			}
			note(analysis, "Fragmentierung", metadaten.getFragmentierung());
			note(analysis, "Pipeline", metadaten.getPipeline());
			note(analysis, null, metadaten.getBemerkung());
			for (Device device : devices) {
				Extension extension = new Extension(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-device");
				extension.addExtension(new Extension("device", reference(device)));
				extension.addExtension(new Extension("function", device.getType().copy()));
				analysis.addExtension(extension);
			}
		}
		for (NgsQc qc : bericht.getNgsQcs()) {
			Extension metrics = metrics(qc);
			if (metrics.hasExtension()) {
				analysis.addExtension(metrics);
			}
		}
		return analysis;
	}

	private static void note(Procedure procedure, String label, String text) {
		if (hasText(text)) {
			procedure.addNote().setText(label == null ? text : label + ": " + text);
		}
	}

	/** The MII codes of mii-vs-mtb-genomic-analysis-method-type, else the HL7 code system it includes. */
	private static Coding methodType(String code) {
		boolean mii = List.of("tngs", "gene-panel", "fusion-detection-panel", "whole-genom-sequencing",
				"whole-exom-sequencing", "rnaseq-transcriptomics").contains(code);
		String display = NgsPartType.NGS_METADATEN.field("artSequenzierungCode").orElseThrow().options().stream()
			.filter(option -> option.code().equals(code)).map(PartOption::display).findFirst().orElse(null);
		return new Coding(mii ? MiiMtbRelease.ANALYSIS_METHOD_TYPE_CODE_SYSTEM : MiiMtbRelease.HL7_METHOD_TYPE_CODE_SYSTEM,
				code, display);
	}

	/** LOINC answer list LL1040-6 for the two current builds; any other reference genome as text. */
	private static CodeableConcept genomeBuild(String text) {
		String build = text.trim();
		if (build.equalsIgnoreCase("GRCh38") || build.equalsIgnoreCase("hg38")) {
			return new CodeableConcept().addCoding(new Coding(MiiMtbRelease.LOINC, "LA26806-2", "GRCh38"));
		}
		if (build.equalsIgnoreCase("GRCh37") || build.equalsIgnoreCase("hg19")) {
			return new CodeableConcept().addCoding(new Coding(MiiMtbRelease.LOINC, "LA14029-5", "GRCh37"));
		}
		return new CodeableConcept().setText(build);
	}

	/** MTB-135: kits and sequencer as Device genomic-study-device, typed by their function. */
	private static List<Device> devices(NgsMetadaten metadaten) {
		List<Device> devices = new ArrayList<>();
		for (Sequenzierkit kit : metadaten.getSequenzierkits()) {
			devices.add(device("sequencing-kit", "Sequenzier-Kit", kit.getPk(), kit.getHersteller(), kit.getBezeichnung()));
		}
		for (LibraryPraeparationskit kit : metadaten.getLibraryPraeparationskits()) {
			devices.add(device("library-preparation-kit", "Library-Preparation Kit", kit.getPk(), kit.getHersteller(),
					kit.getBezeichnung()));
		}
		for (Sequenziergeraet geraet : metadaten.getSequenziergeraete()) {
			devices.add(device("sequencing-device", "Sequenziergerät", geraet.getPk(), geraet.getHersteller(),
					geraet.getModell()));
		}
		return devices;
	}

	private static Device device(String function, String display, Long pk, String manufacturer, String name) {
		Device device = new Device();
		device.setId(EpisodePartsFhirMapper.id("ngs-device-" + function, pk));
		device.getMeta().addProfile(MiiMtbRelease.GENOMIC_STUDY_DEVICE_PROFILE);
		if (hasText(manufacturer)) {
			device.setManufacturer(manufacturer);
		}
		if (hasText(name)) {
			device.addDeviceName().setName(name).setType(Device.DeviceNameType.USERFRIENDLYNAME);
		}
		device.getType().addCoding(new Coding(MiiMtbRelease.DEVICE_FUNCTION_CODE_SYSTEM, function, display));
		return device;
	}

	/** Read type, read length and gap statistics have no place in the HL7 extension except its description. */
	private static Extension metrics(NgsQc qc) {
		Extension metrics = new Extension(MiiMtbRelease.GENOMICS_REPORTING + "genomic-study-analysis-metrics");
		if (qc.getLeseTiefe() != null) {
			metrics.addExtension(new Extension("read-depth", quantity(qc.getLeseTiefe(), "x", "1")));
		}
		if (qc.getAbdeckung() != null) {
			metrics.addExtension(new Extension("sequencing-coverage", quantity(qc.getAbdeckung(), "%", "%")));
		}
		List<String> description = new ArrayList<>();
		if (hasText(qc.getSequencingReadType())) {
			description.add("Sequencing Read Type: " + qc.getSequencingReadType());
		}
		if (qc.getReadLaenge() != null) {
			description.add("Read-Länge: " + qc.getReadLaenge() + " bp");
		}
		if (qc.getLueckenstatistik() != null) {
			description.add("Lückenstatistik: " + PartValues.format(qc.getLueckenstatistik()));
		}
		if (hasText(qc.getBeschreibung())) {
			description.add(qc.getBeschreibung());
		}
		if (!description.isEmpty()) {
			metrics.addExtension(new Extension("metrics-description", new StringType(String.join("; ", description))));
		}
		return metrics;
	}

	private static Procedure procedure(String kind, Long pk, String profile, String patientReference) {
		Procedure procedure = new Procedure();
		procedure.setId(EpisodePartsFhirMapper.id(kind, pk));
		procedure.getMeta().addProfile(profile);
		procedure.setStatus(Procedure.ProcedureStatus.COMPLETED);
		procedure.setCategory(new CodeableConcept().addCoding(laboratory()));
		procedure.setSubject(new Reference(patientReference));
		return procedure;
	}

	private static Observation results(NgsBericht bericht, List<Observation> parts, String patientReference) {
		Observation observation = observation("ngs-ergebnisse", bericht.getPk(), null, patientReference, GENETICS);
		observation.getCode().setText("NGS-Ergebnisse");
		// MTB-139: Einfache_Variante has its own Observations; an entry with only a text is a note.
		bericht.getEinfacheVarianten().stream().filter(variante -> !structured(variante)).forEach(variante ->
				freeText(observation, "Einfache Variante", variante.getBemerkung()));
		// MTB-136: entries that only hold a text (e.g. "keine nachgewiesen") are notes, not variant Observations.
		bericht.getDnaFusions().stream().filter(fusion -> !structured(fusion)).forEach(fusion -> freeText(observation,
				"DNA-Fusion", fusion.getBemerkung()));
		bericht.getRnaFusions().stream().filter(fusion -> !structured(fusion)).forEach(fusion -> freeText(observation,
				"RNA-Fusion", fusion.getBemerkung()));
		bericht.getCopyNumberVarianten().stream().filter(cnv -> !structured(cnv)).forEach(cnv -> freeText(observation,
				"Copy-Number-Variante", cnv.getBemerkung()));
		parts.forEach(part -> observation.addHasMember(reference(part)));
		return observation;
	}

	private static void freeText(Observation observation, String name, String text) {
		if (hasText(text)) {
			observation.addNote().setText(name + ": " + text);
		}
	}

	/** The structured results, in the model's order. */
	private static List<Observation> parts(NgsBericht bericht, String patientReference) {
		List<Observation> parts = new ArrayList<>();
		for (Tmb tmb : bericht.getTmbs()) {
			Observation observation = observation("tmb", tmb.getPk(), MiiMtbRelease.MUTATIONSLAST_PROFILE, patientReference,
					BIOMARKER);
			observation.getCode()
				.addCoding(new Coding(MiiMtbRelease.LOINC, "94076-7", "Mutations/Megabase [# Ratio] in Tumor"));
			parts.add(complete(observation, quantity(tmb.getWert(), "Mutations/Megabase", "1/1000000{Base}"),
					NgsPartType.TMB, tmb.getInterpretation(), tmb.getBemerkung()));
		}
		for (HrdScore hrd : bericht.getHrdScores()) {
			parts.add(hrdScore(hrd, patientReference));
		}
		for (Brcaness brcaness : bericht.getBrcanessEintraege()) {
			Observation observation = observation("brcaness", brcaness.getPk(), MiiMtbRelease.BRCANESS_PROFILE,
					patientReference, GENETICS, BIOMARKER);
			observation.getCode()
				.addCoding(new Coding(MiiMtbRelease.MOLEKULARE_BIOMARKER_CODE_SYSTEM, "brcaness", "BRCAness"));
			parts.add(complete(observation, quantity(brcaness.getWert(), "Score", "1"), NgsPartType.BRCANESS,
					brcaness.getInterpretation(), brcaness.getBemerkung()));
		}
		for (Msi msi : bericht.getMsis()) {
			Observation observation = observation("msi", msi.getPk(), MiiMtbRelease.MSI_PROFILE, patientReference, BIOMARKER);
			observation.getCode().addCoding(loinc("81695-9"));
			if (hasText(msi.getMethode())) {
				observation.setMethod(option(NgsPartType.MSI, "methode", msi.getMethode()));
			}
			parts.add(complete(observation, quantity(msi.getWert(), "%", "%"), NgsPartType.MSI, msi.getInterpretation(),
					msi.getBemerkung()));
		}
		// MTB-139: Einfache_Variante comes before RNA_Seq, as in the model; RNA_Seq refers to the variant with its ID.
		Map<String, Observation> variants = new java.util.LinkedHashMap<>();
		for (EinfacheVariante variante : bericht.getEinfacheVarianten()) {
			if (structured(variante)) {
				Observation observation = einfacheVariante(variante, patientReference);
				parts.add(observation);
				if (hasText(variante.getVariantenId())) {
					variants.putIfAbsent(variante.getVariantenId().strip(), observation);
				}
			}
		}
		for (RnaSeq rnaSeq : bericht.getRnaSeqs()) {
			Observation observation = rnaSeq(rnaSeq, patientReference);
			Observation variant = hasText(rnaSeq.getVariantenId()) ? variants.get(rnaSeq.getVariantenId().strip()) : null;
			if (variant != null) {
				observation.addDerivedFrom(reference(variant));
			}
			parts.add(observation);
		}
		for (Ploidie ploidie : bericht.getPloidien()) {
			Observation observation = observation("ploidie", ploidie.getPk(), MiiMtbRelease.PLOIDIE_PROFILE, patientReference,
					BIOMARKER);
			observation.getCode().addCoding(new Coding(MiiMtbRelease.NCIT, "C18303", "DNA Ploidy Analysis"));
			parts.add(complete(observation, quantity(ploidie.getKopienanzahl(), null, null), NgsPartType.PLOIDIE,
					ploidie.getInterpretation(), ploidie.getBemerkung()));
		}
		bericht.getDnaFusions().stream().filter(NgsBerichtFhirMapper::structured)
			.forEach(fusion -> parts.add(dnaFusion(fusion, patientReference)));
		bericht.getRnaFusions().stream().filter(NgsBerichtFhirMapper::structured)
			.forEach(fusion -> parts.add(rnaFusion(fusion, patientReference)));
		bericht.getCopyNumberVarianten().stream().filter(NgsBerichtFhirMapper::structured)
			.forEach(cnv -> parts.add(copyNumberVariant(cnv, patientReference)));
		return parts;
	}

	private static boolean structured(EinfacheVariante v) {
		return !v.getGenKodierungen().isEmpty() || !v.getPositionsbereiche().isEmpty()
				|| java.util.stream.Stream.of(v.getChromosom(), v.getDnaChange(), v.getProteinChange(), v.getTranscriptId(),
						v.getRefAllele(), v.getAltAllele(), v.getDbsnpId(), v.getCosmicId(), v.getDnaRegion(),
						v.getInterpretation(), v.getVariantenId())
					.anyMatch(NgsBerichtFhirMapper::hasText)
				|| v.getAllelicFrequency() != null || v.getReadDepth() != null;
	}

	/**
	 * MTB-139: Einfache_Variante as Observation mii-pr-mtb-einfache-variante, with the components and code systems of the
	 * profile's package example: gene (HGNC, Ensembl), chromosome, transcript, DNA region, exact start-end, HGVS c. and
	 * p., alleles, allele frequency, read depth, dbSNP and COSMIC; the Interpretation of the model as text (decision 0028).
	 */
	private static Observation einfacheVariante(EinfacheVariante v, String patientReference) {
		Observation observation = variant("einfache-variante", v.getPk(), MiiMtbRelease.EINFACHE_VARIANTE_PROFILE,
				patientReference, v.getVariantenId(), null);
		observation.setMethod(new CodeableConcept().addCoding(new Coding(MiiMtbRelease.LOINC, "LA26398-0", "Sequencing")));
		NgsPartType type = NgsPartType.EINFACHE_VARIANTE;
		if (hasText(v.getChromosom())) {
			component(observation, new CodeableConcept().addCoding(loinc("48000-4")),
					option(type, "chromosom", v.getChromosom()));
		}
		for (var gen : v.getGenKodierungen()) {
			component(observation, new CodeableConcept().addCoding(loinc("48018-6")), gene(gen));
		}
		component(observation, new CodeableConcept().addCoding(loinc("51958-7")), transcript(v.getTranscriptId()));
		if (hasText(v.getDnaRegion())) {
			component(observation, new CodeableConcept().addCoding(loinc("47999-8")), new StringType(v.getDnaRegion().strip()));
		}
		for (var bereich : v.getPositionsbereiche()) {
			component(observation, new CodeableConcept().addCoding(loinc("81254-5")),
					range(bereich.getStart(), bereich.getEnde()));
		}
		component(observation, new CodeableConcept().addCoding(loinc("48004-6")), coded(MiiMtbRelease.HGVS, v.getDnaChange()));
		component(observation, new CodeableConcept().addCoding(loinc("48005-3")),
				coded(MiiMtbRelease.HGVS, v.getProteinChange()));
		if (hasText(v.getRefAllele())) {
			component(observation, new CodeableConcept().addCoding(loinc("69547-8")), new StringType(v.getRefAllele().strip()));
		}
		if (hasText(v.getAltAllele())) {
			component(observation, new CodeableConcept().addCoding(loinc("69551-0")), new StringType(v.getAltAllele().strip()));
		}
		if (v.getAllelicFrequency() != null) {
			component(observation, new CodeableConcept().addCoding(loinc("81258-6")),
					quantity(v.getAllelicFrequency(), "%", "%"));
		}
		if (v.getReadDepth() != null) {
			component(observation, new CodeableConcept().addCoding(loinc("82121-5")),
					new Quantity().setValue(v.getReadDepth()).setUnit("reads").setSystem(UCUM).setCode("1"));
		}
		component(observation, new CodeableConcept().addCoding(loinc("81252-9")), coded(MiiMtbRelease.DBSNP, v.getDbsnpId()));
		component(observation, new CodeableConcept().addCoding(loinc("81252-9")), coded(MiiMtbRelease.COSMIC, v.getCosmicId()));
		if (hasText(v.getInterpretation())) {
			observation.addInterpretation(new CodeableConcept().setText(v.getInterpretation().strip()));
		}
		return complete(observation, null, type, null, v.getBemerkung());
	}

	/** MTB-139: a Gen_Kodierung: HGNC and Ensembl codings, the symbol as display, the name as text. */
	private static CodeableConcept gene(de.example.notes.mtbdiagnosis.domain.tumorboard.GenKodierung gen) {
		CodeableConcept concept = new CodeableConcept();
		String symbol = hasText(gen.getSymbol()) ? gen.getSymbol().strip() : null;
		if (hasText(gen.getHgncId())) {
			concept.addCoding(new Coding(MiiMtbRelease.HGNC, gen.getHgncId().strip().toUpperCase(java.util.Locale.ROOT), symbol));
		}
		if (hasText(gen.getEnsemblId())) {
			concept.addCoding(new Coding(MiiMtbRelease.ENSEMBL, gen.getEnsemblId().strip(), symbol));
		}
		if (hasText(gen.getNameGen())) {
			concept.setText(gen.getNameGen().strip());
		}
		else if (!concept.hasCoding()) {
			concept.setText(symbol);
		}
		return concept.hasCoding() || concept.hasText() ? concept : null;
	}

	private static CodeableConcept coded(String system, String code) {
		return hasText(code) ? new CodeableConcept().addCoding(new Coding(system, code.strip(), null)) : null;
	}

	private static boolean structured(DnaFusion fusion) {
		return !fusion.getPartner().isEmpty() || fusion.getNumberReportedReads() != null || hasText(fusion.getDomain5())
				|| hasText(fusion.getDomain3()) || hasText(fusion.getVariantenId());
	}

	private static boolean structured(RnaFusion fusion) {
		return !fusion.getPartner().isEmpty() || fusion.getNumberReportedReads() != null || hasText(fusion.getCosmicId())
				|| hasText(fusion.getEffect()) || hasText(fusion.getFusionPartner5()) || hasText(fusion.getFusionPartner3())
				|| hasText(fusion.getVariantenId());
	}

	private static boolean structured(CopyNumberVariante cnv) {
		return hasText(cnv.getChromosom()) || !cnv.getPositionsbereiche().isEmpty()
				|| !cnv.getBetroffeneGenKodierungen().isEmpty() || hasText(cnv.getType()) || cnv.getTotalCn() != null
				|| cnv.getRelativeCn() != null || hasText(cnv.getCna()) || hasText(cnv.getCnb())
				|| hasText(cnv.getReportedFocality()) || hasText(cnv.getCopyNumberNeutralLoh())
				|| hasText(cnv.getVariantenId());
	}

	/** MTB-136: a variant Observation (LOINC 69548-6, value "Present") with Varianten-ID and number of reads. */
	private static Observation variant(String kind, Long pk, String profile, String patientReference, String variantenId,
			Long reads) {
		Observation observation = observation(kind, pk, profile, patientReference, GENETICS);
		observation.getCode().addCoding(VARIANT_CODE.copy());
		if (hasText(variantenId)) {
			observation.addIdentifier().setValue(variantenId);
		}
		if (reads != null) {
			component(observation, new CodeableConcept().addCoding(loinc("82121-5")),
					new Quantity().setValue(reads).setUnit("reads").setSystem(UCUM).setCode("1"));
		}
		observation.setValue(new CodeableConcept().addCoding(new Coding(MiiMtbRelease.LOINC, "LA9633-4", "Present")));
		return observation;
	}

	private static CodeableConcept biomarker(String code) {
		return new CodeableConcept().addCoding(new Coding(MiiMtbRelease.MOLEKULARE_BIOMARKER_CODE_SYSTEM, code, null));
	}

	private static String side(String seite) {
		return "5".equals(seite) ? "five-prime-" : "three-prime-";
	}

	/** MTB-136: DNA_Fusion with its 5' and 3' DNA_Fusion_Partner; a missing gene is taken from the domain. */
	private static Observation dnaFusion(DnaFusion fusion, String patientReference) {
		Observation observation = variant("dna-fusion", fusion.getPk(), MiiMtbRelease.DNA_FUSION_PROFILE,
				patientReference, fusion.getVariantenId(), fusion.getNumberReportedReads());
		for (String seite : List.of("5", "3")) {
			DnaFusionPartner partner = fusion.partner(seite);
			String domain = "5".equals(seite) ? fusion.getDomain5() : fusion.getDomain3();
			if (partner != null && hasText(partner.getChromosom())) {
				component(observation, biomarker(side(seite) + "chromosome"),
						option(NgsPartType.DNA_FUSION, "partner" + seite + "Chromosom", partner.getChromosom()));
			}
			if (partner != null && partner.getPosition() != null) {
				component(observation, biomarker(side(seite) + "position"), range(partner.getPosition(), partner.getPosition()));
			}
			String gene = partner != null && hasText(partner.getGen()) ? partner.getGen() : domain;
			component(observation, biomarker(side(seite) + "gene"), gene(gene));
		}
		if (hasText(fusion.getDomain5())) {
			observation.addNote().setText("5'-Domäne: " + fusion.getDomain5());
		}
		if (hasText(fusion.getDomain3())) {
			observation.addNote().setText("3'-Domäne: " + fusion.getDomain3());
		}
		return complete(observation, null, NgsPartType.DNA_FUSION, null, fusion.getBemerkung());
	}

	/** MTB-136: RNA_Fusion with its 5' and 3' RNA_Fusion_Partner; a missing gene is taken from 5'/3'FusionPartner. */
	private static Observation rnaFusion(RnaFusion fusion, String patientReference) {
		Observation observation = variant("rna-fusion", fusion.getPk(), MiiMtbRelease.RNA_FUSION_PROFILE,
				patientReference, fusion.getVariantenId(), fusion.getNumberReportedReads());
		for (String seite : List.of("5", "3")) {
			RnaFusionPartner partner = fusion.partner(seite);
			String named = "5".equals(seite) ? fusion.getFusionPartner5() : fusion.getFusionPartner3();
			String gene = partner != null && hasText(partner.getGen()) ? partner.getGen() : named;
			component(observation, biomarker(side(seite) + "gene"), gene(gene));
			if (partner == null) {
				continue;
			}
			component(observation, biomarker(side(seite) + "transcript-id"), transcript(partner.getTranscriptId()));
			component(observation, biomarker(side(seite) + "exon-id"), concept(partner.getExonId()));
			if (partner.getTranscriptPosition() != null) {
				component(observation, biomarker(side(seite) + "position"),
						range(partner.getTranscriptPosition(), partner.getTranscriptPosition()));
			}
			if (partner.getStrand() != null && hasText(partner.getStrand().getCode())) {
				component(observation, biomarker(side(seite) + "strand"),
						option(NgsPartType.RNA_FUSION, "partner" + seite + "Strand", partner.getStrand().getCode()));
			}
		}
		if (hasText(fusion.getCosmicId())) {
			component(observation, new CodeableConcept().addCoding(loinc("81252-9")),
					new CodeableConcept().addCoding(new Coding(MiiMtbRelease.COSMIC, fusion.getCosmicId().strip(), null)));
		}
		if (hasText(fusion.getEffect())) {
			observation.addNote().setText("Effect: " + fusion.getEffect());
		}
		return complete(observation, null, NgsPartType.RNA_FUSION, null, fusion.getBemerkung());
	}

	/** MTB-136: Copy_Number_Variante; CNA, CNB and focality that are not numbers become notes. */
	private static Observation copyNumberVariant(CopyNumberVariante cnv, String patientReference) {
		Observation observation = variant("copy-number-variante", cnv.getPk(),
				MiiMtbRelease.COPY_NUMBER_VARIANT_PROFILE, patientReference, cnv.getVariantenId(), null);
		NgsPartType type = NgsPartType.COPY_NUMBER_VARIANTE;
		if (hasText(cnv.getChromosom())) {
			component(observation, new CodeableConcept().addCoding(loinc("48000-4")),
					option(type, "chromosom", cnv.getChromosom()));
		}
		for (var bereich : cnv.getPositionsbereiche()) {
			component(observation, new CodeableConcept().addCoding(loinc("81254-5")),
					range(bereich.getStart(), bereich.getEnde()));
		}
		for (var gen : cnv.getBetroffeneGenKodierungen()) {
			component(observation, new CodeableConcept().addCoding(loinc("48018-6")),
					gene(String.join(" ", java.util.stream.Stream.of(gen.getHgncId(), gen.getSymbol())
						.filter(NgsBerichtFhirMapper::hasText)
						.toList())));
		}
		if (cnv.getTotalCn() != null) {
			component(observation, new CodeableConcept().addCoding(loinc("82155-3")), count(cnv.getTotalCn().toString(), "1"));
		}
		if (cnv.getRelativeCn() != null) {
			component(observation, biomarker("relative-copy-number"),
					new Quantity().setValue(cnv.getRelativeCn()).setSystem(UCUM).setCode("1"));
		}
		number(observation, "copy-number-allele-a", "CNA", cnv.getCna(), "1");
		number(observation, "copy-number-allele-b", "CNB", cnv.getCnb(), "1");
		number(observation, "reported-focality", "Reported focality", cnv.getReportedFocality(), "%");
		if (hasText(cnv.getType())) {
			component(observation,
					new CodeableConcept().addCoding(new Coding(MiiMtbRelease.BWHC_COPY_NUMBER_VARIANT, "type", null)),
					option(type, "type", cnv.getType()));
		}
		if (hasText(cnv.getCopyNumberNeutralLoh())) {
			component(observation, biomarker("copy-number-neutral-loh"),
					option(type, "copyNumberNeutralLoh", cnv.getCopyNumberNeutralLoh()));
		}
		return complete(observation, null, type, null, cnv.getBemerkung());
	}

	/** A number as a component in {@code unit}; other text as a note. */
	private static void number(Observation observation, String code, String name, String text, String unit) {
		if (!hasText(text)) {
			return;
		}
		Quantity quantity = count(text, unit);
		if (quantity != null) {
			component(observation, biomarker(code), quantity);
		}
		else {
			observation.addNote().setText(name + ": " + text);
		}
	}

	private static Quantity count(String text, String unit) {
		try {
			return new Quantity().setValue(new java.math.BigDecimal(text.strip().replace(',', '.').replace("%", "").strip()))
				.setSystem(UCUM)
				.setCode(unit)
				.setUnit("%".equals(unit) ? "%" : null);
		}
		catch (NumberFormatException e) {
			return null;
		}
	}

	private static org.hl7.fhir.r4.model.Range range(Long low, Long high) {
		org.hl7.fhir.r4.model.Range range = new org.hl7.fhir.r4.model.Range();
		if (low != null) {
			range.setLow(new org.hl7.fhir.r4.model.SimpleQuantity().setValue(low));
		}
		if (high != null) {
			range.setHigh(new org.hl7.fhir.r4.model.SimpleQuantity().setValue(high));
		}
		return range;
	}

	/** An HGNC ID with optional symbol ("HGNC:427 ALK") is coded; a symbol alone is text. */
	private static CodeableConcept gene(String text) {
		if (!hasText(text)) {
			return null;
		}
		java.util.regex.Matcher matcher = HGNC_ID.matcher(text.strip());
		if (matcher.matches()) {
			String symbol = matcher.group(2).strip();
			return new CodeableConcept().addCoding(new Coding(MiiMtbRelease.HGNC,
					matcher.group(1).toUpperCase(java.util.Locale.ROOT), symbol.isEmpty() ? null : symbol));
		}
		return new CodeableConcept().setText(text.strip());
	}

	/** RefSeq (NM_, NR_, XM_) and Ensembl (ENST) transcripts are coded; other IDs are text. */
	private static CodeableConcept transcript(String text) {
		if (!hasText(text)) {
			return null;
		}
		String id = text.strip();
		if (id.matches("(NM|NR|XM|XR)_\\d+(\\.\\d+)?")) {
			return new CodeableConcept().addCoding(new Coding(MiiMtbRelease.REFSEQ, id, null));
		}
		if (id.matches("ENST\\d+(\\.\\d+)?")) {
			return new CodeableConcept().addCoding(new Coding(MiiMtbRelease.ENSEMBL, id, null));
		}
		return new CodeableConcept().setText(id);
	}

	private static Observation hrdScore(HrdScore hrd, String patientReference) {
		Observation observation = observation("hrd-score", hrd.getPk(), MiiMtbRelease.HRD_SCORE_PROFILE, patientReference,
				GENETICS, BIOMARKER);
		observation.getCode().addCoding(loinc("107286-7"));
		hrdComponent(observation, "C18016", "Loss of Heterozygosity", hrd.getLoh());
		hrdComponent(observation, "C129774", "Telomeric Allelic Imbalance Region", hrd.getTai());
		hrdComponent(observation, "C120466", "Large-Scale State Transition", hrd.getLst());
		return complete(observation, hrd.getWert() == null ? null : new IntegerType(hrd.getWert().intValue()),
				NgsPartType.HRD_SCORE, hrd.getInterpretation(), hrd.getBemerkung());
	}

	private static void hrdComponent(Observation observation, String code, String display, Long value) {
		if (value != null) {
			observation.addComponent()
				.setCode(new CodeableConcept().addCoding(new Coding(MiiMtbRelease.NCIT, code, display)))
				.setValue(new IntegerType(value.intValue()));
		}
	}

	/** The expression values have no codes in the MII or HL7 definitions: their components are named by text. */
	private static Observation rnaSeq(RnaSeq rnaSeq, String patientReference) {
		Observation observation = observation("rna-seq", rnaSeq.getPk(), MiiMtbRelease.VARIANT_PROFILE, patientReference,
				GENETICS);
		observation.getCode().addCoding(VARIANT_CODE.copy()).setText("RNA-Seq");
		if (hasText(rnaSeq.getVariantenId())) {
			observation.addIdentifier().setValue(rnaSeq.getVariantenId());
		}
		component(observation, new CodeableConcept().addCoding(loinc("48018-6")).setText("Gen"), rnaSeqGene(rnaSeq));
		component(observation, concept("Transcript ID"), concept(rnaSeq.getTranscriptId()));
		component(observation, concept("Transcripts per million"), rnaSeq.getTranscriptsPerMillion() == null ? null
				: new Ratio().setNumerator(new Quantity().setValue(rnaSeq.getTranscriptsPerMillion()))
					.setDenominator(new Quantity().setValue(1_000_000)));
		component(observation, concept("Tissue corrected expression"), rnaSeq.getTissueCorrectedExpression() == null ? null
				: new BooleanType(rnaSeq.getTissueCorrectedExpression()));
		component(observation, concept("Raw counts"), quantity(rnaSeq.getRawCounts()));
		component(observation, concept("Library size"), quantity(rnaSeq.getLibrarySize()));
		component(observation, concept("Cohort ranking"), quantity(rnaSeq.getCohortRanking()));
		return complete(observation, null, NgsPartType.RNA_SEQ, null, rnaSeq.getBemerkung());
	}

	/**
	 * MTB-140: the gene studied (LOINC 48018-6) holds all IDs of the gene, as in the package example of
	 * Einfache_Variante: HGNC when the field has an ID ("HGNC:3236 EGFR"), Ensembl and NCBI Gene (Entrez) as further
	 * codings. Before, Ensembl and Entrez were components coded 81252-9 "Discrete genetic variant", which is the code of
	 * a variant, not of a gene, and the gene had no code.
	 */
	private static CodeableConcept rnaSeqGene(RnaSeq rnaSeq) {
		CodeableConcept gene = gene(rnaSeq.getGen());
		if (gene == null) {
			gene = new CodeableConcept();
		}
		if (hasText(rnaSeq.getEnsemblId())) {
			gene.addCoding(new Coding(MiiMtbRelease.ENSEMBL, rnaSeq.getEnsemblId().strip(), null));
		}
		if (hasText(rnaSeq.getEntrezId())) {
			gene.addCoding(new Coding(MiiMtbRelease.NCBI_GENE, rnaSeq.getEntrezId().strip(), null));
		}
		if (!gene.hasText() && gene.getCodingFirstRep().hasDisplay()) {
			gene.setText(gene.getCodingFirstRep().getDisplay());
		}
		return gene.isEmpty() ? null : gene;
	}

	private static void component(Observation observation, CodeableConcept code, Type value) {
		if (value != null) {
			observation.addComponent().setCode(code).setValue(value);
		}
	}

	private static Observation observation(String kind, Long pk, String profile, String patientReference,
			Coding... categories) {
		Observation observation = new Observation();
		observation.setId(EpisodePartsFhirMapper.id(kind, pk));
		if (profile != null) {
			observation.getMeta().addProfile(profile);
		}
		observation.setStatus(Observation.ObservationStatus.FINAL);
		observation.addCategory().addCoding(laboratory());
		for (Coding category : categories) {
			observation.addCategory().addCoding(category.copy());
		}
		observation.setSubject(new Reference(patientReference));
		return observation;
	}

	/** Adds value, interpretation and note; an Observation that states no result says that it is missing. */
	private static Observation complete(Observation observation, Type value, NgsPartType type, String interpretation,
			String remark) {
		if (value != null) {
			observation.setValue(value);
		}
		if (hasText(interpretation)) {
			observation.addInterpretation(option(type, "interpretation", interpretation));
		}
		if (hasText(remark)) {
			observation.addNote().setText(remark);
		}
		if (!observation.hasValue() && !observation.hasInterpretation() && !observation.hasComponent()) {
			observation.setDataAbsentReason(
					new CodeableConcept().addCoding(new Coding(DATA_ABSENT_REASON, "unknown", "Unknown")));
		}
		return observation;
	}

	/** The coding of a stored dropdown choice: system of the field, display of the option. */
	private static CodeableConcept option(NgsPartType type, String key, String code) {
		return type.field(key)
			.map(field -> new Coding(field.system(), code, field.option(code).map(PartOption::display).orElse(null)))
			.map(coding -> new CodeableConcept().addCoding(coding))
			.orElseGet(() -> new CodeableConcept().setText(code));
	}

	private static CodeableConcept concept(String text) {
		return hasText(text) ? new CodeableConcept().setText(text) : null;
	}

	private static Quantity quantity(Long value) {
		return value == null ? null : new Quantity().setValue(value);
	}

	private static Quantity quantity(BigDecimal value, String unit, String ucum) {
		if (value == null) {
			return null;
		}
		Quantity quantity = new Quantity().setValue(new BigDecimal(value.stripTrailingZeros().toPlainString()));
		return ucum == null ? quantity : quantity.setUnit(unit).setSystem(EpisodePartsFhirMapper.UCUM).setCode(ucum);
	}

	private static Coding laboratory() {
		return new Coding(EpisodePartsFhirMapper.OBSERVATION_CATEGORY, "laboratory", "Laboratory");
	}

	private static Coding loinc(String code) {
		return new Coding().setSystem(MiiMtbRelease.LOINC).setCode(code);
	}

	private static Reference reference(Resource resource) {
		return new Reference("urn:uuid:" + resource.getIdElement().getIdPart());
	}

	private static boolean hasText(String text) {
		return text != null && !text.isBlank();
	}
}
