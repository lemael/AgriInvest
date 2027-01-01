package com.agriinvest.shared.pagination;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/** Format commun des listes paginées de l'API. La première page porte le numéro 0. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems) {

	public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
		return new PageResponse<>(page.stream().map(mapper).toList(), page.getNumber(), page.getSize(),
				page.getTotalElements());
	}
}
