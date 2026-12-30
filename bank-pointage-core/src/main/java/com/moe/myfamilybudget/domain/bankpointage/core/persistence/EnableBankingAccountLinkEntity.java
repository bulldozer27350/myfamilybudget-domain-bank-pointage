package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * EntitÃ© de persistance de l'association explicite compte Enable Banking / compte interne (CPT-07,
 * back/doc/architecture/35-backlog-comptes-courants-multiples.md, dÃ©pÃ´t MyFamilyBudget).
 */
@Entity
@Table(name = "enable_banking_account_link")
public class EnableBankingAccountLinkEntity extends WorkspaceScopedEntity {

    @Id
    @Column(name = "eb_label")
    private String ebLabel;

    @Column(name = "account_id", nullable = false, length = 64)
    private String accountId;

    public EnableBankingAccountLinkEntity() {
    }

    public EnableBankingAccountLinkEntity(String ebLabel, String accountId) {
        this.ebLabel = ebLabel;
        this.accountId = accountId;
    }

    public String getEbLabel() {
        return ebLabel;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }
}
