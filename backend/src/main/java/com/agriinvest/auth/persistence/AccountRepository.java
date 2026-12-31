package com.agriinvest.auth.persistence;

import java.util.UUID;

import com.agriinvest.auth.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, UUID> {

	boolean existsByEmail(String email);
}
