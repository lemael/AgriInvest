package com.agriinvest.livestock.web;

import java.util.UUID;

import com.agriinvest.auth.AccountSummary;
import com.agriinvest.livestock.MortalityDeclaration;
import com.agriinvest.livestock.MortalityRecordSummary;
import com.agriinvest.livestock.MortalityService;
import com.agriinvest.shared.pagination.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Déclarations de mortalité de l'entreprise connectée. */
@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('COMPANY')")
class MortalityController {

	private final MortalityService mortality;

	MortalityController(MortalityService mortality) {
		this.mortality = mortality;
	}

	@PostMapping("/animal-batches/{batchId}/mortality-records")
	@ResponseStatus(HttpStatus.CREATED)
	MortalityRecordSummary declare(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID batchId,
			@Valid @RequestBody MortalityDeclaration declaration) {
		return mortality.declare(account.id(), batchId, declaration);
	}

	@GetMapping("/animal-batches/{batchId}/mortality-records")
	PageResponse<MortalityRecordSummary> list(@AuthenticationPrincipal AccountSummary account,
			@PathVariable UUID batchId, @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return mortality.list(account.id(), batchId, page, size);
	}

	@PutMapping("/mortality-records/{id}/confirmed-cause")
	MortalityRecordSummary confirmCause(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id,
			@Valid @RequestBody ConfirmedCauseRequest request) {
		return mortality.confirmCause(account.id(), id, request.confirmedCause());
	}

	@PostMapping("/mortality-records/{id}/cancel")
	MortalityRecordSummary cancel(@AuthenticationPrincipal AccountSummary account, @PathVariable UUID id) {
		return mortality.cancel(account.id(), id);
	}
}
