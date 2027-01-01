package com.agriinvest.investor;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.agriinvest.company.CompanyService;
import com.agriinvest.company.VerifiedCompany;
import com.agriinvest.investor.domain.CompanySubscription;
import com.agriinvest.investor.persistence.CompanySubscriptionRepository;
import com.agriinvest.shared.pagination.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Abonnements aux entreprises. Une entreprise connaît son nombre d'abonnés, jamais leur identité (ADR-0013). */
@Service
public class SubscriptionService {

	private static final Sort LATEST_FIRST = Sort.by("createdAt", "id").descending();

	private final CompanySubscriptionRepository subscriptions;
	private final CompanyService companies;

	SubscriptionService(CompanySubscriptionRepository subscriptions, CompanyService companies) {
		this.subscriptions = subscriptions;
		this.companies = companies;
	}

	@Transactional
	public void subscribe(UUID accountId, UUID companyId) {
		companies.findVerified(companyId);
		subscriptions.insertIfAbsent(accountId, companyId, Instant.now());
	}

	/** Reste possible si l'entreprise n'est plus vérifiée. */
	@Transactional
	public void unsubscribe(UUID accountId, UUID companyId) {
		subscriptions.deleteByAccountIdAndCompanyId(accountId, companyId);
	}

	@Transactional(readOnly = true)
	public boolean isSubscribed(UUID accountId, UUID companyId) {
		companies.findVerified(companyId);
		return subscriptions.existsByAccountIdAndCompanyId(accountId, companyId);
	}

	/**
	 * Une entreprise qui n'est plus vérifiée est masquée, et revient si elle l'est à nouveau.
	 * {@code REPEATABLE_READ} garantit que les abonnements et les entreprises sont lus dans le même état de la base.
	 */
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public PageResponse<FollowedCompany> list(UUID accountId, int page, int size) {
		var found = subscriptions.findByAccountIdAndCompanyIdIn(accountId, companies.findVerifiedIds(null, null),
				PageRequest.of(page, size, LATEST_FIRST));
		var companiesById = companies.findVerified(found.map(CompanySubscription::getCompanyId).toSet()).stream()
				.collect(Collectors.toMap(VerifiedCompany::id, Function.identity()));
		return PageResponse.of(found, subscription -> new FollowedCompany(subscription.getCreatedAt(),
				companiesById.get(subscription.getCompanyId())));
	}

	@Transactional(readOnly = true)
	public long countSubscribers(UUID companyAccountId) {
		return subscriptions.countByCompanyId(companies.findByAccount(companyAccountId).id());
	}
}
