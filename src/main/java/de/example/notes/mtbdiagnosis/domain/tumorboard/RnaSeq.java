package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Table {@code mtb_rna_seq}: class {@code RNA_Seq} of the MII MTB logical model (MTB-121). All columns are
 * optional. MTB-131: entered in the NGS-Bericht form and exported to FHIR.
 */
@Entity
@Table(name = "mtb_rna_seq")
public class RnaSeq {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Model: Transcripts_Per_Million: Dezimalzahl. */
	@Column(name = "transcripts_per_million", precision = 19, scale = 6)
	private BigDecimal transcriptsPerMillion;

	/** Model: Cohort_Ranking: Zähler. */
	@Column(name = "cohort_ranking")
	private Long cohortRanking;

	/** Model: Library_size: Zähler. */
	@Column(name = "library_size")
	private Long librarySize;

	/** Model: Raw_counts: Zähler. */
	@Column(name = "raw_counts")
	private Long rawCounts;

	/** Model: Tissue_Corrected_Expression: Bool. */
	@Column(name = "tissue_corrected_expression")
	private Boolean tissueCorrectedExpression;

	/** Model: Transcript_ID: Zeichenkette. */
	@Column(name = "transcript_id")
	private String transcriptId;

	/** Model: Gen: Zeichenkette. */
	@Column(name = "gen")
	private String gen;

	/** Model: Ensemble_ID: Zeichenkette. */
	@Column(name = "ensembl_id")
	private String ensemblId;

	/** Model: Entrez_ID: Zeichenkette. */
	@Column(name = "entrez_id")
	private String entrezId;

	/** Model: Varianten_ID: Zeichenkette. */
	@Column(name = "varianten_id")
	private String variantenId;

	/** MTB-131: free text, exported as note. */
	@Column(name = "bemerkung", length = 4000)
	private String bemerkung;

	public Long getPk() {
		return pk;
	}

	public NgsBericht getNgsBericht() {
		return ngsBericht;
	}

	public void setNgsBericht(NgsBericht ngsBericht) {
		this.ngsBericht = ngsBericht;
	}

	public BigDecimal getTranscriptsPerMillion() {
		return transcriptsPerMillion;
	}

	public void setTranscriptsPerMillion(BigDecimal transcriptsPerMillion) {
		this.transcriptsPerMillion = transcriptsPerMillion;
	}

	public Long getCohortRanking() {
		return cohortRanking;
	}

	public void setCohortRanking(Long cohortRanking) {
		this.cohortRanking = cohortRanking;
	}

	public Long getLibrarySize() {
		return librarySize;
	}

	public void setLibrarySize(Long librarySize) {
		this.librarySize = librarySize;
	}

	public Long getRawCounts() {
		return rawCounts;
	}

	public void setRawCounts(Long rawCounts) {
		this.rawCounts = rawCounts;
	}

	public Boolean getTissueCorrectedExpression() {
		return tissueCorrectedExpression;
	}

	public void setTissueCorrectedExpression(Boolean tissueCorrectedExpression) {
		this.tissueCorrectedExpression = tissueCorrectedExpression;
	}

	public String getTranscriptId() {
		return transcriptId;
	}

	public void setTranscriptId(String transcriptId) {
		this.transcriptId = transcriptId;
	}

	public String getGen() {
		return gen;
	}

	public void setGen(String gen) {
		this.gen = gen;
	}

	public String getEnsemblId() {
		return ensemblId;
	}

	public void setEnsemblId(String ensemblId) {
		this.ensemblId = ensemblId;
	}

	public String getEntrezId() {
		return entrezId;
	}

	public void setEntrezId(String entrezId) {
		this.entrezId = entrezId;
	}

	public String getVariantenId() {
		return variantenId;
	}

	public void setVariantenId(String variantenId) {
		this.variantenId = variantenId;
	}

	public String getBemerkung() {
		return bemerkung;
	}

	public void setBemerkung(String bemerkung) {
		this.bemerkung = bemerkung;
	}
}
