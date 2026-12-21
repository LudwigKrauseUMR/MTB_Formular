package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Table {@code mtb_ngs_bericht}: class {@code NGS_Bericht} of the MII MTB logical model (MTB-121). All columns are
 * optional. MTB-129: the model's classes directly below NGS_Bericht (NGS_QC, NGS_Metadaten, TMB, ...) are entered here
 * as one simple text each; their own tables ({@code mtb_tmb}, ...) stay unused until they get structured forms.
 */
@Entity
@Table(name = "mtb_ngs_bericht")
public class NgsBericht {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_EpisodeOfCare; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "episode_of_care_pk")
	private EpisodeOfCare episodeOfCare;

	/** Model: Erstellungsdatum: Datum. */
	@Column(name = "erstellungsdatum")
	private LocalDate erstellungsdatum;

	/** Model: NGS_QC, as simple text (MTB-129). */
	@Column(name = "ngs_qc", length = 4000)
	private String ngsQc;

	/** Model: NGS_Metadaten, as simple text (MTB-129). */
	@Column(name = "ngs_metadaten", length = 4000)
	private String ngsMetadaten;

	/** Model: TMB, as simple text (MTB-129). */
	@Column(name = "tmb", length = 4000)
	private String tmb;

	/** Model: HRD_Score, as simple text (MTB-129). */
	@Column(name = "hrd_score", length = 4000)
	private String hrdScore;

	/** Model: BRCAness, as simple text (MTB-129). */
	@Column(name = "brcaness", length = 4000)
	private String brcaness;

	/** Model: MSI, as simple text (MTB-129). */
	@Column(name = "msi", length = 4000)
	private String msi;

	/** Model: Einfache_Variante, as simple text (MTB-129). */
	@Column(name = "einfache_variante", length = 4000)
	private String einfacheVariante;

	/** Model: RNA_Seq, as simple text (MTB-129). */
	@Column(name = "rna_seq", length = 4000)
	private String rnaSeq;

	/** Model: RNA_Fusion, as simple text (MTB-129). */
	@Column(name = "rna_fusion", length = 4000)
	private String rnaFusion;

	/** Model: DNA_Fusion, as simple text (MTB-129). */
	@Column(name = "dna_fusion", length = 4000)
	private String dnaFusion;

	/** Model: Ploidie, as simple text (MTB-129). */
	@Column(name = "ploidie", length = 4000)
	private String ploidie;

	/** Model: CNV, as simple text (MTB-129). */
	@Column(name = "cnv", length = 4000)
	private String cnv;

	public Long getPk() {
		return pk;
	}

	public EpisodeOfCare getEpisodeOfCare() {
		return episodeOfCare;
	}

	public void setEpisodeOfCare(EpisodeOfCare episodeOfCare) {
		this.episodeOfCare = episodeOfCare;
	}

	public LocalDate getErstellungsdatum() {
		return erstellungsdatum;
	}

	public void setErstellungsdatum(LocalDate erstellungsdatum) {
		this.erstellungsdatum = erstellungsdatum;
	}

	public String getNgsQc() {
		return ngsQc;
	}

	public void setNgsQc(String ngsQc) {
		this.ngsQc = ngsQc;
	}

	public String getNgsMetadaten() {
		return ngsMetadaten;
	}

	public void setNgsMetadaten(String ngsMetadaten) {
		this.ngsMetadaten = ngsMetadaten;
	}

	public String getTmb() {
		return tmb;
	}

	public void setTmb(String tmb) {
		this.tmb = tmb;
	}

	public String getHrdScore() {
		return hrdScore;
	}

	public void setHrdScore(String hrdScore) {
		this.hrdScore = hrdScore;
	}

	public String getBrcaness() {
		return brcaness;
	}

	public void setBrcaness(String brcaness) {
		this.brcaness = brcaness;
	}

	public String getMsi() {
		return msi;
	}

	public void setMsi(String msi) {
		this.msi = msi;
	}

	public String getEinfacheVariante() {
		return einfacheVariante;
	}

	public void setEinfacheVariante(String einfacheVariante) {
		this.einfacheVariante = einfacheVariante;
	}

	public String getRnaSeq() {
		return rnaSeq;
	}

	public void setRnaSeq(String rnaSeq) {
		this.rnaSeq = rnaSeq;
	}

	public String getRnaFusion() {
		return rnaFusion;
	}

	public void setRnaFusion(String rnaFusion) {
		this.rnaFusion = rnaFusion;
	}

	public String getDnaFusion() {
		return dnaFusion;
	}

	public void setDnaFusion(String dnaFusion) {
		this.dnaFusion = dnaFusion;
	}

	public String getPloidie() {
		return ploidie;
	}

	public void setPloidie(String ploidie) {
		this.ploidie = ploidie;
	}

	public String getCnv() {
		return cnv;
	}

	public void setCnv(String cnv) {
		this.cnv = cnv;
	}
}
