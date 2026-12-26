package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de {@link EnableBankingAccountLinkEntity} (CPT-07). */
@Repository
public interface EnableBankingAccountLinkRepository extends JpaRepository<EnableBankingAccountLinkEntity, String> {
}
