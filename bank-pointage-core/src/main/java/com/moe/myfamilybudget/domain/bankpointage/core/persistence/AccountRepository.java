package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de {@link AccountEntity} (CPT-01). */
@Repository
public interface AccountRepository extends JpaRepository<AccountEntity, String> {
}
