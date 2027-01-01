package com.agriinvest.company.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.company.CompanyReview;
import com.agriinvest.company.CompanyVerificationService;
import com.agriinvest.company.VerificationStatus;
import com.agriinvest.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Vérification des entreprises par un administrateur. */
@RestController
@RequestMapping("/api/v1/admin/companies")
@PreAuthorize("hasRole('ADMIN')")
class CompanyVerificationController {

	private final CompanyVerificationService verifications;

	CompanyVerificationController(CompanyVerificationService verifications) {
		this.verifications = verifications;
	}

	@GetMapping
	PageResponse<CompanyReview> list(@RequestParam(defaultValue = "PENDING") VerificationStatus status,
			@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return verifications.list(status, page, size);
	}

	@GetMapping("/{id}")
	CompanyReview read(@PathVariable UUID id) {
		return verifications.find(id);
	}

	@PostMapping("/{id}/approve")
	CompanyReview approve(@PathVariable UUID id, @Valid @RequestBody ApprovalRequest request,
			@AuthenticationPrincipal AccountSummary administrator) {
		return verifications.approve(id, request.version(), administrator.id());
	}

	@PostMapping("/{id}/reject")
	CompanyReview reject(@PathVariable UUID id, @Valid @RequestBody CompanyRejectionRequest request,
			@AuthenticationPrincipal AccountSummary administrator) {
		return verifications.reject(id, request.version(), request.reason().strip(), administrator.id());
	}
}
