package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EnableBankingSyncSettingsRepository extends JpaRepository<EnableBankingSyncSettingsEntity, Long> {

    Optional<EnableBankingSyncSettingsEntity> findFirstByWorkspaceId(UUID workspaceId);
}
