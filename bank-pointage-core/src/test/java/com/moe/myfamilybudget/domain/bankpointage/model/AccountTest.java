package com.moe.myfamilybudget.domain.bankpointage.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccountTest {

    @Test
    @DisplayName("create génère un identifiant et un statut ACTIF par défaut")
    void testCreateDefaults() {
        Account account = Account.create("Compte principal");

        assertThat(account.id()).isNotBlank();
        assertThat(account.status()).isEqualTo(Account.STATUS_ACTIF);
        assertThat(account.isActif()).isTrue();
    }

    @Test
    @DisplayName("un identifiant ou un statut vide/null est généré/par défaut plutôt que conservé tel quel")
    void testBlankIdAndStatusDefaulted() {
        Account account = new Account("", "Livret", "  ");

        assertThat(account.id()).isNotBlank();
        assertThat(account.status()).isEqualTo(Account.STATUS_ACTIF);
    }

    @Test
    @DisplayName("un statut explicite CLOS est conservé")
    void testExplicitClosedStatusKept() {
        Account account = new Account("a1", "Livret", Account.STATUS_CLOS);

        assertThat(account.status()).isEqualTo(Account.STATUS_CLOS);
        assertThat(account.isActif()).isFalse();
    }
}
