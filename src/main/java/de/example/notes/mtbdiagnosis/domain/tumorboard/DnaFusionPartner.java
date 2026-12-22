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
 * Table {@code mtb_dna_fusion_partner}: class {@code DNA_Fusion_Partner} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_dna_fusion_partner")
public class DnaFusionPartner {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of DNA_Fusion; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "dna_fusion_pk")
	private DnaFusion dnaFusion;

	/** MTB-136: the side of the partner in the fusion, "5" (5') or "3" (3'). */
	@Column(name = "seite", length = 1)
	private String seite;

	/** Model: Fusion_Partner_Chromosom: Zeichenkette. */
	@Column(name = "chromosom")
	private String chromosom;

	/** Model: Fusion_Partner_Position: Zähler. */
	@Column(name = "position")
	private Long position;

	/** Model: Fusion_Partner_Gen: Zähler. Stored as text: a gene name, not a number. */
	@Column(name = "gen")
	private String gen;

	public Long getPk() {
		return pk;
	}

	public DnaFusion getDnaFusion() {
		return dnaFusion;
	}

	public void setDnaFusion(DnaFusion dnaFusion) {
		this.dnaFusion = dnaFusion;
	}

	public String getChromosom() {
		return chromosom;
	}

	public void setChromosom(String chromosom) {
		this.chromosom = chromosom;
	}

	public Long getPosition() {
		return position;
	}

	public void setPosition(Long position) {
		this.position = position;
	}

	public String getGen() {
		return gen;
	}

	public void setGen(String gen) {
		this.gen = gen;
	}

	public String getSeite() {
		return seite;
	}

	public void setSeite(String seite) {
		this.seite = seite;
	}

	/** MTB-136: true when no value of the partner is given. */
	public boolean isEmpty() {
		return chromosom == null && position == null && gen == null;
	}
}
