package com.agriinvest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/** Les comptes viennent du module auth : l'utilisateur par défaut de Spring Security est désactivé. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class AgriInvestApplication {

	public static void main(String[] args) {
		SpringApplication.run(AgriInvestApplication.class, args);
	}
}
