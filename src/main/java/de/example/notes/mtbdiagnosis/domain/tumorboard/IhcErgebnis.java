package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.math.BigDecimal;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import de.example.notes.mtbdiagnosis.domain.CodingValue;

/**
 * Table {@code mtb_ihc_ergebnis}: class {@code IHC_Ergebnis} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_ihc_ergebnis")
public class IhcErgebnis {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of Protein_Befunde; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "protein_befund_pk")
	private ProteinBefund proteinBefund;

	/** Model: Ergebnis: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "ergebnis_code")),
			@AttributeOverride(name = "display", column = @Column(name = "ergebnis_display")),
			@AttributeOverride(name = "system", column = @Column(name = "ergebnis_system")),
			@AttributeOverride(name = "version", column = @Column(name = "ergebnis_version")) })
	private CodingValue ergebnis;

	/** Model: Prozent: Dezimalzahl. */
	@Column(name = "prozent", precision = 19, scale = 6)
	private BigDecimal prozent;

	/** Model: Score: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "score_code")),
			@AttributeOverride(name = "display", column = @Column(name = "score_display")),
			@AttributeOverride(name = "system", column = @Column(name = "score_system")),
			@AttributeOverride(name = "version", column = @Column(name = "score_version")) })
	private CodingValue score;

	/** Model: TPS_Score: Dezimalzahl. */
	@Column(name = "tps_score", precision = 19, scale = 6)
	private BigDecimal tpsScore;

	/** Model: CPS_Score: Dezimalzahl. */
	@Column(name = "cps_score", precision = 19, scale = 6)
	private BigDecimal cpsScore;

	/** Model: IC_Score: Dezimalzahl. */
	@Column(name = "ic_score", precision = 19, scale = 6)
	private BigDecimal icScore;

	/** Model: TC_Score: Dezimalzahl. */
	@Column(name = "tc_score", precision = 19, scale = 6)
	private BigDecimal tcScore;

	/** Model: Interpretation: Zeichenkette. */
	@Column(name = "interpretation", length = 4000)
	private String interpretation;

	public Long getPk() {
		return pk;
	}

	public ProteinBefund getProteinBefund() {
		return proteinBefund;
	}

	public void setProteinBefund(ProteinBefund proteinBefund) {
		this.proteinBefund = proteinBefund;
	}

	public CodingValue getErgebnis() {
		return ergebnis;
	}

	public void setErgebnis(CodingValue ergebnis) {
		this.ergebnis = ergebnis;
	}

	public BigDecimal getProzent() {
		return prozent;
	}

	public void setProzent(BigDecimal prozent) {
		this.prozent = prozent;
	}

	public CodingValue getScore() {
		return score;
	}

	public void setScore(CodingValue score) {
		this.score = score;
	}

	public BigDecimal getTpsScore() {
		return tpsScore;
	}

	public void setTpsScore(BigDecimal tpsScore) {
		this.tpsScore = tpsScore;
	}

	public BigDecimal getCpsScore() {
		return cpsScore;
	}

	public void setCpsScore(BigDecimal cpsScore) {
		this.cpsScore = cpsScore;
	}

	public BigDecimal getIcScore() {
		return icScore;
	}

	public void setIcScore(BigDecimal icScore) {
		this.icScore = icScore;
	}

	public BigDecimal getTcScore() {
		return tcScore;
	}

	public void setTcScore(BigDecimal tcScore) {
		this.tcScore = tcScore;
	}

	public String getInterpretation() {
		return interpretation;
	}

	public void setInterpretation(String interpretation) {
		this.interpretation = interpretation;
	}
}
