package com.moe.myfamilybudget.domain.bankpointage.port;

import java.util.Optional;

/**
 * Port de persistance de l'association explicite entre un compte Enable Banking (identifié par son
 * libellé, jamais son {@code uid} technique) et un compte courant interne ({@code Account}), CPT-07
 * (back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt MyFamilyBudget, branche
 * feature/comptes-courants-multiples).
 */
public interface EnableBankingAccountLinkStore {

    /** Compte interne associé à ce libellé Enable Banking, s'il existe. */
    Optional<String> findAccountId(String enableBankingLabel);

    /**
     * Associe (ou réassocie) un libellé Enable Banking à un compte interne. Un libellé donné ne peut
     * être associé qu'à un seul compte à la fois : associer de nouveau le même libellé remplace
     * l'association précédente.
     */
    void link(String enableBankingLabel, String accountId);
}
