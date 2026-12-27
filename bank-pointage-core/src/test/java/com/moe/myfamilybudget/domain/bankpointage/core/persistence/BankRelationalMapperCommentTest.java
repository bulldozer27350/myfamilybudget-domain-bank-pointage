package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CPT-09 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.4) : le
 * commentaire d'une transaction, contrairement a {@code account_id} (CPT-02/CPT-04B), fait partie
 * de {@link BankImportModel.BankTransactionModel} : il doit donc survivre a un aller-retour
 * modele -> entite -> modele via {@link BankRelationalMapper}, sans bricolage de preservation
 * particulier dans {@code JpaBankStore#rewrite}.
 */
class BankRelationalMapperCommentTest {

    @Test
    @DisplayName("toTransactionEntities puis toTransactionModel conservent le commentaire")
    void commentSurvivesRoundTrip() {
        BankImportModel.BankTransactionModel original = new BankImportModel.BankTransactionModel(
                "tx1", "2026-02-01", "BILLET SNCF PARIS", "", new BigDecimal("-45.00"), "",
                List.of(), "A verifier au retour du voyage");

        List<BankTransactionEntity> entities =
                BankRelationalMapper.toTransactionEntities(List.of(original));
        assertThat(entities).hasSize(1);
        BankTransactionEntity entity = entities.get(0);
        assertThat(entity.getComment()).isEqualTo("A verifier au retour du voyage");

        BankImportModel.BankTransactionModel reloaded =
                BankRelationalMapper.toTransactionModel(entity, List.of());
        assertThat(reloaded.comment()).isEqualTo("A verifier au retour du voyage");
    }

    @Test
    @DisplayName("Une transaction sans commentaire reste normalisee en chaine vide, jamais null")
    void missingCommentNormalizedToEmptyString() {
        BankTransactionEntity entity = new BankTransactionEntity(
                "tx2", "2026-02-02", "RESTAURANT LE BISTROT", "", new BigDecimal("-32.50"), "");
        assertThat(entity.getComment()).isNull();

        BankImportModel.BankTransactionModel reloaded =
                BankRelationalMapper.toTransactionModel(entity, List.of());
        assertThat(reloaded.comment()).isEqualTo("");
    }
}
