package com.moe.myfamilybudget.domain.bankpointage.port;

import java.util.List;

import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;

/**
 * Port d'ecriture pour le domaine Banque / Import (DB-040). Utilisé par le command service du domaine
 * ({@code BankImportCommandService}) et, depuis SILO-170, par la synchronisation Enable Banking
 * ({@code bank-pointage-core}) : il isole le domaine du {@code PersistenceManager} et
 * prepare la bascule JPA (DB-1031) sans changer l'appelant.
 *
 * <p>Le format JSON interne de {@code BankImportEntity} reste une decision de la persistance Banque :
 * le port ne manipule que le modele {@link BankImportModel}.
 */
public interface BankWriter {

    /** Remplace l'import bancaire (transactions, categories, regles, pointages, operations en cours). */
    void updateBankImport(BankImportModel bankImport);

    /**
     * Remplace les rapprochements (matchings) d'un seul mois, sans toucher aux autres tables du silo
     * (transactions, categories, regles, operations en cours) ni aux rapprochements des autres mois.
     * Ecriture ciblee la ou {@link #updateBankImport} reecrit l'integralite du silo : a reserver aux appelants
     * qui ne modifient que le pointage d'un mois (voir {@code JpaBankStore}, perf-pointage-01).
     *
     * <p>Methode par defaut (retrocompatibilite binaire japicmp) : tout adaptateur de {@link BankWriter} qui ne
     * la surcharge pas continue de compiler et de fonctionner sans modification, mais sans beneficier de
     * l'ecriture ciblee (ce defaut n'a pas acces a l'import courant pour retomber sur
     * {@link #updateBankImport}).
     *
     * @param monthISO mois concerne, au format {@code AAAA-MM}
     * @param links    liens de rapprochement complets pour ce mois (remplace l'existant pour ce seul mois)
     */
    default void replaceMatchingForMonth(String monthISO, List<BankImportModel.MatchingLinkModel> links) {
        throw new UnsupportedOperationException(
                "replaceMatchingForMonth non supporte par cet adaptateur BankWriter : utiliser updateBankImport");
    }

    /**
     * CPT-07 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt MyFamilyBudget) :
     * rattache les transactions désignées au compte courant {@code accountId}, sans toucher au reste
     * du silo (catégorie, ventilation, rapprochement...). Destinée à être appelée juste après un import
     * (manuel ou Enable Banking) pour les identifiants des transactions nouvellement créées, le modèle
     * {@link BankImportModel.BankTransactionModel} ne portant pas lui-même de notion de compte (voir le
     * commentaire de {@code JpaBankStore#rewrite}).
     *
     * <p>Methode par defaut (retrocompatibilite binaire japicmp, meme raison que
     * {@link #replaceMatchingForMonth}) : tout adaptateur de {@link BankWriter} qui ne la surcharge pas
     * continue de compiler, mais léve si elle est appelée.
     *
     * @param transactionIds identifiants des transactions à rattacher ; {@code null} ou vide : aucun effet
     * @param accountId      identifiant du compte cible
     */
    default void assignAccountToTransactions(List<String> transactionIds, String accountId) {
        throw new UnsupportedOperationException(
                "assignAccountToTransactions non supporte par cet adaptateur BankWriter");
    }

    /**
     * CPT-11B (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.5) :
     * rattache les operations en attente designees au compte courant {@code accountId}, meme
     * principe que {@link #assignAccountToTransactions} (CPT-07) cote transactions. A la difference
     * du deplacement d'une transaction (CPT-10), aucune detection de doublon n'est relancee ici :
     * absente du besoin de reaffectation (section 3.5 du document).
     *
     * <p>Methode par defaut (retrocompatibilite binaire japicmp, meme raison que
     * {@link #assignAccountToTransactions}) : tout adaptateur de {@link BankWriter} qui ne la
     * surcharge pas continue de compiler, mais léve si elle est appelée.
     *
     * @param pendingOperationIds identifiants des operations en attente a rattacher ; {@code null} ou
     *                            vide : aucun effet
     * @param accountId           identifiant du compte cible
     */
    default void assignAccountToPendingOperations(List<String> pendingOperationIds, String accountId) {
        throw new UnsupportedOperationException(
                "assignAccountToPendingOperations non supporte par cet adaptateur BankWriter");
    }
}
