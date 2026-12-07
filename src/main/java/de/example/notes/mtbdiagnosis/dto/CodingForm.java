package de.example.notes.mtbdiagnosis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Form counterpart of the MV64e {@code Coding}. */
public class CodingForm {

	@NotBlank(message = "Code is required")
	@Size(max = 255)
	private String code;

	@Size(max = 255)
	private String display;

	@Size(max = 255)
	private String system;

	@Size(max = 255)
	private String version;

	public CodingForm() {
	}

	public CodingForm(String code, String display, String system, String version) {
		this.code = code;
		this.display = display;
		this.system = system;
		this.version = version;
	}

	public static CodingForm withSystem(String system) {
		return new CodingForm(null, null, system, null);
	}

	/** True when the user did not enter any value (the prefilled system alone does not count). */
	public boolean isBlank() {
		return isEmpty(code) && isEmpty(display) && isEmpty(version);
	}

	private static boolean isEmpty(String s) {
		return s == null || s.isBlank();
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public String getDisplay() {
		return display;
	}

	public void setDisplay(String display) {
		this.display = display;
	}

	public String getSystem() {
		return system;
	}

	public void setSystem(String system) {
		this.system = system;
	}

	public String getVersion() {
		return version;
	}

	public void setVersion(String version) {
		this.version = version;
	}
}
