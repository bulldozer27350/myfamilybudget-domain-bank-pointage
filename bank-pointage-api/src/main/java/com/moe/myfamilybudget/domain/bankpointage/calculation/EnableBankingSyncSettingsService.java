package com.moe.myfamilybudget.domain.bankpointage.calculation;

import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncSettings;

import java.time.Instant;

/**
 * Service de lecture/écriture des réglages de synchronisation automatique Enable
 * Banking (EB-07) et de suivi de l'échéance du consentement DSP2 (EB-08).
 */
public interface EnableBankingSyncSettingsService {

    EnableBankingSyncSettings getSettings();

    EnableBankingSyncSettings updateSchedule(
            boolean syncOnStartup,
            boolean periodicSyncEnabled,
            int periodicSyncIntervalHours);

    void recordConsentExpiresAt(Instant consentExpiresAt);
}
