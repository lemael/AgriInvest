package com.agriinvest.shared.time;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.validation.autoconfigure.ValidationConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * La date du jour est celle du Cameroun, même si le serveur est en UTC. Utiliser cette horloge pour
 * toute date saisie ou affichée.
 */
@Configuration(proxyBeanMethods = false)
class BusinessClockConfiguration {

	@Bean
	Clock businessClock() {
		return Clock.system(ZoneId.of("Africa/Douala"));
	}

	/** Les contraintes comme {@code @PastOrPresent} utilisent la même horloge. */
	@Bean
	ValidationConfigurationCustomizer businessClockValidation(Clock businessClock) {
		return configuration -> configuration.clockProvider(() -> businessClock);
	}
}
