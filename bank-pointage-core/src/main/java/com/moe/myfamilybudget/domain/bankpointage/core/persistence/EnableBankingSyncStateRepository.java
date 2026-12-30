package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface EnableBankingSyncStateRepository extends JpaRepository<EnableBankingSyncStateEntity, String> {

    Optional<EnableBankingSyncStateEntity> findByWorkspaceIdAndAccountUid(UUID workspaceId, String accountUid);
}
