package de.example.notes.mtbdiagnosis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Persistent form of the MV64e {@code Coding} (code, display, system, version). */
@Embeddable
public class CodingValue {

	@Column(name = "coding_code")
	private String code;

	@Column(name = "coding_display")
	private String display;

	@Column(name = "coding_system")
	private String system;

	@Column(name = "coding_version")
	private String version;

	protected CodingValue() {
	}

	public CodingValue(String code, String display, String system, String version) {
		this.code = code;
		this.display = display;
		this.system = system;
		this.version = version;
	}

	public String getCode() {
		return code;
	}

	public String getDisplay() {
		return display;
	}

	public String getSystem() {
		return system;
	}

	public String getVersion() {
		return version;
	}
}
