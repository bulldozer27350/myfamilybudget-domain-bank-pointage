package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.springframework.data.domain.Persistable;

/**
 * CatÃ©gorie de l'import bancaire, Ã©tape 3 de la migration relationnelle (bank-reloc-core-2).
 *
 * <p>{@link Persistable} avec {@link #isNew()} toujours {@code true} : identifiant assignÃ© (pas gÃ©nÃ©rÃ© par
 * la base), et {@link JpaBankStore} ne fait jamais de mise Ã  jour en place (toujours un {@code deleteAllInBatch}
 * puis une rÃ©insertion complÃ¨te) â€” sans cela, {@code JpaRepository.save}/{@code saveAll} ferait un
 * {@code SELECT} avant chaque {@code INSERT} pour verifier l'existence de la ligne (comportement par dÃ©faut
 * de Spring Data JPA pour un identifiant assignÃ©), inutile ici et couteux sur un volume de transactions
 * important â€” exactement le type de cout qu'optimise cette migration.
 */
@Entity
@Table(name = "bank_category")
public class BankCategoryEntity extends WorkspaceScopedEntity implements Persistable<String> {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "label")
    private String label;

    @Column(name = "kind")
    private String kind;

    @Column(name = "compressible")
    private String compressible;

    public BankCategoryEntity() {
    }

    public BankCategoryEntity(String id, String label, String kind, String compressible) {
        this.id = id;
        this.label = label;
        this.kind = kind;
        this.compressible = compressible;
    }

    public String getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return true;
    }

    public String getLabel() {
        return label;
    }

    public String getKind() {
        return kind;
    }

    public String getCompressible() {
        return compressible;
    }
}
