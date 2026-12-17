package de.example.notes.mtbdiagnosis.domain.tumorboard;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Table {@code mtb_dna_fusion}: class {@code DNA_Fusion} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_dna_fusion")
public class DnaFusion {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Model: Number_reported_reads: Zähler. */
	@Column(name = "number_reported_reads")
	private Long numberReportedReads;

	/** Model: 3'Domain: Zeichenkette. */
	@Column(name = "domain_3")
	private String domain3;

	/** Model: 5'Domain: Zeichenkette. */
	@Column(name = "domain_5")
	private String domain5;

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

	public Long getNumberReportedReads() {
		return numberReportedReads;
	}

	public void setNumberReportedReads(Long numberReportedReads) {
		this.numberReportedReads = numberReportedReads;
	}

	public String getDomain3() {
		return domain3;
	}

	public void setDomain3(String domain3) {
		this.domain3 = domain3;
	}

	public String getDomain5() {
		return domain5;
	}

	public void setDomain5(String domain5) {
		this.domain5 = domain5;
	}

	public String getVariantenId() {
		return variantenId;
	}

	public void setVariantenId(String variantenId) {
		this.variantenId = variantenId;
	}
}
