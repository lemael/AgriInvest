package com.agriinvest.livestock;

import java.util.Collection;

public enum SaleProduct {
	/** Animaux d'un lot : la vente réduit son effectif. */
	ANIMALS(ProductionType.WEIGHING),
	/** En pièces. */
	EGGS(ProductionType.EGGS),
	/** En litres. */
	MILK(ProductionType.MILK);

	private final ProductionType production;

	SaleProduct(ProductionType production) {
		this.production = production;
	}

	boolean comesFrom(Collection<FarmingType> types) {
		return production.comesFrom(types);
	}
}
