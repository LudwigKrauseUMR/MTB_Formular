package de.example.notes.mtbdiagnosis.domain.tumorboard;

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
 * Table {@code mtb_rna_fusion_partner}: class {@code RNA_Fusion_Partner} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_rna_fusion_partner")
public class RnaFusionPartner {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of RNA_Fusion; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "rna_fusion_pk")
	private RnaFusion rnaFusion;

	/** MTB-136: the side of the partner in the fusion, "5" (5') or "3" (3'). */
	@Column(name = "seite", length = 1)
	private String seite;

	/** Model: RNA_Fusion_Partner_Strand: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "strand_code")),
			@AttributeOverride(name = "display", column = @Column(name = "strand_display")),
			@AttributeOverride(name = "system", column = @Column(name = "strand_system")),
			@AttributeOverride(name = "version", column = @Column(name = "strand_version")) })
	private CodingValue strand;

	/** Model: RNA_Fusion_Partner_Transcript_Position: Zähler. */
	@Column(name = "transcript_position")
	private Long transcriptPosition;

	/** Model: RNA_Fusion_Partner_Exon_ID: Zeichenkette. */
	@Column(name = "exon_id")
	private String exonId;

	/** Model: RNA_Fusion_Partner_Transcript_ID: Zeichenkette. */
	@Column(name = "transcript_id")
	private String transcriptId;

	/** Model: RNA_Fusion_Partner_Gen: Zeichenkette. */
	@Column(name = "gen")
	private String gen;

	public Long getPk() {
		return pk;
	}

	public RnaFusion getRnaFusion() {
		return rnaFusion;
	}

	public void setRnaFusion(RnaFusion rnaFusion) {
		this.rnaFusion = rnaFusion;
	}

	public CodingValue getStrand() {
		return strand;
	}

	public void setStrand(CodingValue strand) {
		this.strand = strand;
	}

	public Long getTranscriptPosition() {
		return transcriptPosition;
	}

	public void setTranscriptPosition(Long transcriptPosition) {
		this.transcriptPosition = transcriptPosition;
	}

	public String getExonId() {
		return exonId;
	}

	public void setExonId(String exonId) {
		this.exonId = exonId;
	}

	public String getTranscriptId() {
		return transcriptId;
	}

	public void setTranscriptId(String transcriptId) {
		this.transcriptId = transcriptId;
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
		return gen == null && transcriptId == null && exonId == null && transcriptPosition == null && strand == null;
	}
}
