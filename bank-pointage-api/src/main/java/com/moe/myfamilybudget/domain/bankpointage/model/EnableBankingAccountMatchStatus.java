package com.moe.myfamilybudget.domain.bankpointage.model;

/**
 * CPT-07, reste à faire (back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt
 * MyFamilyBudget, branche feature/comptes-courants-multiples) : état d'appariement d'un compte Enable
 * Banking configuré ({@code myfamilybudget.enable-banking.accounts}) avec un compte courant interne
 * ({@link Account}), que l'appariement provienne d'une association explicite
 * ({@code EnableBankingAccountLinkStore}) ou du rapprochement par libellé existant depuis CPT-06
 * ({@code DefaultEnableBankingSyncService#resolveAccount}).
 *
 * <p>Ne porte jamais l'{@code uid} technique Enable Banking : seul son libellé, déjà affiché par ailleurs
 * (cf. {@code ConnectedAccount#label()}, dépôt myfamilybudget-domain-bank-connection), franchit la
 * frontière vers l'IHM.
 */
public record EnableBankingAccountMatchStatus(
        String label,
        boolean matched,
        /** {@code null} si {@link #matched} est faux. */
        String accountId,
        /** {@code null} si {@link #matched} est faux. */
        String accountLabel) {
}
