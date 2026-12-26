package com.moe.myfamilybudget.domain.bankpointage.calculation;

import java.util.List;

import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingAccountMatchStatus;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingException;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncResult;

/**
 * Synchronisation des transactions bancaires via Enable Banking (DSP2), rattachée au silo Banque (D7).
 * L'implémentation vit dans {@code bank-pointage-core} ({@code DefaultEnableBankingSyncService}) ; le
 * déclenchement (bouton du front, planificateur) reste côté web et composition root.
 */
public interface EnableBankingSyncService {

    /** Vrai si le certificat, l'identifiant d'application et les comptes sont fournis et lisibles. */
    boolean isConfigured();

    /** Message explicatif à afficher ou journaliser quand {@link #isConfigured()} est faux. */
    String unavailableReason();

    /** @throws EnableBankingException si la synchronisation n'est pas configurée */
    EnableBankingSyncResult sync();

    /**
     * CPT-07, reste à faire (back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt
     * MyFamilyBudget) : état d'appariement de chaque compte Enable Banking configuré avec un compte
     * interne, pour l'écran « Connexion bancaire » des Paramètres. Méthode par défaut (même raison que
     * {@code AccountStore#findById}) : liste vide tant qu'aucune implémentation ne la surcharge.
     */
    default List<EnableBankingAccountMatchStatus> matchStatus() {
        return List.of();
    }

    /**
     * CPT-07, reste à faire : associe explicitement un compte Enable Banking (par son libellé, jamais
     * son {@code uid} technique) à un compte interne existant, indépendamment de toute égalité de
     * libellé — pour le cas où le libellé fourni par la banque ne correspond à aucun compte interne
     * (ex. première synchronisation d'un compte jamais déclaré côté écran de gestion des comptes).
     *
     * @throws IllegalArgumentException si {@code accountId} ne désigne aucun compte interne connu
     */
    default void linkAccount(String enableBankingLabel, String accountId) {
        throw new UnsupportedOperationException("linkAccount non pris en charge par cette implémentation");
    }
}
