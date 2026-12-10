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
}
