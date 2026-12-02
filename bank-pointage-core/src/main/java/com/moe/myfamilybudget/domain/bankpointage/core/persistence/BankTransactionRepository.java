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
 * <p>{@link #search(Boolean, String, String, String, String, Pageable)} (etape 4, etendue par la recherche
 * serveur puis par le filtrage par date/montant/categorie) : s'appuie sur l'index
 * {@code bank_transaction_category_id_idx} (changeSet {@code bank-reloc-core-4}) pour le filtrage par etat de
 * categorisation de l'ecran de categorisation, et sur un {@code LIKE} insensible a la casse pour les quatre
 * filtres de colonne (libelle, date, montant, categorie), sans charger l'integralite de la table. Remplace
 * les anciennes methodes derivees {@code findByCategoryIdIsNull}/{@code findByCategoryIdIsNotNull} afin que
 * les filtres soient appliques par la base avant la pagination plutot qu'apres, cote appelant : un filtre sur
 * une colonne ne doit jamais faire apparaitre « 0 resultat sur la page courante » alors que d'autres pages du
 * jeu non filtre en contiennent.
 *
 * <p>{@code dateFilter} compare une sous-chaine du libelle affiche (reconstruit en {@code JJ/MM/AAAA} a partir
 * de la date ISO stockee, via {@code SUBSTRING}/{@code CONCAT}) plutot que la date ISO elle-meme, pour
 * correspondre exactement a ce que l'utilisateur voit et saisit a l'ecran.
 *
 * <p>{@code categoryFilter} reconnait, outre un identifiant de categorie (compare a la transaction elle-meme
 * ou a l'une de ses ventilations via {@code EXISTS}), les deux jetons reserves {@code "__none__"} (aucune
 * categorie, aucune ventilation) et {@code "__split__"} (au moins une ventilation, quelle que soit sa
 * categorie).
 */
@Repository
public interface BankTransactionRepository extends JpaRepository<BankTransactionEntity, String> {

    @Query("""
            SELECT t FROM BankTransactionEntity t
            WHERE (:categorized IS NULL
                   OR (:categorized = true AND t.categoryId IS NOT NULL)
                   OR (:categorized = false AND t.categoryId IS NULL))
              AND (:search IS NULL OR LOWER(t.label) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:dateFilter IS NULL
                   OR LOWER(CONCAT(SUBSTRING(t.transactionDate, 9, 2), '/',
                                   SUBSTRING(t.transactionDate, 6, 2), '/',
                                   SUBSTRING(t.transactionDate, 1, 4)))
                      LIKE LOWER(CONCAT('%', :dateFilter, '%')))
              AND (:amountFilter IS NULL OR CAST(t.amount AS string) LIKE CONCAT('%', :amountFilter, '%'))
              AND (:categoryFilter IS NULL
                   OR (:categoryFilter = '__none__' AND t.categoryId IS NULL
                       AND NOT EXISTS (SELECT 1 FROM BankTransactionSplitEntity s WHERE s.transactionId = t.id))
                   OR (:categoryFilter = '__split__'
                       AND EXISTS (SELECT 1 FROM BankTransactionSplitEntity s WHERE s.transactionId = t.id))
                   OR (:categoryFilter NOT IN ('__none__', '__split__')
                       AND (t.categoryId = :categoryFilter
                            OR EXISTS (SELECT 1 FROM BankTransactionSplitEntity s
                                       WHERE s.transactionId = t.id AND s.categoryId = :categoryFilter))))
            """)
    Page<BankTransactionEntity> search(@Param("categorized") Boolean categorized,
                                        @Param("search") String search,
                                        @Param("dateFilter") String dateFilter,
                                        @Param("amountFilter") String amountFilter,
                                        @Param("categoryFilter") String categoryFilter,
                                        Pageable pageable);
}
