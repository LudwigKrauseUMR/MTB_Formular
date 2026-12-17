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
 * Table {@code mtb_response_befund}: class {@code Response_Befund} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_response_befund")
public class ResponseBefund {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of MTB_Systemische_Therapie; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "systemische_therapie_pk")
	private SystemischeTherapie systemischeTherapie;

	/** Model: Response_Beurteilung: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "response_beurteilung_code")),
			@AttributeOverride(name = "display", column = @Column(name = "response_beurteilung_display")),
			@AttributeOverride(name = "system", column = @Column(name = "response_beurteilung_system")),
			@AttributeOverride(name = "version", column = @Column(name = "response_beurteilung_version")) })
	private CodingValue responseBeurteilung;

	/** Model: Beurteilungsmethode: Kode. */
	@Embedded
	@AttributeOverrides({
			@AttributeOverride(name = "code", column = @Column(name = "beurteilungsmethode_code")),
			@AttributeOverride(name = "display", column = @Column(name = "beurteilungsmethode_display")),
			@AttributeOverride(name = "system", column = @Column(name = "beurteilungsmethode_system")),
			@AttributeOverride(name = "version", column = @Column(name = "beurteilungsmethode_version")) })
	private CodingValue beurteilungsmethode;

	/** Model: Zeitpunkt: Datum. */
	@Column(name = "zeitpunkt")
	private LocalDate zeitpunkt;

	public Long getPk() {
		return pk;
	}

	public SystemischeTherapie getSystemischeTherapie() {
		return systemischeTherapie;
	}

	public void setSystemischeTherapie(SystemischeTherapie systemischeTherapie) {
		this.systemischeTherapie = systemischeTherapie;
	}

	public CodingValue getResponseBeurteilung() {
		return responseBeurteilung;
	}

	public void setResponseBeurteilung(CodingValue responseBeurteilung) {
		this.responseBeurteilung = responseBeurteilung;
	}

	public CodingValue getBeurteilungsmethode() {
		return beurteilungsmethode;
	}

	public void setBeurteilungsmethode(CodingValue beurteilungsmethode) {
		this.beurteilungsmethode = beurteilungsmethode;
	}

	public LocalDate getZeitpunkt() {
		return zeitpunkt;
	}

	public void setZeitpunkt(LocalDate zeitpunkt) {
		this.zeitpunkt = zeitpunkt;
	}
}
