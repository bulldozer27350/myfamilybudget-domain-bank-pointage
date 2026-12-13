package com.moe.myfamilybudget.domain.bankpointage.model;

import java.time.Instant;

/**
 * Réglages de synchronisation automatique Enable Banking (EB-07) et échéance
 * du consentement DSP2 courant (EB-08).
 */
public record EnableBankingSyncSettings(
        boolean syncOnStartup,
        boolean periodicSyncEnabled,
        int periodicSyncIntervalHours,
        Instant consentExpiresAt) {

    public static final int DEFAULT_INTERVAL_HOURS = 6;

    public static EnableBankingSyncSettings defaults() {
        return new EnableBankingSyncSettings(false, true, DEFAULT_INTERVAL_HOURS, null);
    }

    public EnableBankingSyncSettings {
        if (periodicSyncIntervalHours < 1) {
            periodicSyncIntervalHours = DEFAULT_INTERVAL_HOURS;
        }
    }
}
