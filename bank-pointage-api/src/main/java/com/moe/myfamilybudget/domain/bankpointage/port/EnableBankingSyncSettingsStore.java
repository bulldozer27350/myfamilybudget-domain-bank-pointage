package com.moe.myfamilybudget.domain.bankpointage.port;

import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncSettings;

/**
 * Port de persistance des réglages de synchronisation automatique Enable Banking
 * (EB-07) et de la date d'expiration du consentement DSP2 (EB-08).
 */
public interface EnableBankingSyncSettingsStore {

    EnableBankingSyncSettings load();

    void save(EnableBankingSyncSettings settings);
}
