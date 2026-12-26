package com.moe.myfamilybudget.domain.bankpointage.port;

import java.util.List;
import java.util.Optional;

import com.moe.myfamilybudget.domain.bankpointage.model.Account;

/**
 * Port de persistance des comptes courants (CPT-01 à CPT-03,
 * back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt MyFamilyBudget).
 *
 * <p>Verbes explicites plutôt qu'un {@code save} générique : un compte ne se supprime jamais
 * (section 3.2 du document 35), seuls son libellé et son statut (actif/clos) peuvent changer.
 */
public interface AccountStore {

    List<Account> findAll();

    /**
     * Recherche un compte par son identifiant.
     *
     * <p>Méthode par défaut (rétrocompatibilité binaire japicmp, même raison que
     * {@link BankWriter#replaceMatchingForMonth}) : implémentée ici au-dessus de {@link #findAll()}
     * pour que tout adaptateur existant continue de compiler sans modification ;
     * {@code JpaAccountStore} la surcharge pour éviter de charger tous les comptes (CPT-07,
     * back/doc/architecture/35-backlog-comptes-courants-multiples.md).
     */
    default Optional<Account> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return findAll().stream().filter(a -> id.equals(a.id())).findFirst();
    }

    /** Crée un nouveau compte actif et retourne son identifiant généré. */
    Account create(String label);

    void rename(String id, String label);

    /** Bloque l'import (manuel et automatique) sans restreindre les autres opérations sur les transactions existantes. */
    void close(String id);

    /** Réactive l'import (manuel et automatique) d'un compte clos. */
    void reopen(String id);
}
