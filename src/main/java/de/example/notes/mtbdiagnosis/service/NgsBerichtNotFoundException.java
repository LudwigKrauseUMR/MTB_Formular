package de.example.notes.mtbdiagnosis.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** MTB-131: the Molekulares Tumorboard has no NGS-Bericht with this key. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class NgsBerichtNotFoundException extends RuntimeException {

	public NgsBerichtNotFoundException(Long episodePk, Long berichtPk) {
		super("Molekulares Tumorboard " + episodePk + " has no NGS-Bericht " + berichtPk);
	}
}
