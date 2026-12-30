package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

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
 *
 * <p><strong>Piege Hibernate/PostgreSQL (corrige ici) :</strong> un parametre {@code String} utilise a la
 * fois dans un test {@code :param IS NULL} et dans une concatenation/comparaison ({@code CONCAT}, {@code =},
 * {@code NOT IN}) peut se voir attribuer le type {@code bytea} par PostgreSQL au lieu de {@code text} pour son
 * occurrence "fonctionnelle" (le driver n'a pas toujours assez de contexte pour deduire ce type), ce qui fait
 * echouer la requete avec {@code function lower(bytea) does not exist}. Hibernate ne retraduit une forme SQL
 * donnee qu'une seule fois (plan mis en cache) : tant que l'{@code ORDER BY} restait fixe, un premier appel
 * "chanceux" (avec un filtre non vide) suffisait a figer le bon typage pour tous les appels suivants de la vie
 * du processus ; l'introduction du tri (plusieurs {@code ORDER BY} possibles, donc plusieurs formes SQL) a
 * rendu ce hasard inoperant au premier appel "tous filtres vides" suivant un redemarrage. Chaque occurrence
 * fonctionnelle de {@code search}, {@code dateFilter}, {@code amountFilter} et {@code categoryFilter} est donc
 * explicitement castee ({@code CAST(:param AS string)}), pour ne plus jamais dependre de cette inference.
 */
@Repository
public interface BankTransactionRepository extends JpaRepository<BankTransactionEntity, String> {

    @Query("""
            SELECT t FROM BankTransactionEntity t
            WHERE t.workspaceId = :workspaceId
              AND (:categorized IS NULL
                   OR (:categorized = true AND t.categoryId IS NOT NULL)
                   OR (:categorized = false AND t.categoryId IS NULL))
              AND (:search IS NULL
                   OR LOWER(t.label) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
              AND (:dateFilter IS NULL
                   OR LOWER(CONCAT(SUBSTRING(t.transactionDate, 9, 2), '/',
                                   SUBSTRING(t.transactionDate, 6, 2), '/',
                                   SUBSTRING(t.transactionDate, 1, 4)))
                      LIKE LOWER(CONCAT('%', CAST(:dateFilter AS string), '%')))
              AND (:amountFilter IS NULL
                   OR CAST(t.amount AS string) LIKE CONCAT('%', CAST(:amountFilter AS string), '%'))
              AND (:categoryFilter IS NULL
                   OR (CAST(:categoryFilter AS string) = '__none__' AND t.categoryId IS NULL
                       AND NOT EXISTS (SELECT 1 FROM BankTransactionSplitEntity s WHERE s.transactionId = t.id AND s.workspaceId = :workspaceId))
                   OR (CAST(:categoryFilter AS string) = '__split__'
                       AND EXISTS (SELECT 1 FROM BankTransactionSplitEntity s WHERE s.transactionId = t.id AND s.workspaceId = :workspaceId))
                   OR (CAST(:categoryFilter AS string) NOT IN ('__none__', '__split__')
                       AND (t.categoryId = CAST(:categoryFilter AS string)
                            OR EXISTS (SELECT 1 FROM BankTransactionSplitEntity s
                                       WHERE s.transactionId = t.id
                                             AND s.workspaceId = :workspaceId
                                             AND s.categoryId = CAST(:categoryFilter AS string)))))
              AND (:accountId IS NULL OR t.accountId = CAST(:accountId AS string))
            """)
    Page<BankTransactionEntity> search(@Param("workspaceId") UUID workspaceId,
                                        @Param("categorized") Boolean categorized,
                                        @Param("search") String search,
                                        @Param("dateFilter") String dateFilter,
                                        @Param("amountFilter") String amountFilter,
                                        @Param("categoryFilter") String categoryFilter,
                                        @Param("accountId") String accountId,
                                        Pageable pageable);

    /**
     * CPT-10 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.3) : toutes les
     * transactions d'un compte, pour la détection de doublon scopée au compte de destination au moment
     * d'un déplacement — pas de pagination ici, contrairement à {@link #search}, cette lecture n'alimente
     * jamais un écran mais uniquement un calcul interne sur l'ensemble des transactions du compte.
     */
    List<BankTransactionEntity> findByAccountId(String accountId);

    List<BankTransactionEntity> findAllByWorkspaceId(UUID workspaceId);

    List<BankTransactionEntity> findByWorkspaceIdAndAccountId(UUID workspaceId, String accountId);

    List<BankTransactionEntity> findAllByWorkspaceIdAndIdIn(UUID workspaceId, Collection<String> ids);

    void deleteAllByWorkspaceId(UUID workspaceId);
}
