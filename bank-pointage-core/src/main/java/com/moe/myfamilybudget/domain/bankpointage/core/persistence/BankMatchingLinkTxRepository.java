package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de `BankMatchingLinkTxEntity`, etape 3 de la migration relationnelle de l'import bancaire. */
@Repository
public interface BankMatchingLinkTxRepository extends JpaRepository<BankMatchingLinkTxEntity, Long> {

    /**
     * Supprime les transactions rattachees aux liens donnes, pour l'ecriture ciblee (perf-pointage-01) de
     * {@code JpaBankStore} : purge les lignes filles avant de supprimer les {@code BankMatchingLinkEntity}
     * parents d'un seul mois (contrainte de cle etrangere).
     */
    void deleteByMatchingLinkIdIn(List<Long> matchingLinkIds);

    List<BankMatchingLinkTxEntity> findAllByWorkspaceId(UUID workspaceId);

    void deleteAllByWorkspaceId(UUID workspaceId);
}
