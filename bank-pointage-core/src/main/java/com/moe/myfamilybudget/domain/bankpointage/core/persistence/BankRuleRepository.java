package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de `BankRuleEntity`, etape 3 de la migration relationnelle de l'import bancaire. */
@Repository
public interface BankRuleRepository extends JpaRepository<BankRuleEntity, String> {

    List<BankRuleEntity> findAllByWorkspaceId(UUID workspaceId);

    void deleteAllByWorkspaceId(UUID workspaceId);
}
