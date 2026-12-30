package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de `BankPendingOperationEntity`, etape 3 de la migration relationnelle de l'import bancaire. */
@Repository
public interface BankPendingOperationRepository extends JpaRepository<BankPendingOperationEntity, String> {

    /**
     * CPT-11A (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.5) :
     * toutes les opérations en attente d'un compte, même principe que
     * {@link BankTransactionRepository#findByAccountId} côté transactions.
     */
    List<BankPendingOperationEntity> findByAccountId(String accountId);

    List<BankPendingOperationEntity> findAllByWorkspaceId(UUID workspaceId);

    List<BankPendingOperationEntity> findByWorkspaceIdAndAccountId(UUID workspaceId, String accountId);

    List<BankPendingOperationEntity> findAllByWorkspaceIdAndIdIn(UUID workspaceId, Collection<String> ids);

    void deleteAllByWorkspaceId(UUID workspaceId);
}
