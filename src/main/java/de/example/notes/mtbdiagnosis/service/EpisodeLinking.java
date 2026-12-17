package de.example.notes.mtbdiagnosis.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * MTB-122: at start-up, links every diagnosis stored before MTB-122 to an episode of care of its patient (one new
 * episode per patient when it has none). Runs before {@link SampleData}. Changes nothing else of the diagnoses.
 */
@Component
@Order(0)
public class EpisodeLinking implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(EpisodeLinking.class);

	private final EpisodeService episodes;

	public EpisodeLinking(EpisodeService episodes) {
		this.episodes = episodes;
	}

	@Override
	public void run(ApplicationArguments args) {
		int linked = episodes.linkDiagnosesWithoutEpisode();
		if (linked > 0) {
			log.info("Linked {} diagnosis/diagnoses stored without episode of care to an episode of their patient", linked);
		}
	}
}
