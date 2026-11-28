package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moe.myfamilybudget.domain.bankpointage.port.BankProvisionStore;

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
        return repository.findAllByMonth(monthISO).stream()
                .filter(BankLineProvisionEntity::isProvisioned)
                .map(BankLineProvisionEntity::getBudgetLineId)
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isProvisioned(String monthISO, String budgetLineId) {
        if (monthISO == null || budgetLineId == null) {
            return false;
        }
        return repository.findByMonthAndBudgetLineId(monthISO, budgetLineId)
                .map(BankLineProvisionEntity::isProvisioned)
                .orElse(false);
    }

    @Override
    @Transactional
    public boolean toggleProvision(String monthISO, String budgetLineId) {
        if (monthISO == null || budgetLineId == null) {
            return false;
        }
        Optional<BankLineProvisionEntity> opt = repository.findByMonthAndBudgetLineId(monthISO, budgetLineId);
        if (opt.isPresent()) {
            BankLineProvisionEntity entity = opt.get();
            boolean next = !entity.isProvisioned();
            entity.setProvisioned(next);
            repository.save(entity);
            return next;
        } else {
            BankLineProvisionEntity entity = new BankLineProvisionEntity(monthISO, budgetLineId, true);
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
        Optional<BankLineProvisionEntity> opt = repository.findByMonthAndBudgetLineId(monthISO, budgetLineId);
        if (opt.isPresent()) {
            BankLineProvisionEntity entity = opt.get();
            entity.setProvisioned(provisioned);
            repository.save(entity);
        } else {
            BankLineProvisionEntity entity = new BankLineProvisionEntity(monthISO, budgetLineId, provisioned);
            repository.save(entity);
        }
    }

    @Override
    public List<BankProvisionItem> getAllProvisions() {
        return repository.findAll().stream()
                .map(e -> new BankProvisionItem(e.getMonth(), e.getBudgetLineId(), e.isProvisioned()))
                .toList();
    }
}
