package de.example.notes.mtbdiagnosis.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class EpisodeNotFoundException extends RuntimeException {

	public EpisodeNotFoundException(Long pk) {
		super("Molekulares Tumorboard (MTB episode of care) " + pk + " not found");
	}
}
