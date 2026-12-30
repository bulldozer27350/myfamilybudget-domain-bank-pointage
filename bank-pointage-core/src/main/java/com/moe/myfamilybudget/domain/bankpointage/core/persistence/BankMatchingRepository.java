package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de `BankMatchingEntity`, etape 3 de la migration relationnelle de l'import bancaire. */
@Repository
public interface BankMatchingRepository extends JpaRepository<BankMatchingEntity, String> {

    List<BankMatchingEntity> findAllByWorkspaceId(UUID workspaceId);

    Optional<BankMatchingEntity> findByWorkspaceIdAndMonth(UUID workspaceId, String month);

    void deleteAllByWorkspaceId(UUID workspaceId);
}
