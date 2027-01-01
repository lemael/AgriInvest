package com.agriinvest.livestock.domain;

import com.agriinvest.livestock.FarmingType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

/** Liste commune, remplie par les migrations. */
@Entity
public class AnimalSpecies {

	@Id
	private String code;

	private String name;

	@Enumerated(EnumType.STRING)
	private FarmingType farmingType;

	protected AnimalSpecies() {
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	public FarmingType getFarmingType() {
		return farmingType;
	}
}
