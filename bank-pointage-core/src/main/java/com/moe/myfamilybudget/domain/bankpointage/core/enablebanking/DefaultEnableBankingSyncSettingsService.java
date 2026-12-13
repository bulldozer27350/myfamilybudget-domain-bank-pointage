package com.moe.myfamilybudget.domain.bankpointage.core.enablebanking;

import com.moe.myfamilybudget.domain.bankpointage.calculation.EnableBankingSyncSettingsService;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncSettings;
import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingSyncSettingsStore;

import java.time.Instant;

/**
 * Implémentation pure (sans Spring) de {@link EnableBankingSyncSettingsService}.
 */
public class DefaultEnableBankingSyncSettingsService implements EnableBankingSyncSettingsService {

    private final EnableBankingSyncSettingsStore store;

    public DefaultEnableBankingSyncSettingsService(EnableBankingSyncSettingsStore store) {
        this.store = store;
    }

    @Override
    public EnableBankingSyncSettings getSettings() {
        return store.load();
    }

    @Override
    public EnableBankingSyncSettings updateSchedule(
            boolean syncOnStartup,
            boolean periodicSyncEnabled,
            int periodicSyncIntervalHours) {
        if (periodicSyncIntervalHours < 1 || periodicSyncIntervalHours > 168) {
            throw new IllegalArgumentException(
                    "L'intervalle de synchronisation périodique doit être compris entre 1 et 168 heures.");
        }
        EnableBankingSyncSettings current = store.load();
        EnableBankingSyncSettings updated = new EnableBankingSyncSettings(
                syncOnStartup,
                periodicSyncEnabled,
                periodicSyncIntervalHours,
                current.consentExpiresAt());
        store.save(updated);
        return updated;
    }

    @Override
    public void recordConsentExpiresAt(Instant consentExpiresAt) {
        EnableBankingSyncSettings current = store.load();
        EnableBankingSyncSettings updated = new EnableBankingSyncSettings(
                current.syncOnStartup(),
                current.periodicSyncEnabled(),
                current.periodicSyncIntervalHours(),
                consentExpiresAt);
        store.save(updated);
    }
}
