package com.moe.myfamilybudget.domain.bankpointage.port;

import java.util.List;

import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;

/**
 * Port de lecture pour le domaine Banque / Import (RF-B00).
 */
public interface BankReader {

    BankImportModel getBankImport();

    /**
     * CPT-10 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.3) :
     * transactions actuellement rattachées à un compte donné, nécessaires pour relancer la
     * détection de doublon (scopée par compte) au moment d'un déplacement vers ce compte.
     * {@link BankImportModel} ne portant pas lui-même de notion de compte (voir le commentaire de
     * {@code JpaBankStore#rewrite}), ce port lit directement la colonne {@code account_id}.
     *
     * <p>Méthode par défaut (rétrocompatibilité binaire japicmp, même raison que
     * {@link BankWriter#replaceMatchingForMonth}) : tout adaptateur de {@link BankReader} qui ne
     * la surcharge pas continue de compiler, mais léve si elle est appelée.
     *
     * @param accountId identifiant du compte ; {@code null} ou vide : liste vide
     */
    default List<BankImportModel.BankTransactionModel> findTransactionsByAccount(String accountId) {
        throw new UnsupportedOperationException(
                "findTransactionsByAccount non supporte par cet adaptateur BankReader");
    }

    /**
     * CPT-11A (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.5) :
     * opérations en attente actuellement rattachées à un compte donné, même principe que
     * {@link #findTransactionsByAccount} côté transactions. Nécessaire à la vérification avant
     * réaffectation (CPT-11C) et à la répartition par compte de la vue Pointage (CPT-12A).
     *
     * <p>Méthode par défaut (rétrocompatibilité binaire japicmp, même raison que
     * {@link #findTransactionsByAccount}) : tout adaptateur de {@link BankReader} qui ne la
     * surcharge pas continue de compiler, mais léve si elle est appelée.
     *
     * @param accountId identifiant du compte ; {@code null} ou vide : liste vide
     */
    default List<BankImportModel.PendingOperationModel> findPendingOperationsByAccount(String accountId) {
        throw new UnsupportedOperationException(
                "findPendingOperationsByAccount non supporte par cet adaptateur BankReader");
    }
}