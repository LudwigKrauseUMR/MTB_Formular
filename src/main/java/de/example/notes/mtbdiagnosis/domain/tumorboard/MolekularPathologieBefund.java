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
 * Table {@code mtb_molekular_pathologie_befund}: class {@code Molekular_Pathologie_Befund} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_molekular_pathologie_befund")
public class MolekularPathologieBefund {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_EpisodeOfCare; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "episode_of_care_pk")
	private EpisodeOfCare episodeOfCare;

	/** Model: Art_Diagnostik: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "art_diagnostik_code")),
			@AttributeOverride(name = "display", column = @Column(name = "art_diagnostik_display")),
			@AttributeOverride(name = "system", column = @Column(name = "art_diagnostik_system")),
			@AttributeOverride(name = "version", column = @Column(name = "art_diagnostik_version")) })
	private CodingValue artDiagnostik;

	public Long getPk() {
		return pk;
	}

	public EpisodeOfCare getEpisodeOfCare() {
		return episodeOfCare;
	}

	public void setEpisodeOfCare(EpisodeOfCare episodeOfCare) {
		this.episodeOfCare = episodeOfCare;
	}

	public CodingValue getArtDiagnostik() {
		return artDiagnostik;
	}

	public void setArtDiagnostik(CodingValue artDiagnostik) {
		this.artDiagnostik = artDiagnostik;
	}
}
