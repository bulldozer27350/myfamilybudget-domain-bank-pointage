package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.moe.myfamilybudget.domain.bankpointage.model.Account;
import com.moe.myfamilybudget.domain.bankpointage.port.AccountStore;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

/** Implémentation JPA de {@link AccountStore} (CPT-01 à CPT-03, CPT-07). */
@Component
public class JpaAccountStore implements AccountStore {

    private final AccountRepository repository;

    public JpaAccountStore(AccountRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Account> findAll() {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        return repository.findAllByWorkspaceId(workspaceId).stream().map(this::toModel).toList();
    }

    /**
     * CPT-07 : surcharge la méthode par défaut de {@link AccountStore} pour ne charger qu'une seule
     * ligne (validation du compte cible avant un import) plutôt que l'intégralité de la table.
     */
    @Override
    public Optional<Account> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        return repository.findByWorkspaceIdAndId(workspaceId, id).map(this::toModel);
    }

    @Override
    public Account create(String label) {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        Account account = Account.create(label);
        AccountEntity entity = new AccountEntity(account.id(), account.label(), account.status(),
                account.initialBalance(), account.pivotDate(), account.pivotMode(), account.balanceAtPivotDate());
        entity.setWorkspaceId(workspaceId);
        repository.save(entity);
        return account;
    }

    /** CPT-21B : voir {@link AccountStore#restore}. */
    @Override
    public void restore(Account account) {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        if (repository.findByWorkspaceIdAndId(workspaceId, account.id()).isPresent()) {
            throw new IllegalArgumentException("Compte déjà existant : " + account.id());
        }
        AccountEntity entity = new AccountEntity(account.id(), account.label(), account.status(),
                account.initialBalance(), account.pivotDate(), account.pivotMode(), account.balanceAtPivotDate());
        entity.setWorkspaceId(workspaceId);
        repository.save(entity);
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

    /**
     * CPT-20B (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.7) :
     * remplacement complet des quatre réglages de solde, voir la javadoc du port
     * {@link AccountStore#updateBalanceSettings}.
     */
    @Override
    public void updateBalanceSettings(String id, BigDecimal initialBalance, String pivotDate,
            String pivotMode, BigDecimal balanceAtPivotDate) {
        AccountEntity entity = find(id);
        entity.setInitialBalance(initialBalance);
        entity.setPivotDate(pivotDate);
        entity.setPivotMode(pivotMode);
        entity.setBalanceAtPivotDate(balanceAtPivotDate);
        repository.save(entity);
    }

    private void changeStatus(String id, String status) {
        AccountEntity entity = find(id);
        entity.setStatus(status);
        repository.save(entity);
    }

    private AccountEntity find(String id) {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        return repository.findByWorkspaceIdAndId(workspaceId, id)
                .orElseThrow(() -> new IllegalArgumentException("Compte introuvable : " + id));
    }

    private Account toModel(AccountEntity entity) {
        return new Account(entity.getId(), entity.getLabel(), entity.getStatus(),
                entity.getInitialBalance(), entity.getPivotDate(), entity.getPivotMode(),
                entity.getBalanceAtPivotDate());
    }
}
