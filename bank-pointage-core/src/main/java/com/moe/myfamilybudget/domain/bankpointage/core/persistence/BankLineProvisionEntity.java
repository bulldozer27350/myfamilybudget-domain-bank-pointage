package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * EntitÃ© de persistance pour l'Ã©tat de provision d'une ligne pÃ©riodique sur un mois (PROV-04).
 */
@Entity
@Table(name = "bank_line_provision")
public class BankLineProvisionEntity extends WorkspaceScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "matching_month", nullable = false, length = 32)
    private String month;

    @Column(name = "budget_line_id", nullable = false, length = 64)
    private String budgetLineId;

    @Column(name = "provisioned", nullable = false)
    private boolean provisioned = true;

    public BankLineProvisionEntity() {
    }

    public BankLineProvisionEntity(String month, String budgetLineId, boolean provisioned) {
        this.month = month;
        this.budgetLineId = budgetLineId;
        this.provisioned = provisioned;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    public String getBudgetLineId() {
        return budgetLineId;
    }

    public void setBudgetLineId(String budgetLineId) {
        this.budgetLineId = budgetLineId;
    }

    public boolean isProvisioned() {
        return provisioned;
    }

    public void setProvisioned(boolean provisioned) {
        this.provisioned = provisioned;
    }
}
