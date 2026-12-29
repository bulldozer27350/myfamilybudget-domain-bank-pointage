package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingAccountLinkStore;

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
        return repository.findById(enableBankingLabel).map(EnableBankingAccountLinkEntity::getAccountId);
    }

    @Override
    public void link(String enableBankingLabel, String accountId) {
        repository.save(new EnableBankingAccountLinkEntity(enableBankingLabel, accountId));
    }
}
