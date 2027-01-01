package com.agriinvest.livestock;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

public enum ProductionType {
	/** En pièces. */
	EGGS(EnumSet.of(FarmingType.POULTRY)),
	/** En litres. */
	MILK(EnumSet.of(FarmingType.CATTLE, FarmingType.GOAT, FarmingType.SHEEP)),
	/** Pesée : poids moyen et nombre d'animaux prêts à vendre. */
	WEIGHING(EnumSet.allOf(FarmingType.class));

	private final Set<FarmingType> farmingTypes;

	ProductionType(Set<FarmingType> farmingTypes) {
		this.farmingTypes = farmingTypes;
	}

	/** Vrai si au moins un de ces types d'élevage donne cette production. */
	boolean comesFrom(Collection<FarmingType> types) {
		return types.stream().anyMatch(farmingTypes::contains);
	}
}
