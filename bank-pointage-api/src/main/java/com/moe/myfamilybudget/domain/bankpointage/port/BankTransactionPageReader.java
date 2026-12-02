package com.moe.myfamilybudget.domain.bankpointage.port;

import com.moe.myfamilybudget.domain.bankpointage.model.BankTransactionPage;

/**
 * Port de lecture paginée/filtrée des transactions bancaires, étape 4/5 de la migration relationnelle
 * (areas/bank-pointage-relational-migration.md, côté projet). Distinct de {@link BankReader#getBankImport()}
 * (qui reste un chargement complet, nécessaire pour l'import CSV, le calcul des règles, le rapprochement) :
 * ce port sert spécifiquement l'écran de catégorisation, qui n'a besoin de voir qu'une page de transactions
 * à la fois.
 *
 * <p>Les filtres {@code search} (libellé), {@code dateFilter}, {@code amountFilter} et {@code categoryFilter}
 * sont tous appliqués par l'implémentation avant la pagination, afin que
 * {@link BankTransactionPage#totalElements()}/{@code totalPages} reflètent le nombre de résultats filtrés et
 * non celui de l'ensemble des transactions : un filtre, quel que soit le champ visé, ne doit jamais répartir
 * ses résultats sur plusieurs pages distinctes de celles qu'il retourne lui-même (plutôt qu'être refiltré,
 * après coup, sur la seule page déjà renvoyée).
 */
public interface BankTransactionPageReader {

    /**
     * @param categorized   {@code true} : transactions déjà catégorisées uniquement ; {@code false} : non
     *                      catégorisées uniquement ; {@code null} : toutes, sans filtre.
     * @param search        filtre texte sur le libellé (recherche insensible à la casse, sous-chaîne) ;
     *                      {@code null} ou vide : pas de filtre de recherche.
     * @param dateFilter    filtre texte sur la date affichée (format {@code JJ/MM/AAAA}, sous-chaîne,
     *                      insensible à la casse) ; {@code null} ou vide : pas de filtre.
     * @param amountFilter  filtre texte sur le montant (sous-chaîne de sa représentation décimale brute,
     *                      virgule ou point admis comme séparateur décimal) ; {@code null} ou vide : pas de
     *                      filtre.
     * @param categoryFilter filtre sur la catégorie : un identifiant de catégorie (correspond aussi aux
     *                      ventilations portant cette catégorie), ou l'un des jetons réservés
     *                      {@code "__none__"} (non catégorisée, sans ventilation) et {@code "__split__"}
     *                      (ventilée, quelle que soit la catégorie des parts) ; {@code null} ou vide : pas de
     *                      filtre.
     * @param page          numéro de page, 0-based.
     * @param size          taille de page (nombre de transactions par page).
     */
    BankTransactionPage findTransactions(Boolean categorized, String search, String dateFilter, String amountFilter,
            String categoryFilter, int page, int size);
}
