package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;

import org.springframework.stereotype.Component;

import com.moe.myfamilybudget.domain.bankpointage.model.Account;
import com.moe.myfamilybudget.domain.bankpointage.port.AccountStore;

/** Implémentation JPA de {@link AccountStore} (CPT-01 à CPT-03). */
@Component
public class JpaAccountStore implements AccountStore {

    private final AccountRepository repository;

    public JpaAccountStore(AccountRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Account> findAll() {
        return repository.findAll().stream().map(this::toModel).toList();
    }

    @Override
    public Account create(String label) {
        Account account = Account.create(label);
        repository.save(new AccountEntity(account.id(), account.label(), account.status()));
        return account;
    }

    @Override
    public void rename(String id, String label) {
        AccountEntity entity = find(id);
        entity.setLabel(label);
        repository.save(entity);
    }

    @Override
    public void close(String id) {
        changeStatus(id, Account.STATUS_CLOS);
    }

    @Override
    public void reopen(String id) {
        changeStatus(id, Account.STATUS_ACTIF);
    }

    private void changeStatus(String id, String status) {
        AccountEntity entity = find(id);
        entity.setStatus(status);
        repository.save(entity);
    }

    private AccountEntity find(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Compte introuvable : " + id));
    }

    private Account toModel(AccountEntity entity) {
        return new Account(entity.getId(), entity.getLabel(), entity.getStatus());
    }
}
