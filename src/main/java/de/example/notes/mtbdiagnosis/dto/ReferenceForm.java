package de.example.notes.mtbdiagnosis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Form counterpart of the MV64e {@code Reference}. */
public class ReferenceForm {

	@NotBlank(message = "ID is required")
	@Size(max = 255)
	private String id;

	@Size(max = 255)
	private String display;

	@Size(max = 255)
	private String system;

	@Size(max = 255)
	private String type;

	public ReferenceForm() {
	}

	public ReferenceForm(String id, String display, String system, String type) {
		this.id = id;
		this.display = display;
		this.system = system;
		this.type = type;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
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

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}
}
