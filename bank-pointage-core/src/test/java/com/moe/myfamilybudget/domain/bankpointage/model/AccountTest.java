package com.moe.myfamilybudget.domain.bankpointage.model;

import java.math.BigDecimal;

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

    @Test
    @DisplayName("CPT-20B : le constructeur à 3 arguments laisse les réglages de solde à null")
    void testThreeArgConstructorLeavesBalanceSettingsNull() {
        Account account = new Account("a1", "Livret", Account.STATUS_ACTIF);

        assertThat(account.initialBalance()).isNull();
        assertThat(account.pivotDate()).isNull();
        assertThat(account.pivotMode()).isNull();
        assertThat(account.balanceAtPivotDate()).isNull();
        assertThat(account.isPivotManuel()).isFalse();
    }

    @Test
    @DisplayName("create() laisse aussi les réglages de solde à null")
    void testCreateLeavesBalanceSettingsNull() {
        Account account = Account.create("Compte principal");

        assertThat(account.initialBalance()).isNull();
        assertThat(account.pivotMode()).isNull();
    }

    @Test
    @DisplayName("CPT-20B : isPivotManuel détecte le mode pivot manuel, jamais déduit d'un champ absent")
    void testIsPivotManuel() {
        Account auto = new Account("a1", "Livret", Account.STATUS_ACTIF,
                new BigDecimal("100.00"), null, Account.PIVOT_MODE_AUTO, null);
        Account manual = new Account("a2", "Livret", Account.STATUS_ACTIF,
                null, "2026-01-01", Account.PIVOT_MODE_MANUAL, new BigDecimal("1500.00"));

        assertThat(auto.isPivotManuel()).isFalse();
        assertThat(manual.isPivotManuel()).isTrue();
        assertThat(manual.balanceAtPivotDate()).isEqualByComparingTo("1500.00");
    }
}
