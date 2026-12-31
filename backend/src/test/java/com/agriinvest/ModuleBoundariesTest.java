package com.agriinvest;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModuleBoundariesTest {

	private final ApplicationModules modules = ApplicationModules.of(AgriInvestApplication.class);

	@Test
	void modulesRespectTheirBoundaries() {
		modules.verify();
	}

	@Test
	void sharedIsOpenToAllModules() {
		assertThat(modules.getModuleByName("shared"))
				.hasValueSatisfying(shared -> assertThat(shared.isOpen()).isTrue());
	}
}
