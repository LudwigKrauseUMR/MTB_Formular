package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.time.LocalDate;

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
 * Table {@code mtb_ngs_metadaten}: class {@code NGS_Metadaten} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_ngs_metadaten")
public class NgsMetadaten {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of NGS_Bericht; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ngs_bericht_pk")
	private NgsBericht ngsBericht;

	/** Reference to Probe; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "probe_pk")
	private Probe probe;

	/** Model: Fragmentierung: Zeichenkette. */
	@Column(name = "fragmentierung")
	private String fragmentierung;

	/** Model: Art_Sequenzierung: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "art_sequenzierung_code")),
			@AttributeOverride(name = "display", column = @Column(name = "art_sequenzierung_display")),
			@AttributeOverride(name = "system", column = @Column(name = "art_sequenzierung_system")),
			@AttributeOverride(name = "version", column = @Column(name = "art_sequenzierung_version")) })
	private CodingValue artSequenzierung;

	/** Model: Erstellungsdatum: Datum. */
	@Column(name = "erstellungsdatum")
	private LocalDate erstellungsdatum;

	/** Model: Referenzgenom: Zeichenkette. */
	@Column(name = "referenzgenom")
	private String referenzgenom;

	/** Model: Pipeline: Zeichenkette. */
	@Column(name = "pipeline")
	private String pipeline;

	public Long getPk() {
		return pk;
	}

	public NgsBericht getNgsBericht() {
		return ngsBericht;
	}

	public void setNgsBericht(NgsBericht ngsBericht) {
		this.ngsBericht = ngsBericht;
	}

	public Probe getProbe() {
		return probe;
	}

	public void setProbe(Probe probe) {
		this.probe = probe;
	}

	public String getFragmentierung() {
		return fragmentierung;
	}

	public void setFragmentierung(String fragmentierung) {
		this.fragmentierung = fragmentierung;
	}

	public CodingValue getArtSequenzierung() {
		return artSequenzierung;
	}

	public void setArtSequenzierung(CodingValue artSequenzierung) {
		this.artSequenzierung = artSequenzierung;
	}

	public LocalDate getErstellungsdatum() {
		return erstellungsdatum;
	}

	public void setErstellungsdatum(LocalDate erstellungsdatum) {
		this.erstellungsdatum = erstellungsdatum;
	}

	public String getReferenzgenom() {
		return referenzgenom;
	}

	public void setReferenzgenom(String referenzgenom) {
		this.referenzgenom = referenzgenom;
	}

	public String getPipeline() {
		return pipeline;
	}

	public void setPipeline(String pipeline) {
		this.pipeline = pipeline;
	}
}
