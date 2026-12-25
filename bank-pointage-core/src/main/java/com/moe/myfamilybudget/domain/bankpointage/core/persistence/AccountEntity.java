package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entité de persistance d'un compte courant (CPT-01). Contrairement à {@link BankCategoryEntity} et
 * consorts, un compte n'est jamais réinséré en bloc : il se crée et se modifie ligne par ligne
 * (identifiant assigné, mais pas de {@code Persistable}, le select-avant-insert par défaut de Spring
 * Data JPA étant sans conséquence sur un si petit nombre de lignes).
 */
@Entity
@Table(name = "account")
public class AccountEntity {

    @Id
    @Column(name = "id", length = 64)
    private String id;

    @Column(name = "label", nullable = false)
    private String label;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    public AccountEntity() {
    }

    public AccountEntity(String id, String label, String status) {
        this.id = id;
        this.label = label;
        this.status = status;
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
}
