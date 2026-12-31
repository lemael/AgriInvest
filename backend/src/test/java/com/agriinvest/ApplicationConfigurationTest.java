package com.agriinvest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

class ApplicationConfigurationTest {

	private final Properties configuration = load("application.yml");

	@Test
	void listensOnPort8081() {
		assertThat(configuration.get("server.port")).isEqualTo(8081);
	}

	@Test
	void hibernateNeverModifiesTheSchema() {
		assertThat(configuration.get("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
	}

	@Test
	void storesDatesInUtc() {
		assertThat(configuration.get("spring.jpa.properties.hibernate.jdbc.time_zone")).isEqualTo("UTC");
	}

	@Test
	void refusesMisnamedMigrationsInsteadOfIgnoringThem() {
		assertThat(configuration.get("spring.flyway.validate-migration-naming")).isEqualTo(true);
	}

	private static Properties load(String file) {
		var factory = new YamlPropertiesFactoryBean();
		factory.setResources(new ClassPathResource(file));
		return factory.getObject();
	}
}
