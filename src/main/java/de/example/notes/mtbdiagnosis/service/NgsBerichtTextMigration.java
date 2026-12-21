package de.example.notes.mtbdiagnosis.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * MTB-131: at start-up, moves the simple texts of NGS-Berichte stored before to the Bemerkung of their structured part
 * ({@link NgsBerichtService#moveTextsToParts}). Runs before {@link SampleData}, which completes the samples.
 */
@Component
@Order(0)
public class NgsBerichtTextMigration implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(NgsBerichtTextMigration.class);

	private final NgsBerichtService ngsBerichte;

	public NgsBerichtTextMigration(NgsBerichtService ngsBerichte) {
		this.ngsBerichte = ngsBerichte;
	}

	@Override
	public void run(ApplicationArguments args) {
		int moved = ngsBerichte.moveTextsToParts();
		if (moved > 0) {
			log.info("Moved {} text(s) of stored NGS-Berichte to the Bemerkung of their structured part", moved);
		}
	}
}
