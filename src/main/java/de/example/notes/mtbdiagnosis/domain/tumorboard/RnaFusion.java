package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.util.List;
import java.util.ArrayList;
import de.example.notes.mtbdiagnosis.domain.CodingValue;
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

	/** MTB-136: free text, e.g. "keine nachgewiesen"; holds the simple text entered before MTB-136. */
	@Column(name = "bemerkung", length = 4000)
	private String bemerkung;

	/** MTB-136: the 5' and the 3' partner, at most one on each side ({@link RnaFusionPartner#getSeite()}). */
	@OneToMany(mappedBy = "rnaFusion", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<RnaFusionPartner> partner = new ArrayList<>();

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

	public String getBemerkung() {
		return bemerkung;
	}

	public void setBemerkung(String bemerkung) {
		this.bemerkung = bemerkung;
	}

	public List<RnaFusionPartner> getPartner() {
		return partner;
	}

	/** The partner on side {@code seite} ("5" or "3"), or null. */
	public RnaFusionPartner partner(String seite) {
		return partner.stream().filter(p -> seite.equals(p.getSeite())).findFirst().orElse(null);
	}

	/** The partner on side {@code seite} to store {@code value} in; created only for a value. */
	private RnaFusionPartner partnerFor(String seite, Object value) {
		RnaFusionPartner p = partner(seite);
		if (p == null && value != null) {
			p = new RnaFusionPartner();
			p.setRnaFusion(this);
			p.setSeite(seite);
			partner.add(p);
		}
		return p;
	}

	/** MTB-136: drops partners without any value, after the form was saved. */
	public void removeEmptyPartners() {
		partner.removeIf(RnaFusionPartner::isEmpty);
	}

	/** MTB-136: gen of the 5' partner, for the form. */
	public String getPartner5Gen() {
		RnaFusionPartner p = partner("5");
		return p == null ? null : p.getGen();
	}

	public void setPartner5Gen(String value) {
		RnaFusionPartner p = partnerFor("5", value);
		if (p != null) {
			p.setGen(value);
		}
	}

	/** MTB-136: transcriptId of the 5' partner, for the form. */
	public String getPartner5TranscriptId() {
		RnaFusionPartner p = partner("5");
		return p == null ? null : p.getTranscriptId();
	}

	public void setPartner5TranscriptId(String value) {
		RnaFusionPartner p = partnerFor("5", value);
		if (p != null) {
			p.setTranscriptId(value);
		}
	}

	/** MTB-136: exonId of the 5' partner, for the form. */
	public String getPartner5ExonId() {
		RnaFusionPartner p = partner("5");
		return p == null ? null : p.getExonId();
	}

	public void setPartner5ExonId(String value) {
		RnaFusionPartner p = partnerFor("5", value);
		if (p != null) {
			p.setExonId(value);
		}
	}

	/** MTB-136: transcriptPosition of the 5' partner, for the form. */
	public Long getPartner5TranscriptPosition() {
		RnaFusionPartner p = partner("5");
		return p == null ? null : p.getTranscriptPosition();
	}

	public void setPartner5TranscriptPosition(Long value) {
		RnaFusionPartner p = partnerFor("5", value);
		if (p != null) {
			p.setTranscriptPosition(value);
		}
	}

	/** MTB-136: strand of the 5' partner, for the form. */
	public String getPartner5Strand() {
		RnaFusionPartner p = partner("5");
		return p == null ? null : (p.getStrand() == null ? null : p.getStrand().getCode());
	}

	public void setPartner5Strand(String value) {
		RnaFusionPartner p = partnerFor("5", value);
		if (p != null) {
			p.setStrand(value == null ? null : new CodingValue(value, null, "http://www.sequenceontology.org", null));
		}
	}

	/** MTB-136: gen of the 3' partner, for the form. */
	public String getPartner3Gen() {
		RnaFusionPartner p = partner("3");
		return p == null ? null : p.getGen();
	}

	public void setPartner3Gen(String value) {
		RnaFusionPartner p = partnerFor("3", value);
		if (p != null) {
			p.setGen(value);
		}
	}

	/** MTB-136: transcriptId of the 3' partner, for the form. */
	public String getPartner3TranscriptId() {
		RnaFusionPartner p = partner("3");
		return p == null ? null : p.getTranscriptId();
	}

	public void setPartner3TranscriptId(String value) {
		RnaFusionPartner p = partnerFor("3", value);
		if (p != null) {
			p.setTranscriptId(value);
		}
	}

	/** MTB-136: exonId of the 3' partner, for the form. */
	public String getPartner3ExonId() {
		RnaFusionPartner p = partner("3");
		return p == null ? null : p.getExonId();
	}

	public void setPartner3ExonId(String value) {
		RnaFusionPartner p = partnerFor("3", value);
		if (p != null) {
			p.setExonId(value);
		}
	}

	/** MTB-136: transcriptPosition of the 3' partner, for the form. */
	public Long getPartner3TranscriptPosition() {
		RnaFusionPartner p = partner("3");
		return p == null ? null : p.getTranscriptPosition();
	}

	public void setPartner3TranscriptPosition(Long value) {
		RnaFusionPartner p = partnerFor("3", value);
		if (p != null) {
			p.setTranscriptPosition(value);
		}
	}

	/** MTB-136: strand of the 3' partner, for the form. */
	public String getPartner3Strand() {
		RnaFusionPartner p = partner("3");
		return p == null ? null : (p.getStrand() == null ? null : p.getStrand().getCode());
	}

	public void setPartner3Strand(String value) {
		RnaFusionPartner p = partnerFor("3", value);
		if (p != null) {
			p.setStrand(value == null ? null : new CodingValue(value, null, "http://www.sequenceontology.org", null));
		}
	}
}
