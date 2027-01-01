package com.agriinvest.shared.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.ZoneId;

import com.agriinvest.IntegrationTest;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Le serveur est en UTC : sans cela, la date du jour serait refusée entre minuit et 1 h au Cameroun. */
@IntegrationTest
class BusinessClockIT {

	private static final ZoneId CAMEROON = ZoneId.of("Africa/Douala");

	@Autowired
	Clock clock;

	@Autowired
	ValidatorFactory validators;

	@Test
	void todayIsTheDateInCameroon() {
		assertThat(clock.getZone()).isEqualTo(CAMEROON);
		assertThat(validators.getClockProvider().getClock().getZone()).isEqualTo(CAMEROON);
	}
}
