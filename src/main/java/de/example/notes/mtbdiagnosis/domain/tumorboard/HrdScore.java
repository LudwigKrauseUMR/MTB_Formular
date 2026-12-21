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
 * Table {@code mtb_hrd_score}: class {@code HRD_Score} of the MII MTB logical model (MTB-121). All columns are
 * optional. MTB-131: entered in the NGS-Bericht form and exported to FHIR.
 */
@Entity
@Table(name = "mtb_hrd_score")
public class HrdScore {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Model: Wert: Dezimalzahl. */
	@Column(name = "wert", precision = 19, scale = 6)
	private BigDecimal wert;

	/** Model: Interpretation: Zeichenkette. */
	@Column(name = "interpretation", length = 4000)
	private String interpretation;

	/** MTB-131: component LOH, loss of heterozygosity. */
	@Column(name = "loh")
	private Long loh;

	/** MTB-131: component TAI, telomeric allelic imbalance. */
	@Column(name = "tai")
	private Long tai;

	/** MTB-131: component LST, large-scale state transitions. */
	@Column(name = "lst")
	private Long lst;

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

	public BigDecimal getWert() {
		return wert;
	}

	public void setWert(BigDecimal wert) {
		this.wert = wert;
	}

	public String getInterpretation() {
		return interpretation;
	}

	public void setInterpretation(String interpretation) {
		this.interpretation = interpretation;
	}

	public Long getLoh() {
		return loh;
	}

	public void setLoh(Long loh) {
		this.loh = loh;
	}

	public Long getTai() {
		return tai;
	}

	public void setTai(Long tai) {
		this.tai = tai;
	}

	public Long getLst() {
		return lst;
	}

	public void setLst(Long lst) {
		this.lst = lst;
	}

	public String getBemerkung() {
		return bemerkung;
	}

	public void setBemerkung(String bemerkung) {
		this.bemerkung = bemerkung;
	}
}
