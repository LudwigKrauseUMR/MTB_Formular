package de.example.notes.mtbdiagnosis.domain.tumorboard;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import de.example.notes.mtbdiagnosis.domain.MtbPatient;

/**
 * Table {@code mtb_episode_of_care}: class {@code MTB_EpisodeOfCare} of the MII MTB logical model (MTB-121). All columns are
 * optional. MTB-122: the episode is the main input; its first-degree parts are saved with it (cascade).
 */
@Entity
@Table(name = "mtb_episode_of_care")
public class EpisodeOfCare {

	@Id
	@GeneratedValue
	private Long pk;

	/** Part of the patient (mtb_patient); null when not linked. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "patient_pk")
	private MtbPatient patient;

	/** Model: Anmeldedatum: Datum. */
	@Column(name = "anmeldedatum")
	private LocalDate anmeldedatum;

	/** MTB-122: first-degree parts ({@code Einwilligung} rows whose {@code episode_of_care_pk} is this episode). */
	@OneToMany(mappedBy = "episodeOfCare", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Einwilligung> einwilligungen = new ArrayList<>();

	/** MTB-122: first-degree parts ({@code Vortherapie} rows whose {@code episode_of_care_pk} is this episode). */
	@OneToMany(mappedBy = "episodeOfCare", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Vortherapie> vortherapien = new ArrayList<>();

	/** MTB-122: first-degree parts ({@code Ecog} rows whose {@code episode_of_care_pk} is this episode). */
	@OneToMany(mappedBy = "episodeOfCare", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Ecog> ecogs = new ArrayList<>();

	/** MTB-122: first-degree parts ({@code Probe} rows whose {@code episode_of_care_pk} is this episode). */
	@OneToMany(mappedBy = "episodeOfCare", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Probe> proben = new ArrayList<>();

	/** MTB-122: first-degree parts ({@code MolekularPathologieBefund} rows whose {@code episode_of_care_pk} is this episode). */
	@OneToMany(mappedBy = "episodeOfCare", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<MolekularPathologieBefund> molekularPathologieBefunde = new ArrayList<>();

	/** MTB-122: first-degree parts ({@code NgsBericht} rows whose {@code episode_of_care_pk} is this episode). */
	@OneToMany(mappedBy = "episodeOfCare", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<NgsBericht> ngsBerichte = new ArrayList<>();

	/** MTB-122: first-degree parts ({@code BeschlussTherapieplan} rows whose {@code episode_of_care_pk} is this episode). */
	@OneToMany(mappedBy = "episodeOfCare", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<BeschlussTherapieplan> beschluesse = new ArrayList<>();

	/** MTB-122: first-degree parts ({@code Followup} rows whose {@code episode_of_care_pk} is this episode). */
	@OneToMany(mappedBy = "episodeOfCare", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("pk")
	private List<Followup> followups = new ArrayList<>();

	public Long getPk() {
		return pk;
	}

	public MtbPatient getPatient() {
		return patient;
	}

	public void setPatient(MtbPatient patient) {
		this.patient = patient;
	}

	public LocalDate getAnmeldedatum() {
		return anmeldedatum;
	}

	public void setAnmeldedatum(LocalDate anmeldedatum) {
		this.anmeldedatum = anmeldedatum;
	}

	public List<Einwilligung> getEinwilligungen() {
		return einwilligungen;
	}

	public List<Vortherapie> getVortherapien() {
		return vortherapien;
	}

	public List<Ecog> getEcogs() {
		return ecogs;
	}

	public List<Probe> getProben() {
		return proben;
	}

	public List<MolekularPathologieBefund> getMolekularPathologieBefunde() {
		return molekularPathologieBefunde;
	}

	public List<NgsBericht> getNgsBerichte() {
		return ngsBerichte;
	}

	public List<BeschlussTherapieplan> getBeschluesse() {
		return beschluesse;
	}

	public List<Followup> getFollowups() {
		return followups;
	}
}
