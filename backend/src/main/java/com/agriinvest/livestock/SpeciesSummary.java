package com.agriinvest.livestock;

import java.util.List;

/** Espèce proposée par la plateforme, avec ses races. */
public record SpeciesSummary(String code, String name, FarmingType farmingType, List<BreedSummary> breeds) {

	public record BreedSummary(String code, String name) {
	}
}
