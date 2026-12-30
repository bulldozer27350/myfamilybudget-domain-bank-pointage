package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de {@link EnableBankingAccountLinkEntity} (CPT-07). */
@Repository
public interface EnableBankingAccountLinkRepository extends JpaRepository<EnableBankingAccountLinkEntity, String> {

    Optional<EnableBankingAccountLinkEntity> findByWorkspaceIdAndEnableBankingLabel(UUID workspaceId, String enableBankingLabel);
}
