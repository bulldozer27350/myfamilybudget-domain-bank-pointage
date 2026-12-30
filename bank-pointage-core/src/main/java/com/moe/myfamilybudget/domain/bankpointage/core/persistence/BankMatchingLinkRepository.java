package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de `BankMatchingLinkEntity`, etape 3 de la migration relationnelle de l'import bancaire. */
@Repository
public interface BankMatchingLinkRepository extends JpaRepository<BankMatchingLinkEntity, Long> {

    /** Liens existants d'un mois, pour l'ecriture ciblee (perf-pointage-01) de {@code JpaBankStore}. */
    List<BankMatchingLinkEntity> findByMonth(String month);

    List<BankMatchingLinkEntity> findAllByWorkspaceId(UUID workspaceId);

    List<BankMatchingLinkEntity> findByWorkspaceIdAndMonth(UUID workspaceId, String month);

    void deleteAllByWorkspaceId(UUID workspaceId);
}
