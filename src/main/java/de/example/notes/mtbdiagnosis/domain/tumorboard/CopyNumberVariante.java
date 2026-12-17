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
 * Table {@code mtb_copy_number_variante}: class {@code Copy_Number_Variante} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_copy_number_variante")
public class CopyNumberVariante {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Model: Copy_Number_Neutral_LoH: Zeichenkette. */
	@Column(name = "copy_number_neutral_loh")
	private String copyNumberNeutralLoh;

	/** Model: Type: Zeichenkette. */
	@Column(name = "type")
	private String type;

	/** Model: Reported_Focality: Zeichenkette. */
	@Column(name = "reported_focality")
	private String reportedFocality;

	/** Model: CNB: Zeichenkette. */
	@Column(name = "cnb")
	private String cnb;

	/** Model: CNA: Zeichenkette. */
	@Column(name = "cna")
	private String cna;

	/** Model: Relative_CN: Dezimalzahl. */
	@Column(name = "relative_cn", precision = 19, scale = 6)
	private BigDecimal relativeCn;

	/** Model: Total_CN: Zähler. */
	@Column(name = "total_cn")
	private Long totalCn;

	/** Model: Chromosom: Zeichenkette. */
	@Column(name = "chromosom")
	private String chromosom;

	/** Model: Varianten_ID: Zeichenkette. */
	@Column(name = "varianten_id")
	private String variantenId;

	public Long getPk() {
		return pk;
	}

	public NgsBericht getNgsBericht() {
		return ngsBericht;
	}

	public void setNgsBericht(NgsBericht ngsBericht) {
		this.ngsBericht = ngsBericht;
	}

	public String getCopyNumberNeutralLoh() {
		return copyNumberNeutralLoh;
	}

	public void setCopyNumberNeutralLoh(String copyNumberNeutralLoh) {
		this.copyNumberNeutralLoh = copyNumberNeutralLoh;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getReportedFocality() {
		return reportedFocality;
	}

	public void setReportedFocality(String reportedFocality) {
		this.reportedFocality = reportedFocality;
	}

	public String getCnb() {
		return cnb;
	}

	public void setCnb(String cnb) {
		this.cnb = cnb;
	}

	public String getCna() {
		return cna;
	}

	public void setCna(String cna) {
		this.cna = cna;
	}

	public BigDecimal getRelativeCn() {
		return relativeCn;
	}

	public void setRelativeCn(BigDecimal relativeCn) {
		this.relativeCn = relativeCn;
	}

	public Long getTotalCn() {
		return totalCn;
	}

	public void setTotalCn(Long totalCn) {
		this.totalCn = totalCn;
	}

	public String getChromosom() {
		return chromosom;
	}

	public void setChromosom(String chromosom) {
		this.chromosom = chromosom;
	}

	public String getVariantenId() {
		return variantenId;
	}

	public void setVariantenId(String variantenId) {
		this.variantenId = variantenId;
	}
}
