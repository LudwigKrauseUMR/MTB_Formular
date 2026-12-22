package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * Table {@code mtb_einfache_variante}: class {@code Einfache_Variante} of the MII MTB logical model (MTB-121). MTB-139:
 * entered in its own form, with the components of the FHIR profile mii-pr-mtb-einfache-variante that the model lacks
 * (decision 0028); its Gen ({@code mtb_gen_kodierung}) and Positionsbereich ({@code mtb_positionsbereich}) have one row
 * each, stored only with values.
 */
@Entity
@Table(name = "mtb_einfache_variante")
public class EinfacheVariante {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Model: Interpretation: Zeichenkette. */
	@Column(name = "interpretation", length = 4000)
	private String interpretation;

	/** MTB-139: Chromosom (LOINC LL2938-0), FHIR component chromosome-identifier. */
	@Column(name = "chromosom")
	private String chromosom;

	/** MTB-139: DNA-Veränderung, HGVS c. (representative-coding-hgvs). */
	@Column(name = "dna_change")
	private String dnaChange;

	/** MTB-139: Protein-Veränderung, HGVS p. (representative-protein-hgvs). */
	@Column(name = "protein_change")
	private String proteinChange;

	/** MTB-139: Transkript, RefSeq or Ensembl (representative-transcript-ref-seq). */
	@Column(name = "transcript_id")
	private String transcriptId;

	/** MTB-139: Referenz-Allel (ref-allele). */
	@Column(name = "ref_allele")
	private String refAllele;

	/** MTB-139: Alternatives Allel (alt-allele). */
	@Column(name = "alt_allele")
	private String altAllele;

	/** MTB-139: Allelfrequenz in % (sample-allelic-frequency). */
	@Column(name = "allelic_frequency", precision = 19, scale = 6)
	private BigDecimal allelicFrequency;

	/** MTB-139: Read-Tiefe (allelic-read-depth). */
	@Column(name = "read_depth")
	private Long readDepth;

	/** MTB-139: dbSNP-ID (variation-code). */
	@Column(name = "dbsnp_id")
	private String dbsnpId;

	/** MTB-139: COSMIC-ID (variation-code). */
	@Column(name = "cosmic_id")
	private String cosmicId;

	/** MTB-139: DNA-Region, e.g. "Exon 15" (dna-region). */
	@Column(name = "dna_region")
	private String dnaRegion;

	/** MTB-139: Varianten-ID; Observation.identifier, and the link from RNA_Seq. */
	@Column(name = "varianten_id")
	private String variantenId;

	/** MTB-139: free text; holds the simple text entered before MTB-139. */
	@Column(name = "bemerkung", length = 4000)
	private String bemerkung;

