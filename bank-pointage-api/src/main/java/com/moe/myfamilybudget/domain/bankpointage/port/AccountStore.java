package com.moe.myfamilybudget.domain.bankpointage.port;

import java.util.List;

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

    /** Crée un nouveau compte actif et retourne son identifiant généré. */
    Account create(String label);

    void rename(String id, String label);

    /** Bloque l'import (manuel et automatique) sans restreindre les autres opérations sur les transactions existantes. */
    void close(String id);

    /** Réactive l'import (manuel et automatique) d'un compte clos. */
    void reopen(String id);
}
