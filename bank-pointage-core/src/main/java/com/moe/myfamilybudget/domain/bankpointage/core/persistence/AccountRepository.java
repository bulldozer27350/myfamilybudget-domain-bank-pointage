package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Repository de {@link AccountEntity} (CPT-01). */
@Repository
public interface AccountRepository extends JpaRepository<AccountEntity, String> {

    List<AccountEntity> findAllByWorkspaceId(UUID workspaceId);

    Optional<AccountEntity> findByWorkspaceIdAndId(UUID workspaceId, String id);
}
