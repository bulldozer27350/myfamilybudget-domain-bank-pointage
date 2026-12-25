package com.moe.myfamilybudget.domain.bankpointage.port;

import com.moe.myfamilybudget.domain.bankpointage.model.BankTransactionPage;

/**
 * Port de lecture paginée/filtrée des transactions bancaires, étape 4/5 de la migration relationnelle
 * (areas/bank-pointage-relational-migration.md, côté projet). Distinct de {@link BankReader#getBankImport()}
 * (qui reste un chargement complet, nécessaire pour l'import CSV, le calcul des règles, le rapprochement) :
 * ce port sert spécifiquement l'écran de catégorisation, qui n'a besoin de voir qu'une page de transactions
 * à la fois.
 *
 * <p>Les filtres {@code search} (libellé), {@code dateFilter}, {@code amountFilter} et {@code categoryFilter},
 * ainsi que le tri ({@code sortBy}/{@code sortDir}), sont tous appliqués par l'implémentation avant la
 * pagination, afin que {@link BankTransactionPage#totalElements()}/{@code totalPages} reflètent le nombre de
 * résultats filtrés et non celui de l'ensemble des transactions, et que les pages se succèdent dans l'ordre
 * de tri demandé : ni un filtre ni un tri ne doit jamais répartir ses résultats sur plusieurs pages distinctes
 * de celles qu'il retourne lui-même (plutôt qu'être refiltré/retrié après coup, sur la seule page déjà
 * renvoyée).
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
     * @param sortBy        colonne de tri : {@code "date"}, {@code "label"} ou {@code "amount"} ; toute autre
     *                      valeur (y compris {@code null}, vide, ou une colonne non triable comme la
     *                      catégorie) retombe sur le tri par défaut (date décroissante).
     * @param sortDir       sens du tri : {@code "asc"} ou {@code "desc"} (toute autre valeur, y compris
     *                      {@code null}, équivaut à {@code "desc"}) ; ignoré si {@code sortBy} n'est pas
     *                      reconnu.
     * @param page          numéro de page, 0-based.
     * @param size          taille de page (nombre de transactions par page).
     * @param accountId     filtre par compte courant (CPT-04B,
     *                      back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt
     *                      MyFamilyBudget) ; {@code null} ou vide : toutes les transactions, quel que
     *                      soit leur compte (y compris celles dont {@code account_id} est encore
     *                      {@code NULL}, antérieures à CPT-02).
     */
    BankTransactionPage findTransactions(Boolean categorized, String search, String dateFilter, String amountFilter,
            String categoryFilter, String sortBy, String sortDir, int page, int size, String accountId);

    /**
     * Surcharge historique sans filtre de compte (CPT-04B), conservée pour que les appelants
     * existants n'aient rien à changer : équivaut à {@code accountId = null}, c'est-à-dire aucun
     * filtre par compte.
     */
    default BankTransactionPage findTransactions(Boolean categorized, String search, String dateFilter,
            String amountFilter, String categoryFilter, String sortBy, String sortDir, int page, int size) {
        return findTransactions(categorized, search, dateFilter, amountFilter, categoryFilter, sortBy, sortDir,
                page, size, null);
    }
}
