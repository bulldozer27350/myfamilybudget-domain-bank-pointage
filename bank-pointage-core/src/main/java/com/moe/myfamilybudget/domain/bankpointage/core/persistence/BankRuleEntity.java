package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.springframework.data.domain.Persistable;

/**
 * RÃ¨gle de catÃ©gorisation automatique, Ã©tape 3 de la migration relationnelle (bank-reloc-core-3).
 *
 * <p>{@code categoryId} est {@code NULL} en base pour une rÃ¨gle sans catÃ©gorie assignÃ©e (le modÃ¨le Java
 * reprÃ©sente ce cas par une chaÃ®ne vide, jamais {@code null} : conversion faite par
 * {@link BankRelationalMapper}).
 */
@Entity
@Table(name = "bank_rule")
public class BankRuleEntity extends WorkspaceScopedEntity implements Persistable<String> {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "match_text")
    private String matchText;

    @Column(name = "category_id")
    private String categoryId;

    public BankRuleEntity() {
    }

    public BankRuleEntity(String id, String matchText, String categoryId) {
        this.id = id;
        this.matchText = matchText;
        this.categoryId = categoryId;
    }

    public String getId() {
        return id;
    }

    /** Toujours {@code true} : voir la note de {@link BankCategoryEntity} sur {@link Persistable}. */
    @Override
    public boolean isNew() {
        return true;
    }

    public String getMatchText() {
        return matchText;
    }

    public String getCategoryId() {
        return categoryId;
    }
}
