package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.util.List;
import java.util.ArrayList;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OneToMany;
import jakarta.persistence.CascadeType;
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

	/** MTB-136: free text, e.g. "keine nachgewiesen"; holds the simple text entered before MTB-136. */
	@Column(name = "bemerkung", length = 4000)
	private String bemerkung;

	/** MTB-136: the 5' and the 3' partner, at most one on each side ({@link DnaFusionPartner#getSeite()}). */
	@OneToMany(mappedBy = "dnaFusion", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<DnaFusionPartner> partner = new ArrayList<>();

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

	public String getBemerkung() {
		return bemerkung;
	}

	public void setBemerkung(String bemerkung) {
		this.bemerkung = bemerkung;
	}

	public List<DnaFusionPartner> getPartner() {
		return partner;
	}

	/** The partner on side {@code seite} ("5" or "3"), or null. */
	public DnaFusionPartner partner(String seite) {
		return partner.stream().filter(p -> seite.equals(p.getSeite())).findFirst().orElse(null);
	}

	/** The partner on side {@code seite} to store {@code value} in; created only for a value. */
	private DnaFusionPartner partnerFor(String seite, Object value) {
		DnaFusionPartner p = partner(seite);
		if (p == null && value != null) {
			p = new DnaFusionPartner();
			p.setDnaFusion(this);
			p.setSeite(seite);
			partner.add(p);
		}
		return p;
	}

	/** MTB-136: drops partners without any value, after the form was saved. */
	public void removeEmptyPartners() {
		partner.removeIf(DnaFusionPartner::isEmpty);
	}

	/** MTB-136: chromosom of the 5' partner, for the form. */
	public String getPartner5Chromosom() {
		DnaFusionPartner p = partner("5");
		return p == null ? null : p.getChromosom();
	}

	public void setPartner5Chromosom(String value) {
		DnaFusionPartner p = partnerFor("5", value);
		if (p != null) {
			p.setChromosom(value);
		}
	}

	/** MTB-136: position of the 5' partner, for the form. */
	public Long getPartner5Position() {
		DnaFusionPartner p = partner("5");
		return p == null ? null : p.getPosition();
	}

	public void setPartner5Position(Long value) {
		DnaFusionPartner p = partnerFor("5", value);
		if (p != null) {
			p.setPosition(value);
		}
	}

	/** MTB-136: gen of the 5' partner, for the form. */
	public String getPartner5Gen() {
		DnaFusionPartner p = partner("5");
		return p == null ? null : p.getGen();
	}

	public void setPartner5Gen(String value) {
		DnaFusionPartner p = partnerFor("5", value);
		if (p != null) {
			p.setGen(value);
		}
	}

	/** MTB-136: chromosom of the 3' partner, for the form. */
	public String getPartner3Chromosom() {
		DnaFusionPartner p = partner("3");
		return p == null ? null : p.getChromosom();
	}

	public void setPartner3Chromosom(String value) {
		DnaFusionPartner p = partnerFor("3", value);
		if (p != null) {
			p.setChromosom(value);
		}
	}

	/** MTB-136: position of the 3' partner, for the form. */
	public Long getPartner3Position() {
		DnaFusionPartner p = partner("3");
		return p == null ? null : p.getPosition();
	}

	public void setPartner3Position(Long value) {
		DnaFusionPartner p = partnerFor("3", value);
		if (p != null) {
			p.setPosition(value);
		}
	}

	/** MTB-136: gen of the 3' partner, for the form. */
	public String getPartner3Gen() {
		DnaFusionPartner p = partner("3");
		return p == null ? null : p.getGen();
	}

	public void setPartner3Gen(String value) {
		DnaFusionPartner p = partnerFor("3", value);
		if (p != null) {
			p.setGen(value);
		}
	}
}
