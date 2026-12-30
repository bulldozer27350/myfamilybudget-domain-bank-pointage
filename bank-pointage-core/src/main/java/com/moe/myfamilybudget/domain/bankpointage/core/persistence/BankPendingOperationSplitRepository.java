package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository de `BankPendingOperationSplitEntity`, etape 3 de la migration relationnelle de l'import bancaire.
 *
 * <p>findByPendingOperationIdIn (CPT-11A) : meme principe que
 * {@link BankTransactionSplitRepository#findByTransactionIdIn} cote transactions, pour
 * {@link JpaBankStore#findPendingOperationsByAccount} — evite de charger l'integralite de la table des
 * repartitions comme le fait {@link JpaBankStore#getBankImport()}.
 */
@Repository
public interface BankPendingOperationSplitRepository extends JpaRepository<BankPendingOperationSplitEntity, String> {

    List<BankPendingOperationSplitEntity> findByPendingOperationIdIn(Collection<String> pendingOperationIds);

    List<BankPendingOperationSplitEntity> findAllByWorkspaceId(UUID workspaceId);

    void deleteAllByWorkspaceId(UUID workspaceId);
}
