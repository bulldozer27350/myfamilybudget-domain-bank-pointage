package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingAccountLinkStore;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

/** Implémentation JPA de {@link EnableBankingAccountLinkStore} (CPT-07). */
@Component
public class JpaEnableBankingAccountLinkStore implements EnableBankingAccountLinkStore {

    private final EnableBankingAccountLinkRepository repository;

    public JpaEnableBankingAccountLinkStore(EnableBankingAccountLinkRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<String> findAccountId(String enableBankingLabel) {
        if (enableBankingLabel == null) {
            return Optional.empty();
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        return repository.findByWorkspaceIdAndEbLabel(workspaceId, enableBankingLabel)
                .map(EnableBankingAccountLinkEntity::getAccountId);
    }

    @Override
    public void link(String enableBankingLabel, String accountId) {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        EnableBankingAccountLinkEntity entity = repository.findByWorkspaceIdAndEbLabel(workspaceId, enableBankingLabel)
                .orElseGet(() -> {
                    EnableBankingAccountLinkEntity created = new EnableBankingAccountLinkEntity(enableBankingLabel, accountId);
                    created.setWorkspaceId(workspaceId);
                    return created;
                });
        entity.setAccountId(accountId);
        repository.save(entity);
    }
}
