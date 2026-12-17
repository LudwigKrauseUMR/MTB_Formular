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
 * Table {@code mtb_antwort_kostenuebernahme}: class {@code MTB_Antwort_Kostenuebernahme} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_antwort_kostenuebernahme")
public class AntwortKostenuebernahme {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_Followup; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "followup_pk")
	private Followup followup;

	/** Model: Datum: Datum. */
	@Column(name = "datum")
	private LocalDate datum;

	/** Model: Antrag: Zeichenkette. */
	@Column(name = "antrag")
	private String antrag;

	/** Model: Status: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "status_code")),
			@AttributeOverride(name = "display", column = @Column(name = "status_display")),
			@AttributeOverride(name = "system", column = @Column(name = "status_system")),
			@AttributeOverride(name = "version", column = @Column(name = "status_version")) })
	private CodingValue status;

	/** Model: Grund: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "grund_code")),
			@AttributeOverride(name = "display", column = @Column(name = "grund_display")),
			@AttributeOverride(name = "system", column = @Column(name = "grund_system")),
			@AttributeOverride(name = "version", column = @Column(name = "grund_version")) })
	private CodingValue grund;

	public Long getPk() {
		return pk;
	}

	public Followup getFollowup() {
		return followup;
	}

	public void setFollowup(Followup followup) {
		this.followup = followup;
	}

	public LocalDate getDatum() {
		return datum;
	}

	public void setDatum(LocalDate datum) {
		this.datum = datum;
	}

	public String getAntrag() {
		return antrag;
	}

	public void setAntrag(String antrag) {
		this.antrag = antrag;
	}

	public CodingValue getStatus() {
		return status;
	}

	public void setStatus(CodingValue status) {
		this.status = status;
	}

	public CodingValue getGrund() {
		return grund;
	}

	public void setGrund(CodingValue grund) {
		this.grund = grund;
	}
}
