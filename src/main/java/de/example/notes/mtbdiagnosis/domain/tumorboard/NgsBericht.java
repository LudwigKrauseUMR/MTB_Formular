package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.time.LocalDate;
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
 * Table {@code mtb_ngs_bericht}: class {@code NGS_Bericht} of the MII MTB logical model (MTB-121). All columns are
 * optional. MTB-129: the model's classes directly below NGS_Bericht (NGS_QC, NGS_Metadaten, TMB, ...) are entered here
 * as one simple text each. MTB-131: NGS_QC, TMB, HRD_Score, BRCAness, MSI, RNA_Seq and Ploidie are entries of their
 * own tables; the others are still texts.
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

	/** NGS_QC as simple text (MTB-129); not entered any more, moved to its own table at start-up (MTB-131). */
	@Column(name = "ngs_qc", length = 4000)
	private String ngsQc;

	/** Model: NGS_Metadaten, as simple text (MTB-129). */
	@Column(name = "ngs_metadaten", length = 4000)
	private String ngsMetadaten;

	/** TMB as simple text (MTB-129); not entered any more, moved to its own table at start-up (MTB-131). */
	@Column(name = "tmb", length = 4000)
	private String tmb;

	/** HRD_Score as simple text (MTB-129); not entered any more, moved to its own table at start-up (MTB-131). */
	@Column(name = "hrd_score", length = 4000)
	private String hrdScore;

	/** BRCAness as simple text (MTB-129); not entered any more, moved to its own table at start-up (MTB-131). */
	@Column(name = "brcaness", length = 4000)
	private String brcaness;

	/** MSI as simple text (MTB-129); not entered any more, moved to its own table at start-up (MTB-131). */
	@Column(name = "msi", length = 4000)
	private String msi;

	/**
	 * Model: Einfache_Variante, as simple text (MTB-129); not entered any more, moved to the Bemerkung of an
	 * {@link EinfacheVariante} at start-up (MTB-139).
	 */
	@Column(name = "einfache_variante", length = 4000)
	private String einfacheVariante;

	/** RNA_Seq as simple text (MTB-129); not entered any more, moved to its own table at start-up (MTB-131). */
	@Column(name = "rna_seq", length = 4000)
	private String rnaSeq;

	/** Model: RNA_Fusion, as simple text (MTB-129). */
	@Column(name = "rna_fusion", length = 4000)
	private String rnaFusion;

	/** Model: DNA_Fusion, as simple text (MTB-129). */
	@Column(name = "dna_fusion", length = 4000)
	private String dnaFusion;

	/** Ploidie as simple text (MTB-129); not entered any more, moved to its own table at start-up (MTB-131). */
	@Column(name = "ploidie", length = 4000)
	private String ploidie;

	/** Model: CNV, as simple text (MTB-129). */
	@Column(name = "cnv", length = 4000)
	private String cnv;

	/** MTB-135: the {@code NgsMetadaten} entries of this NGS-Bericht. */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<NgsMetadaten> ngsMetadatenEintraege = new ArrayList<>();

	/** MTB-131: the {@code NgsQc} entries of this NGS-Bericht. */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<NgsQc> ngsQcs = new ArrayList<>();

	/** MTB-131: the {@code Tmb} entries of this NGS-Bericht. */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Tmb> tmbs = new ArrayList<>();

	/** MTB-131: the {@code HrdScore} entries of this NGS-Bericht. */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<HrdScore> hrdScores = new ArrayList<>();

	/** MTB-131: the {@code Brcaness} entries of this NGS-Bericht. */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Brcaness> brcanessEintraege = new ArrayList<>();

	/** MTB-131: the {@code Msi} entries of this NGS-Bericht. */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Msi> msis = new ArrayList<>();

	/** MTB-131: the {@code RnaSeq} entries of this NGS-Bericht. */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<RnaSeq> rnaSeqs = new ArrayList<>();

	/** MTB-131: the {@code Ploidie} entries of this NGS-Bericht. */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Ploidie> ploidien = new ArrayList<>();

	/** MTB-136: the {@code DnaFusion} entries of this NGS-Bericht (StrukturelleVeraenderungen). */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<DnaFusion> dnaFusions = new ArrayList<>();

	/** MTB-136: the {@code RnaFusion} entries of this NGS-Bericht (StrukturelleVeraenderungen). */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<RnaFusion> rnaFusions = new ArrayList<>();

	/** MTB-139: the {@code EinfacheVariante} entries of this NGS-Bericht. */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<EinfacheVariante> einfacheVarianten = new ArrayList<>();

	/** MTB-136: the {@code CopyNumberVariante} entries of this NGS-Bericht (StrukturelleVeraenderungen). */
	@OneToMany(mappedBy = "ngsBericht", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<CopyNumberVariante> copyNumberVarianten = new ArrayList<>();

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

	public List<NgsQc> getNgsQcs() {
		return ngsQcs;
	}

	public List<Tmb> getTmbs() {
		return tmbs;
	}

	public List<HrdScore> getHrdScores() {
		return hrdScores;
	}

	public List<Brcaness> getBrcanessEintraege() {
		return brcanessEintraege;
	}

	public List<Msi> getMsis() {
		return msis;
	}

	public List<RnaSeq> getRnaSeqs() {
		return rnaSeqs;
	}

	public List<Ploidie> getPloidien() {
		return ploidien;
	}

	public List<NgsMetadaten> getNgsMetadatenEintraege() {
		return ngsMetadatenEintraege;
	}

	public List<DnaFusion> getDnaFusions() {
		return dnaFusions;
	}

	public List<RnaFusion> getRnaFusions() {
		return rnaFusions;
	}

	public List<EinfacheVariante> getEinfacheVarianten() {
		return einfacheVarianten;
	}

	public List<CopyNumberVariante> getCopyNumberVarianten() {
		return copyNumberVarianten;
	}
}
