package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingSyncStateStore;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

/**
 * Implémentation JPA de {@link EnableBankingSyncStateStore} : une ligne par compte, remplacée à chaque
 * synchronisation (même table qu'avant SILO-170). Rejoint le silo Banque avec SILO-213.
 */
@Component
public class JpaEnableBankingSyncStateStore implements EnableBankingSyncStateStore {

    private final EnableBankingSyncStateRepository repository;

    public JpaEnableBankingSyncStateStore(EnableBankingSyncStateRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<String> findLastBookingDate(String accountUid) {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        return repository.findByWorkspaceIdAndAccountUid(workspaceId, accountUid)
                .map(EnableBankingSyncStateEntity::getLastBookingDate);
    }

    @Override
    public void save(String accountUid, String lastBookingDate, Instant lastSyncAt) {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        EnableBankingSyncStateEntity entity = repository.findByWorkspaceIdAndAccountUid(workspaceId, accountUid)
                .orElseGet(() -> {
                    EnableBankingSyncStateEntity created = new EnableBankingSyncStateEntity(accountUid, lastBookingDate, lastSyncAt);
                    created.setWorkspaceId(workspaceId);
                    return created;
                });
        entity.setLastBookingDate(lastBookingDate);
        entity.setLastSyncAt(lastSyncAt);
        repository.save(entity);
    }
}
