package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceScopedEntity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

/**
 * Transaction bancaire, Ã©tape 3 de la migration relationnelle (bank-reloc-core-4). Index sur
 * {@code category_id} et {@code transaction_date} (Ã©tape 4 : lecture paginÃ©e/filtrÃ©e de l'Ã©cran de
 * catÃ©gorisation).
 *
 * <p>Pas de relation JPA {@code @OneToMany} vers {@link BankTransactionSplitEntity} : la lecture
 * ({@link JpaBankStore#getBankImport()}) charge systÃ©matiquement l'intÃ©gralitÃ© des deux tables et les
 * recompose en mÃ©moire ({@link BankRelationalMapper}), ce qui Ã©vite tout risque de requÃªtes N+1.
 */
@Entity
@Table(name = "bank_transaction")
public class BankTransactionEntity extends WorkspaceScopedEntity implements Persistable<String> {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "transaction_date")
    private String transactionDate;

    @Column(name = "label")
    private String label;

    @Column(name = "type")
    private String type;

    @Column(name = "amount")
    private BigDecimal amount;

    @Column(name = "category_id")
    private String categoryId;

    /**
     * CPT-02/CPT-04B (back/doc/architecture/35-backlog-comptes-courants-multiples.md, dÃ©pÃ´t
     * MyFamilyBudget). Volontairement absent de {@code BankImportModel.BankTransactionModel} et donc
     * de {@link BankRelationalMapper#toTransactionEntities}, qui ne le connaÃ®t pas : le modÃ¨le
     * complet (chargÃ©/rÃ©Ã©crit par {@link JpaBankStore#getBankImport()}/{@code updateBankImport}) ne
     * porte pas encore le compte. {@link JpaBankStore#rewrite} prÃ©serve explicitement cette colonne Ã 
     * travers chaque rÃ©Ã©criture complÃ¨te, via ce setter, pour ne pas la perdre au premier
     * enregistrement venu (catÃ©gorisation, rÃ¨gle...) aprÃ¨s le backfill de CPT-02.
     */
    @Column(name = "account_id")
    private String accountId;

    /**
     * CPT-09 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.4) : Ã  la
     * diffÃ©rence de {@link #accountId}, ce champ fait partie de {@code BankImportModel.BankTransactionModel}
     * ({@link BankRelationalMapper} le porte dans les deux sens) : pas de prÃ©servation particuliÃ¨re
     * nÃ©cessaire Ã  travers {@link JpaBankStore#rewrite}.
     */
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Column(name = "comment")
    private String comment;

    public BankTransactionEntity() {
    }

    public BankTransactionEntity(String id, String transactionDate, String label, String type,
            BigDecimal amount, String categoryId) {
        this(id, transactionDate, label, type, amount, categoryId, null);
    }

    /** CPT-09 : avec commentaire explicite. */
    public BankTransactionEntity(String id, String transactionDate, String label, String type,
            BigDecimal amount, String categoryId, String comment) {
        this.id = id;
        this.transactionDate = transactionDate;
        this.label = label;
        this.type = type;
        this.amount = amount;
        this.categoryId = categoryId;
        this.comment = comment;
    }

    public String getId() {
        return id;
    }

    /** Toujours {@code true} : voir la note de {@link BankCategoryEntity} sur {@link Persistable}. */
    @Override
    public boolean isNew() {
        return true;
    }

    public String getTransactionDate() {
        return transactionDate;
    }

    public String getLabel() {
        return label;
    }

    public String getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public String getComment() {
        return comment;
    }
}
