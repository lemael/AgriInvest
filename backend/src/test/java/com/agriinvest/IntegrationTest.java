package com.agriinvest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;

/**
 * Démarre l'application complète sur un PostgreSQL jetable. Les tests qui portent cette annotation
 * partagent la même application et la même base, ce qui évite de les redémarrer pour chaque classe.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
		"agriinvest.administrator.email=" + TestBrowser.ADMIN_EMAIL,
		"agriinvest.administrator.password=" + TestBrowser.PASSWORD})
@Import(PostgresTestConfiguration.class)
public @interface IntegrationTest {
}
