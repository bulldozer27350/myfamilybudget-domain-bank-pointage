package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Mois de rapprochement bancaire ({@code AAAA-MM}), Ã©tape 3 de la migration relationnelle (bank-reloc-core-8). */
@Entity
@Table(name = "bank_matching", uniqueConstraints = {
        @UniqueConstraint(name = "uq_bank_matching_workspace_month", columnNames = {"workspace_id", "matching_month"})
})
public class BankMatchingEntity extends WorkspaceScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "matching_month", nullable = false, length = 7)
    private String month;

    public BankMatchingEntity() {
    }

    public BankMatchingEntity(String month) {
        this.month = month;
    }

    public Long getId() {
        return id;
    }

    public String getMonth() {
        return month;
    }
}
