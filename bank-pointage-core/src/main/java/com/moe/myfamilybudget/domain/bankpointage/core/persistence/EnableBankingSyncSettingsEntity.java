package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * RÃ©glages globaux de synchronisation Enable Banking (ligne unique d'id 1) :
 * dÃ©clenchement au lancement, synchronisation pÃ©riodique + intervalle en heures,
 * et date d'Ã©chÃ©ance du consentement DSP2 courant (90 jours).
 */
@Entity
@Table(name = "enable_banking_sync_settings", uniqueConstraints = {
        @UniqueConstraint(name = "uq_enable_banking_sync_settings_workspace", columnNames = "workspace_id")
})
public class EnableBankingSyncSettingsEntity extends WorkspaceScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sync_on_startup", nullable = false)
    private boolean syncOnStartup;

    @Column(name = "periodic_sync_enabled", nullable = false)
    private boolean periodicSyncEnabled;

    @Column(name = "periodic_sync_interval_hours", nullable = false)
    private int periodicSyncIntervalHours;

    @Column(name = "consent_expires_at")
    private Instant consentExpiresAt;

    public EnableBankingSyncSettingsEntity() {
    }

    public EnableBankingSyncSettingsEntity(
            Long id,
            boolean syncOnStartup,
            boolean periodicSyncEnabled,
            int periodicSyncIntervalHours,
            Instant consentExpiresAt) {
        this.id = id;
        this.syncOnStartup = syncOnStartup;
        this.periodicSyncEnabled = periodicSyncEnabled;
        this.periodicSyncIntervalHours = periodicSyncIntervalHours;
        this.consentExpiresAt = consentExpiresAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public boolean isSyncOnStartup() {
        return syncOnStartup;
    }

    public void setSyncOnStartup(boolean syncOnStartup) {
        this.syncOnStartup = syncOnStartup;
    }

    public boolean isPeriodicSyncEnabled() {
        return periodicSyncEnabled;
    }

    public void setPeriodicSyncEnabled(boolean periodicSyncEnabled) {
        this.periodicSyncEnabled = periodicSyncEnabled;
    }

    public int getPeriodicSyncIntervalHours() {
        return periodicSyncIntervalHours;
    }

    public void setPeriodicSyncIntervalHours(int periodicSyncIntervalHours) {
        this.periodicSyncIntervalHours = periodicSyncIntervalHours;
    }

    public Instant getConsentExpiresAt() {
        return consentExpiresAt;
    }

    public void setConsentExpiresAt(Instant consentExpiresAt) {
        this.consentExpiresAt = consentExpiresAt;
    }
}
