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
 * Table {@code mtb_publikation}: class {@code Publikation} of the MII MTB logical model (MTB-121). All columns are
 * optional; nothing writes them yet.
 */
@Entity
@Table(name = "mtb_publikation")
public class Publikation {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of Evidenz_Level; null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "evidenz_level_pk")
	private EvidenzLevel evidenzLevel;

	/** Model: Digital_class_Identifier: Zeichenkette. */
	@Column(name = "digital_object_identifier")
	private String digitalObjectIdentifier;

	/** Model: Pub_Med_Identifier: Zeichenkette. */
	@Column(name = "pub_med_identifier")
	private String pubMedIdentifier;

	public Long getPk() {
		return pk;
	}

	public EvidenzLevel getEvidenzLevel() {
		return evidenzLevel;
	}

	public void setEvidenzLevel(EvidenzLevel evidenzLevel) {
		this.evidenzLevel = evidenzLevel;
	}

	public String getDigitalObjectIdentifier() {
		return digitalObjectIdentifier;
	}

	public void setDigitalObjectIdentifier(String digitalObjectIdentifier) {
		this.digitalObjectIdentifier = digitalObjectIdentifier;
	}

	public String getPubMedIdentifier() {
		return pubMedIdentifier;
	}

	public void setPubMedIdentifier(String pubMedIdentifier) {
		this.pubMedIdentifier = pubMedIdentifier;
	}
}
