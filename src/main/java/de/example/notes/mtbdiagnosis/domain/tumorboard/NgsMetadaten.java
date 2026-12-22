package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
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

	/** MTB-135: free text; holds the simple text "NGS-Metadaten" entered before. */
	@Column(name = "bemerkung", length = 4000)
	private String bemerkung;

	/** MTB-135: the {@code Sequenzierkit} entries of this NGS_Metadaten. */
	@OneToMany(mappedBy = "ngsMetadaten", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Sequenzierkit> sequenzierkits = new ArrayList<>();

	/** MTB-135: the {@code LibraryPraeparationskit} entries of this NGS_Metadaten. */
	@OneToMany(mappedBy = "ngsMetadaten", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<LibraryPraeparationskit> libraryPraeparationskits = new ArrayList<>();

	/** MTB-135: the {@code Sequenziergeraet} entries of this NGS_Metadaten. */
	@OneToMany(mappedBy = "ngsMetadaten", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Sequenziergeraet> sequenziergeraete = new ArrayList<>();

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

	public String getBemerkung() {
		return bemerkung;
	}

	public void setBemerkung(String bemerkung) {
		this.bemerkung = bemerkung;
	}

	/** MTB-135: the code of Art_Sequenzierung, for the form; the FHIR export adds its code system. */
	public String getArtSequenzierungCode() {
		return artSequenzierung == null ? null : artSequenzierung.getCode();
	}

	public void setArtSequenzierungCode(String code) {
		this.artSequenzierung = code == null ? null : new CodingValue(code, null, null, null);
	}

	public List<Sequenzierkit> getSequenzierkits() {
		return sequenzierkits;
	}

	public List<LibraryPraeparationskit> getLibraryPraeparationskits() {
		return libraryPraeparationskits;
	}

	public List<Sequenziergeraet> getSequenziergeraete() {
		return sequenziergeraete;
	}
}
