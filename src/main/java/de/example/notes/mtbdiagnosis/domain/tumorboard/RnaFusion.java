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
 * Table {@code mtb_rna_fusion}: class {@code RNA_Fusion} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_rna_fusion")
public class RnaFusion {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Model: Number_Reported_Reads: Zähler. */
	@Column(name = "number_reported_reads")
	private Long numberReportedReads;

	/** Model: COSMIC_ID: Zeichenkette. */
	@Column(name = "cosmic_id")
	private String cosmicId;

	/** Model: Effect: Zeichenkette. */
	@Column(name = "effect")
	private String effect;

	/** Model: 3'FusionPartner: Zeichenkette. */
	@Column(name = "fusion_partner_3")
	private String fusionPartner3;

	/** Model: 5'FusionPartner: Zeichenkette. */
	@Column(name = "fusion_partner_5")
	private String fusionPartner5;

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

	public String getCosmicId() {
		return cosmicId;
	}

	public void setCosmicId(String cosmicId) {
		this.cosmicId = cosmicId;
	}

	public String getEffect() {
		return effect;
	}

	public void setEffect(String effect) {
		this.effect = effect;
	}

	public String getFusionPartner3() {
		return fusionPartner3;
	}

	public void setFusionPartner3(String fusionPartner3) {
		this.fusionPartner3 = fusionPartner3;
	}

	public String getFusionPartner5() {
		return fusionPartner5;
	}

	public void setFusionPartner5(String fusionPartner5) {
		this.fusionPartner5 = fusionPartner5;
	}

	public String getVariantenId() {
		return variantenId;
	}

	public void setVariantenId(String variantenId) {
		this.variantenId = variantenId;
	}
}
