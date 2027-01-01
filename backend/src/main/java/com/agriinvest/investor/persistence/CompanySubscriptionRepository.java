package com.agriinvest.investor.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

import com.agriinvest.investor.domain.CompanySubscription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

public interface CompanySubscriptionRepository extends JpaRepository<CompanySubscription, UUID> {

	/** Sans effet si l'abonnement existe déjà, même avec deux requêtes simultanées. */
	@Modifying
	@NativeQuery("insert into company_subscription (id, account_id, company_id, created_at) "
			+ "values (gen_random_uuid(), :accountId, :companyId, :createdAt) "
			+ "on conflict on constraint company_subscription_unique do nothing")
	void insertIfAbsent(UUID accountId, UUID companyId, Instant createdAt);

	void deleteByAccountIdAndCompanyId(UUID accountId, UUID companyId);

	boolean existsByAccountIdAndCompanyId(UUID accountId, UUID companyId);

	Page<CompanySubscription> findByAccountIdAndCompanyIdIn(UUID accountId, Collection<UUID> companyIds, Pageable page);

	long countByCompanyId(UUID companyId);
}
