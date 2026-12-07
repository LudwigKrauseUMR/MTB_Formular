package de.example.notes.mtbdiagnosis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Persistent form of the MV64e {@code Reference} (id, display, system, type). */
@Embeddable
public class ReferenceValue {

	@Column(name = "ref_id")
	private String id;

	@Column(name = "ref_display")
	private String display;

	@Column(name = "ref_system")
	private String system;

	@Column(name = "ref_type")
	private String type;

	protected ReferenceValue() {
	}

	public ReferenceValue(String id, String display, String system, String type) {
		this.id = id;
		this.display = display;
		this.system = system;
		this.type = type;
	}

	public String getId() {
		return id;
	}

	public String getDisplay() {
		return display;
	}

	public String getSystem() {
		return system;
	}

	public String getType() {
		return type;
	}
}
