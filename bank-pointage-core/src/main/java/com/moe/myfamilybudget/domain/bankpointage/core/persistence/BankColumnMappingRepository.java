package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de `BankColumnMappingEntity`, etape 3 de la migration relationnelle de l'import bancaire. */
@Repository
public interface BankColumnMappingRepository extends JpaRepository<BankColumnMappingEntity, Long> {

    Optional<BankColumnMappingEntity> findFirstByWorkspaceId(UUID workspaceId);

    void deleteAllByWorkspaceId(UUID workspaceId);
}
