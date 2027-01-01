package com.agriinvest.project.persistence;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;

import com.agriinvest.project.CatalogFilter;
import com.agriinvest.project.ProjectStatus;
import com.agriinvest.project.domain.Project;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

/** Recherche du catalogue. Le secteur et la région sont déjà appliqués à {@code companyIds}. */
public final class PublishedProjects {

	private PublishedProjects() {
	}

	public static Specification<Project> matching(CatalogFilter filter, Collection<UUID> companyIds) {
		return (project, query, criteria) -> {
			var terms = project.get("loanTerms");
			var conditions = new ArrayList<Predicate>();
			conditions.add(criteria.equal(project.get("status"), ProjectStatus.PUBLISHED));
			conditions.add(project.get("companyId").in(companyIds));
			// Un projet entièrement financé n'accepte plus de demande.
			conditions.add(criteria.lessThan(project.<BigDecimal>get("fundedAmount"), terms.<BigDecimal>get("amount")));
			if (filter.companyId() != null) {
				conditions.add(criteria.equal(project.get("companyId"), filter.companyId()));
			}
			if (filter.minAmount() != null) {
				conditions.add(criteria.greaterThanOrEqualTo(terms.get("amount"), filter.minAmount()));
			}
			if (filter.maxAmount() != null) {
				conditions.add(criteria.lessThanOrEqualTo(terms.get("amount"), filter.maxAmount()));
			}
			if (filter.maxDurationMonths() != null) {
				conditions.add(criteria.lessThanOrEqualTo(terms.get("durationMonths"), filter.maxDurationMonths()));
			}
			if (filter.repaymentMode() != null) {
				conditions.add(criteria.equal(terms.get("repaymentMode"), filter.repaymentMode()));
			}
			return criteria.and(conditions.toArray(Predicate[]::new));
		};
	}
}
