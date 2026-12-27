package com.moe.myfamilybudget.domain.bankpointage.model;

/**
 * CPT-10 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.3) : conflit de
 * doublon détecté lorsqu'une transaction candidate au déplacement ({@code movedTransactionId})
 * correspond, par la clé de déduplication habituelle (date, libellé, montant), à une transaction déjà
 * présente dans le compte de destination ({@code existingInTarget}).
 */
public record TransactionMoveConflictModel(
        String movedTransactionId,
        BankImportModel.BankTransactionModel existingInTarget
) {
}
