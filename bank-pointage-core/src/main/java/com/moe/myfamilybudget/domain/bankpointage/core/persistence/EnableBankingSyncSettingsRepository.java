package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EnableBankingSyncSettingsRepository extends JpaRepository<EnableBankingSyncSettingsEntity, Long> {
}
