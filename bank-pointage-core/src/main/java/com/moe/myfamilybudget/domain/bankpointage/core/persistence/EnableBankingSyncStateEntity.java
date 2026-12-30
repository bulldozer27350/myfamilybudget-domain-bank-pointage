package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceScopedEntity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Ã‰tat de synchronisation Enable Banking pour un compte (une ligne par {@code account_uid}) :
 * date de la derniÃ¨re transaction importÃ©e, pour ne rÃ©cupÃ©rer que les nouveautÃ©s lors des
 * synchronisations suivantes.
 */
@Entity
@Table(name = "enable_banking_sync_state", uniqueConstraints = {
        @UniqueConstraint(name = "uq_eb_sync_state_workspace_uid", columnNames = {"workspace_id", "account_uid"})
})
public class EnableBankingSyncStateEntity extends WorkspaceScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_uid", nullable = false, length = 64)
    private String accountUid;

    @Column(name = "last_booking_date", length = 10)
    private String lastBookingDate;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    public EnableBankingSyncStateEntity() {
    }

    public EnableBankingSyncStateEntity(String accountUid, String lastBookingDate, Instant lastSyncAt) {
        this.accountUid = accountUid;
        this.lastBookingDate = lastBookingDate;
        this.lastSyncAt = lastSyncAt;
    }

    public Long getId() {
        return id;
    }

    public String getAccountUid() {
        return accountUid;
    }

    public void setAccountUid(String accountUid) {
        this.accountUid = accountUid;
    }

    public String getLastBookingDate() {
        return lastBookingDate;
    }

    public void setLastBookingDate(String lastBookingDate) {
        this.lastBookingDate = lastBookingDate;
    }

    public Instant getLastSyncAt() {
        return lastSyncAt;
    }

    public void setLastSyncAt(Instant lastSyncAt) {
        this.lastSyncAt = lastSyncAt;
    }
}
