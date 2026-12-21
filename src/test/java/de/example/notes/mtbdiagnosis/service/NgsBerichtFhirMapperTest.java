package de.example.notes.mtbdiagnosis.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.hl7.fhir.r4.model.CanonicalType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Procedure;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.junit.jupiter.api.Test;

import de.example.notes.mtbdiagnosis.domain.tumorboard.NgsBericht;
import de.example.notes.mtbdiagnosis.dto.mii.MiiMtbRelease;

/** MTB-129: an NGS-Bericht with simple texts as MII DiagnosticReport with Observations and a genomic study. */
class NgsBerichtFhirMapperTest {

	private static final String PATIENT = "urn:uuid:patient";

	private final NgsBerichtFhirMapper mapper = new NgsBerichtFhirMapper();

	@Test
	void everyTextIsExportedAndReferencedByTheReport() {
		List<Resource> resources = mapper.resources(full(), PATIENT);

		DiagnosticReport report = (DiagnosticReport) resources.get(0);
		assertThat(report.getMeta().hasProfile(MiiMtbRelease.NGS_BERICHT_PROFILE)).isTrue();
		assertThat(report.getStatus()).isEqualTo(DiagnosticReport.DiagnosticReportStatus.FINAL);
		assertThat(report.getCode().getCodingFirstRep().getCode()).isEqualTo("51969-4");
		assertThat(report.getSubject().getReference()).isEqualTo(PATIENT);
		assertThat(report.getIssuedElement().getValueAsString()).startsWith("2026-09-30");

		Procedure study = (Procedure) resources.get(1);
		assertThat(study.getMeta().hasProfile(MiiMtbRelease.GENOMIC_STUDY_PROFILE)).isTrue();
		assertThat(study.getNote()).extracting(n -> n.getText()).containsExactly("NGS-QC: qc", "NGS-Metadaten: meta");
		assertThat(((Reference) report.getExtensionByUrl(MiiMtbRelease.NGS_BERICHT_GENOMIC_STUDY_EXTENSION).getValue())
			.getReference()).isEqualTo(url(study));

		List<Observation> observations = resources.stream().skip(2).map(Observation.class::cast).toList();
		assertThat(observations).extracting(o -> o.getCode().getText() + "=" + o.getValueStringType().getValue())
			.containsExactly("TMB=tmb", "HRD-Score=hrd", "BRCAness=brca", "MSI=msi", "Einfache Variante=ev",
					"RNA-Seq=seq", "RNA-Fusion=rna", "DNA-Fusion=dna", "Ploidie=ploidie", "Copy-Number-Variante=cnv");
		assertThat(report.getResult()).extracting(Reference::getReference)
			.containsExactlyElementsOf(observations.stream().map(NgsBerichtFhirMapperTest::url).toList())
			.doesNotHaveDuplicates();
		assertThat(observations).allSatisfy(o -> {
			assertThat(o.getSubject().getReference()).isEqualTo(PATIENT);
			assertThat(o.getCategory()).hasSize(2);
			assertThat(o.getCategoryFirstRep().getCodingFirstRep().getCode()).isEqualTo("laboratory");
		});
	}

	/** The TMB, MSI, HRD, fusion and Ploidie profiles do not accept a plain text, so they must not be claimed. */
	@Test
	void profilesAreClaimedOnlyWhereATextIsAllowed() {
		assertThat(mapper.resources(full(), PATIENT).stream().skip(2)
			.flatMap(r -> r.getMeta().getProfile().stream())
			.map(CanonicalType::getValue))
			.containsExactly(MiiMtbRelease.BRCANESS_PROFILE, MiiMtbRelease.EINFACHE_VARIANTE_PROFILE,
					MiiMtbRelease.RNA_SEQ_PROFILE, MiiMtbRelease.COPY_NUMBER_VARIANT_PROFILE);
	}

	@Test
	void emptyPartsAndEmptyEntriesAreLeftOut() {
		NgsBericht bericht = new NgsBericht();
		assertThat(mapper.resources(bericht, PATIENT)).isEmpty();

		bericht.setErstellungsdatum(LocalDate.of(2026, 9, 30));
		assertThat(mapper.resources(bericht, PATIENT)).singleElement().satisfies(r -> {
			assertThat(((DiagnosticReport) r).hasResult()).isFalse();
			assertThat(((DiagnosticReport) r).hasExtension()).isFalse();
		});

		bericht.setErstellungsdatum(null);
		bericht.setTmb("5 Mut/Mb");
		assertThat(mapper.resources(bericht, PATIENT)).extracting(Resource::fhirType)
			.containsExactly("DiagnosticReport", "Observation");
	}

	private static NgsBericht full() {
		NgsBericht b = new NgsBericht();
		b.setErstellungsdatum(LocalDate.of(2026, 9, 30));
		b.setNgsQc("qc");
		b.setNgsMetadaten("meta");
		b.setTmb("tmb");
		b.setHrdScore("hrd");
		b.setBrcaness("brca");
		b.setMsi("msi");
		b.setEinfacheVariante("ev");
		b.setRnaSeq("seq");
		b.setRnaFusion("rna");
		b.setDnaFusion("dna");
		b.setPloidie("ploidie");
		b.setCnv("cnv");
		return b;
	}

	private static String url(Resource resource) {
		return "urn:uuid:" + resource.getIdElement().getIdPart();
	}
}
