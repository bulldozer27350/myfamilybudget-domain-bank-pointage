package com.moe.myfamilybudget.domain.bankpointage.port;

import java.util.List;
import java.util.function.Function;

import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;

/**
 * Port de modification de l'import bancaire sans perte de modification concurrente (SILO-213, lot B).
 *
 * <p>Lire l'import, le modifier puis le reecrire en entier en trois temps independants perd la modification
 * d'une ecriture concurrente. Ce port fait les trois dans une unite de travail unique : l'implementation lit
 * l'import <em>apres</em> avoir pris le verrou d'ecriture du silo Banque/Pointage, applique la modification
 * puis ecrit l'import renvoye (aucune ecriture si {@link BankImportChange#updatedImport()} est {@code null}).
 * Le composition root fournit l'implementation ({@code BankImportCommandService}) : le silo n'a ainsi aucune
 * dependance vers l'application, ni vers un type transactionnel.
 *
 * <p>La modification s'execute sous verrou : elle reste un calcul sur l'import recu, sans appel long ni
 * lecture d'un autre silo. Une exception de la modification annule l'unite de travail et est propagee telle
 * quelle ; rien n'est ecrit.
 */
public interface BankImportModifier {

    /**
     * Lit l'import courant sous verrou, applique {@code modification}, ecrit le resultat.
     *
     * @return la valeur {@link BankImportChange#result()} de la modification
     */
    <T> T modifyBankImport(Function<BankImportModel, BankImportChange<T>> modification);

    /**
     * CPT-07 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt MyFamilyBudget) :
     * rattache les transactions désignées (typiquement {@code BankImportSummaryModel.newTransactions()}
     * d'un import qui vient d'avoir lieu) au compte courant {@code accountId}. Exposé ici, à côté de
     * {@link #modifyBankImport}, pour que la synchronisation Enable Banking
     * ({@code DefaultEnableBankingSyncService}, {@code bank-pointage-core}) puisse l'appeler sans
     * dépendre de l'application (même raisonnement que ce port) ; l'implémentation
     * ({@code BankImportCommandService}) délègue à {@link BankWriter#assignAccountToTransactions} sous
     * le même verrou de silo que {@link #modifyBankImport}.
     *
     * <p>Méthode par défaut (rétrocompatibilité binaire japicmp) : tout adaptateur existant continue de
     * compiler, mais lève si elle est appelée sans être surchargée.
     *
     * @param transactionIds identifiants des transactions à rattacher ; {@code null} ou vide : aucun effet
     * @param accountId      identifiant du compte cible
     */
    default void assignAccountToTransactions(List<String> transactionIds, String accountId) {
        throw new UnsupportedOperationException(
                "assignAccountToTransactions non supporte par cet adaptateur BankImportModifier");
    }

    /**
     * CPT-12D (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 5, lot D) :
     * transactions deja rattachees a {@code accountId}, pour relancer la detection de doublon existante
     * ({@link com.moe.myfamilybudget.domain.bankpointage.calculation.BankImportCalculationService#transactionDedupeKey})
     * scopee a ce seul compte au moment d'un import, plutot que globalement sur tout le silo. Meme principe
     * que {@link com.moe.myfamilybudget.domain.bankpointage.port.BankReader#findTransactionsByAccount}
     * (CPT-10), expose ici pour que la synchronisation Enable Banking
     * ({@code DefaultEnableBankingSyncService}, {@code bank-pointage-core}) puisse l'appeler sans dependre
     * de l'application, meme raisonnement que {@link #assignAccountToTransactions} (CPT-07).
     *
     * <p>Methode par defaut (retrocompatibilite binaire japicmp, meme raison que
     * {@link #assignAccountToTransactions}) : tout adaptateur existant continue de compiler, mais leve si
     * elle est appelee sans etre surchargee.
     *
     * @param accountId identifiant du compte ; {@code null} ou vide : liste vide
     */
    default List<BankImportModel.BankTransactionModel> findTransactionsByAccount(String accountId) {
        throw new UnsupportedOperationException(
                "findTransactionsByAccount non supporte par cet adaptateur BankImportModifier");
    }
}
