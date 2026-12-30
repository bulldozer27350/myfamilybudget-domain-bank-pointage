package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceScopedEntity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * EntitÃ© de persistance d'un compte courant (CPT-01). Contrairement Ã  {@link BankCategoryEntity} et
 * consorts, un compte n'est jamais rÃ©insÃ©rÃ© en bloc : il se crÃ©e et se modifie ligne par ligne
 * (identifiant assignÃ©, mais pas de {@code Persistable}, le select-avant-insert par dÃ©faut de Spring
 * Data JPA Ã©tant sans consÃ©quence sur un si petit nombre de lignes).
 *
 * <p>CPT-20B (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.7) : quatre
 * colonnes additives nullables portant les rÃ©glages de solde par compte, voir la javadoc de
 * {@link com.moe.myfamilybudget.domain.bankpointage.model.Account}.
 */
@Entity
@Table(name = "account")
public class AccountEntity extends WorkspaceScopedEntity {

    @Id
    @Column(name = "id", length = 64)
    private String id;

    @Column(name = "label", nullable = false)
    private String label;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "initial_balance", precision = 19, scale = 2)
    private BigDecimal initialBalance;

    @Column(name = "pivot_date", length = 10)
    private String pivotDate;

    @Column(name = "pivot_mode", length = 16)
    private String pivotMode;

    @Column(name = "balance_at_pivot_date", precision = 19, scale = 2)
    private BigDecimal balanceAtPivotDate;

    public AccountEntity() {
    }

    /** @deprecated utiliser le constructeur Ã  7 arguments (CPT-20B) ; les quatre rÃ©glages de solde
     * valent alors {@code null} (comportement inchangÃ© pour tout appelant antÃ©rieur Ã  CPT-20B). */
    @Deprecated
    public AccountEntity(String id, String label, String status) {
        this(id, label, status, null, null, null, null);
    }

    public AccountEntity(String id, String label, String status, BigDecimal initialBalance,
            String pivotDate, String pivotMode, BigDecimal balanceAtPivotDate) {
        this.id = id;
        this.label = label;
        this.status = status;
        this.initialBalance = initialBalance;
        this.pivotDate = pivotDate;
        this.pivotMode = pivotMode;
        this.balanceAtPivotDate = balanceAtPivotDate;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getInitialBalance() {
        return initialBalance;
    }

    public void setInitialBalance(BigDecimal initialBalance) {
        this.initialBalance = initialBalance;
    }

    public String getPivotDate() {
        return pivotDate;
    }

    public void setPivotDate(String pivotDate) {
        this.pivotDate = pivotDate;
    }

    public String getPivotMode() {
        return pivotMode;
    }

    public void setPivotMode(String pivotMode) {
        this.pivotMode = pivotMode;
    }

    public BigDecimal getBalanceAtPivotDate() {
        return balanceAtPivotDate;
    }

    public void setBalanceAtPivotDate(BigDecimal balanceAtPivotDate) {
        this.balanceAtPivotDate = balanceAtPivotDate;
    }
}
