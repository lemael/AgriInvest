package com.agriinvest;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class DatabaseMigrationIT {

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void appliesEveryMigrationToAnEmptyDatabase() {
		var results = jdbc.queryForList("select success from flyway_schema_history", Boolean.class);

		assertThat(results).isNotEmpty().containsOnly(true);
	}

	@Test
	void runsTheContentOfTheMigrations() {
		var comment = jdbc.queryForObject("select obj_description('public'::regnamespace, 'pg_namespace')", String.class);

		assertThat(comment).isEqualTo("AgriInvest");
	}
}
