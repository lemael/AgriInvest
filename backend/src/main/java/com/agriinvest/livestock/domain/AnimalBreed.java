package com.agriinvest.livestock.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Liste commune, remplie par les migrations. Une race appartient à une seule espèce. */
@Entity
public class AnimalBreed {

	@Id
	private String code;

	private String speciesCode;

	private String name;

	protected AnimalBreed() {
	}

	public String getCode() {
		return code;
	}

	public String getSpeciesCode() {
		return speciesCode;
	}

	public String getName() {
		return name;
	}
}
