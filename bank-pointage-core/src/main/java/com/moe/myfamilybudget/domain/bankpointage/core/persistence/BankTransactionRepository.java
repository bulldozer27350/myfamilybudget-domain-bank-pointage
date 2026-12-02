package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository de `BankTransactionEntity`, etape 3 de la migration relationnelle de l'import bancaire.
 *
 * <p>{@link #search(Boolean, String, Pageable)} (etape 4, etendue par la recherche serveur) : s'appuie sur
 * l'index {@code bank_transaction_category_id_idx} (changeSet {@code bank-reloc-core-4}) pour le filtrage par
 * etat de categorisation de l'ecran de categorisation, et sur un {@code LIKE} insensible a la casse sur
 * {@code label} pour la recherche texte, sans charger l'integralite de la table. Remplace les anciennes
 * methodes derivees {@code findByCategoryIdIsNull}/{@code findByCategoryIdIsNotNull} afin que le filtre de
 * recherche soit applique par la base avant la pagination plutot qu'apres, cote appelant.
 */
@Repository
public interface BankTransactionRepository extends JpaRepository<BankTransactionEntity, String> {

    @Query("""
            SELECT t FROM BankTransactionEntity t
            WHERE (:categorized IS NULL
                   OR (:categorized = true AND t.categoryId IS NOT NULL)
                   OR (:categorized = false AND t.categoryId IS NULL))
              AND (:search IS NULL OR LOWER(t.label) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<BankTransactionEntity> search(@Param("categorized") Boolean categorized,
                                        @Param("search") String search,
                                        Pageable pageable);
}
