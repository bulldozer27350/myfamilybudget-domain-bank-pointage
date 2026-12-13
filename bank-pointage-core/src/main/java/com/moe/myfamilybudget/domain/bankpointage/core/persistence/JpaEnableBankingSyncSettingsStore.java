package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncSettings;
import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingSyncSettingsStore;
import org.springframework.stereotype.Component;

/**
 * Implémentation JPA de {@link EnableBankingSyncSettingsStore} (ligne unique id=1).
 */
@Component
public class JpaEnableBankingSyncSettingsStore implements EnableBankingSyncSettingsStore {

    private static final long SINGLETON_ID = 1L;

    private final EnableBankingSyncSettingsRepository repository;

    public JpaEnableBankingSyncSettingsStore(EnableBankingSyncSettingsRepository repository) {
        this.repository = repository;
    }

    @Override
    public EnableBankingSyncSettings load() {
        return repository.findById(SINGLETON_ID)
                .map(e -> new EnableBankingSyncSettings(
                        e.isSyncOnStartup(),
                        e.isPeriodicSyncEnabled(),
                        e.getPeriodicSyncIntervalHours(),
                        e.getConsentExpiresAt()))
                .orElseGet(EnableBankingSyncSettings::defaults);
    }

    @Override
    public void save(EnableBankingSyncSettings settings) {
        repository.save(new EnableBankingSyncSettingsEntity(
                SINGLETON_ID,
                settings.syncOnStartup(),
                settings.periodicSyncEnabled(),
                settings.periodicSyncIntervalHours(),
                settings.consentExpiresAt()));
    }
}