	/** Model: Gen: Gen_Kodierung; the form has one. */
	@OneToMany(mappedBy = "einfacheVariante", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<GenKodierung> genKodierungen = new ArrayList<>();

	/** Model: Positionsbereich; the form has one. */
	@OneToMany(mappedBy = "einfacheVariante", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Positionsbereich> positionsbereiche = new ArrayList<>();

	public Long getPk() {
		return pk;
	}

	public NgsBericht getNgsBericht() {
		return ngsBericht;
	}

	public void setNgsBericht(NgsBericht ngsBericht) {
		this.ngsBericht = ngsBericht;
	}

	public String getChromosom() {
		return chromosom;
	}

	public void setChromosom(String chromosom) {
		this.chromosom = chromosom;
	}

	public String getDnaChange() {
		return dnaChange;
	}

	public void setDnaChange(String dnaChange) {
		this.dnaChange = dnaChange;
	}

	public String getProteinChange() {
		return proteinChange;
	}

	public void setProteinChange(String proteinChange) {
		this.proteinChange = proteinChange;
	}

	public String getTranscriptId() {
		return transcriptId;
	}

	public void setTranscriptId(String transcriptId) {
		this.transcriptId = transcriptId;
	}

	public String getRefAllele() {
		return refAllele;
	}

	public void setRefAllele(String refAllele) {
		this.refAllele = refAllele;
	}

	public String getAltAllele() {
		return altAllele;
	}

	public void setAltAllele(String altAllele) {
		this.altAllele = altAllele;
	}

	public BigDecimal getAllelicFrequency() {
		return allelicFrequency;
	}

	public void setAllelicFrequency(BigDecimal allelicFrequency) {
		this.allelicFrequency = allelicFrequency;
	}

	public Long getReadDepth() {
		return readDepth;
	}

	public void setReadDepth(Long readDepth) {
		this.readDepth = readDepth;
	}

	public String getDbsnpId() {
		return dbsnpId;
	}

	public void setDbsnpId(String dbsnpId) {
		this.dbsnpId = dbsnpId;
	}

	public String getCosmicId() {
		return cosmicId;
	}

	public void setCosmicId(String cosmicId) {
		this.cosmicId = cosmicId;
	}

	public String getDnaRegion() {
		return dnaRegion;
	}

	public void setDnaRegion(String dnaRegion) {
		this.dnaRegion = dnaRegion;
	}

	public String getVariantenId() {
		return variantenId;
	}

	public void setVariantenId(String variantenId) {
		this.variantenId = variantenId;
	}

	public String getInterpretation() {
		return interpretation;
	}

	public void setInterpretation(String interpretation) {
		this.interpretation = interpretation;
	}

	public String getBemerkung() {
		return bemerkung;
	}

	public void setBemerkung(String bemerkung) {
		this.bemerkung = bemerkung;
	}

	public List<GenKodierung> getGenKodierungen() {
		return genKodierungen;
	}

	public List<Positionsbereich> getPositionsbereiche() {
		return positionsbereiche;
	}

	private GenKodierung gen(String value) {
		if (genKodierungen.isEmpty() && value != null) {
			GenKodierung gen = new GenKodierung();
			gen.setEinfacheVariante(this);
			genKodierungen.add(gen);
		}
		return genKodierungen.isEmpty() ? null : genKodierungen.get(0);
	}

	/** MTB-139: HGNC_ID of the Gen (Gen_Kodierung), for the form. */
	public String getGenHgncId() {
		return genKodierungen.isEmpty() ? null : genKodierungen.get(0).getHgncId();
	}

	public void setGenHgncId(String value) {
		GenKodierung gen = gen(value);
		if (gen != null) {
			gen.setHgncId(value);
		}
	}

	/** MTB-139: Symbol of the Gen (Gen_Kodierung), for the form. */
	public String getGenSymbol() {
		return genKodierungen.isEmpty() ? null : genKodierungen.get(0).getSymbol();
	}

	public void setGenSymbol(String value) {
		GenKodierung gen = gen(value);
		if (gen != null) {
			gen.setSymbol(value);
		}
	}

	/** MTB-139: ENSEMBL_ID of the Gen (Gen_Kodierung), for the form. */
	public String getGenEnsemblId() {
		return genKodierungen.isEmpty() ? null : genKodierungen.get(0).getEnsemblId();
	}

	public void setGenEnsemblId(String value) {
		GenKodierung gen = gen(value);
		if (gen != null) {
			gen.setEnsemblId(value);
		}
	}

	/** MTB-139: Name_Gen of the Gen (Gen_Kodierung), for the form. */
	public String getGenName() {
		return genKodierungen.isEmpty() ? null : genKodierungen.get(0).getNameGen();
	}

	public void setGenName(String value) {
		GenKodierung gen = gen(value);
		if (gen != null) {
			gen.setNameGen(value);
		}
	}

	private Positionsbereich bereich(Long value) {
		if (positionsbereiche.isEmpty() && value != null) {
			Positionsbereich bereich = new Positionsbereich();
			bereich.setEinfacheVariante(this);
			positionsbereiche.add(bereich);
		}
		return positionsbereiche.isEmpty() ? null : positionsbereiche.get(0);
	}

	/** MTB-139: start of the Positionsbereich, for the form. */
	public Long getPositionStart() {
		return positionsbereiche.isEmpty() ? null : positionsbereiche.get(0).getStart();
	}

	public void setPositionStart(Long start) {
		Positionsbereich bereich = bereich(start);
		if (bereich != null) {
			bereich.setStart(start);
		}
	}

	/** MTB-139: end of the Positionsbereich, for the form. */
	public Long getPositionEnde() {
		return positionsbereiche.isEmpty() ? null : positionsbereiche.get(0).getEnde();
	}

	public void setPositionEnde(Long ende) {
		Positionsbereich bereich = bereich(ende);
		if (bereich != null) {
			bereich.setEnde(ende);
		}
	}

	/** MTB-139: drops a Gen and a Positionsbereich without values, after the form was saved. */
	public void removeEmptyGeneAndPosition() {
		genKodierungen.removeIf(gen -> isBlank(gen.getHgncId()) && isBlank(gen.getSymbol()) && isBlank(gen.getEnsemblId())
				&& isBlank(gen.getNameGen()));
		positionsbereiche.removeIf(bereich -> bereich.getStart() == null && bereich.getEnde() == null);
	}

	private static boolean isBlank(String text) {
		return text == null || text.isBlank();
	}
}
