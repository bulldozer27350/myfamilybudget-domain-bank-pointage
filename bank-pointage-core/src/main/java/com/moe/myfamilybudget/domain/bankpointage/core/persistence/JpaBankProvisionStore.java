package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moe.myfamilybudget.domain.bankpointage.port.BankProvisionStore;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

@Component
public class JpaBankProvisionStore implements BankProvisionStore {

    private final BankLineProvisionRepository repository;

    public JpaBankProvisionStore(BankLineProvisionRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    @Override
    public Set<String> getProvisionedLineIds(String monthISO) {
        if (monthISO == null || monthISO.isBlank()) {
            return Set.of();
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        return repository.findAllByWorkspaceIdAndMonth(workspaceId, monthISO).stream()
                .filter(BankLineProvisionEntity::isProvisioned)
                .map(BankLineProvisionEntity::getBudgetLineId)
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isProvisioned(String monthISO, String budgetLineId) {
        if (monthISO == null || budgetLineId == null) {
            return false;
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        return repository.findByWorkspaceIdAndMonthAndBudgetLineId(workspaceId, monthISO, budgetLineId)
                .map(BankLineProvisionEntity::isProvisioned)
                .orElse(false);
    }

    @Override
    @Transactional
    public boolean toggleProvision(String monthISO, String budgetLineId) {
        if (monthISO == null || budgetLineId == null) {
            return false;
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        Optional<BankLineProvisionEntity> opt = repository.findByWorkspaceIdAndMonthAndBudgetLineId(workspaceId, monthISO, budgetLineId);
        if (opt.isPresent()) {
            BankLineProvisionEntity entity = opt.get();
            boolean next = !entity.isProvisioned();
            entity.setProvisioned(next);
            repository.save(entity);
            return next;
        } else {
            BankLineProvisionEntity entity = new BankLineProvisionEntity(monthISO, budgetLineId, true);
            entity.setWorkspaceId(workspaceId);
            repository.save(entity);
            return true;
        }
    }

    @Override
    @Transactional
    public void setProvision(String monthISO, String budgetLineId, boolean provisioned) {
        if (monthISO == null || budgetLineId == null) {
            return;
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        Optional<BankLineProvisionEntity> opt = repository.findByWorkspaceIdAndMonthAndBudgetLineId(workspaceId, monthISO, budgetLineId);
        if (opt.isPresent()) {
            BankLineProvisionEntity entity = opt.get();
            entity.setProvisioned(provisioned);
            repository.save(entity);
        } else {
            BankLineProvisionEntity entity = new BankLineProvisionEntity(monthISO, budgetLineId, provisioned);
            entity.setWorkspaceId(workspaceId);
            repository.save(entity);
        }
    }

    @Override
    public List<BankProvisionItem> getAllProvisions() {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        return repository.findAllByWorkspaceId(workspaceId).stream()
                .map(e -> new BankProvisionItem(e.getMonth(), e.getBudgetLineId(), e.isProvisioned()))
                .toList();
    }
}
