package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.InvocationInterceptor;
import org.junit.jupiter.api.extension.ReflectiveInvocationContext;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery.FetchableFluentQuery;

import com.moe.myfamilybudget.domain.bankpointage.model.Account;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(JpaAccountStoreTest.WorkspaceExtension.class)
class JpaAccountStoreTest {

    static class WorkspaceExtension implements InvocationInterceptor {
        @Override
        public void interceptTestMethod(Invocation<Void> invocation,
                                        ReflectiveInvocationContext<java.lang.reflect.Method> invocationContext,
                                        ExtensionContext extensionContext) throws Throwable {
            UUID previous = WorkspaceContext.currentWorkspaceId().orElse(null);
            try {
                WorkspaceContext.callInWorkspace(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, () -> {
                    try {
                        invocation.proceed();
                        return null;
                    } catch (Throwable t) {
                        throw new WrappedThrowable(t);
                    }
                });
            } catch (WrappedThrowable w) {
                throw w.getCause();
            }
        }
    }

    private static class WrappedThrowable extends RuntimeException {
        WrappedThrowable(Throwable cause) { super(cause); }
    }

    private InMemoryAccountRepository repository;
    private JpaAccountStore store;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAccountRepository();
        store = new JpaAccountStore(repository);
    }

    @Test
    @DisplayName("create enregistre un nouveau compte actif avec un identifiant généré")
    void testCreate() {
        Account account = store.create("Compte principal");

        assertThat(account.id()).isNotBlank();
        assertThat(account.label()).isEqualTo("Compte principal");
        assertThat(account.status()).isEqualTo(Account.STATUS_ACTIF);
        assertThat(store.findAll()).containsExactly(account);
    }

    @Test
    @DisplayName("rename change le libellé sans toucher au statut")
    void testRename() {
        Account account = store.create("Compte pro");

        store.rename(account.id(), "Compte professionnel");

        Account renamed = store.findAll().get(0);
        assertThat(renamed.id()).isEqualTo(account.id());
        assertThat(renamed.label()).isEqualTo("Compte professionnel");
        assertThat(renamed.status()).isEqualTo(Account.STATUS_ACTIF);
    }

    @Test
    @DisplayName("close puis reopen basculent le statut sans perdre le libellé")
    void testCloseThenReopen() {
        Account account = store.create("Livret A");

        store.close(account.id());
        assertThat(store.findAll().get(0).status()).isEqualTo(Account.STATUS_CLOS);

        store.reopen(account.id());
        Account reopened = store.findAll().get(0);
        assertThat(reopened.status()).isEqualTo(Account.STATUS_ACTIF);
        assertThat(reopened.label()).isEqualTo("Livret A");
    }

    @Test
    @DisplayName("rename/close/reopen échouent si le compte n'existe pas")
    void testUnknownAccount() {
        assertThatThrownBy(() -> store.rename("inconnu", "x")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> store.close("inconnu")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> store.reopen("inconnu")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("CPT-20B : updateBalanceSettings renseigne les 4 réglages de solde du compte")
    void testUpdateBalanceSettings() {
        Account account = store.create("Compte joint");

        store.updateBalanceSettings(account.id(), new BigDecimal("1000.00"), "2026-01-01",
                Account.PIVOT_MODE_MANUAL, new BigDecimal("1500.50"));

        Account updated = store.findAll().get(0);
        assertThat(updated.initialBalance()).isEqualByComparingTo("1000.00");
        assertThat(updated.pivotDate()).isEqualTo("2026-01-01");
        assertThat(updated.pivotMode()).isEqualTo(Account.PIVOT_MODE_MANUAL);
        assertThat(updated.balanceAtPivotDate()).isEqualByComparingTo("1500.50");
        assertThat(updated.label()).isEqualTo("Compte joint");
        assertThat(updated.status()).isEqualTo(Account.STATUS_ACTIF);
    }

    @Test
    @DisplayName("CPT-20B : updateBalanceSettings échoue si le compte n'existe pas")
    void testUpdateBalanceSettingsUnknownAccount() {
        assertThatThrownBy(() -> store.updateBalanceSettings("inconnu", BigDecimal.TEN, "2026-01-01",
                Account.PIVOT_MODE_AUTO, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("CPT-07 : findById retrouve un compte existant par son identifiant")
    void testFindById() {
        Account account = store.create("Compte joint");

        Optional<Account> found = store.findById(account.id());

        assertThat(found).contains(account);
    }

    @Test
    @DisplayName("CPT-07 : findById renvoie vide pour un identifiant inconnu ou null")
    void testFindByIdUnknownOrNull() {
        store.create("Compte joint");

        assertThat(store.findById("inconnu")).isEmpty();
        assertThat(store.findById(null)).isEmpty();
    }

    @Test
    @DisplayName("CPT-21B : restore recrée un compte avec son identifiant et ses réglages de solde")
    void testRestore() {
        Account account = new Account("compte-restaure", "Compte joint", Account.STATUS_ACTIF,
                new BigDecimal("10.00"), "2026-01-01", Account.PIVOT_MODE_MANUAL, new BigDecimal("20.00"));

        store.restore(account);

        assertThat(store.findAll()).containsExactly(account);
    }

    @Test
    @DisplayName("CPT-21B : restore n'écrase jamais un compte existant")
    void testRestoreExistingAccount() {
        Account account = store.create("Compte joint");

        assertThatThrownBy(() -> store.restore(account)).isInstanceOf(IllegalArgumentException.class);
    }

    private static class InMemoryAccountRepository implements AccountRepository {
        private final List<AccountEntity> items = new ArrayList<>();

        @Override
        public List<AccountEntity> findAll() {
            return List.copyOf(items);
        }

        @Override
        public Optional<AccountEntity> findById(String id) {
            return items.stream().filter(e -> e.getId().equals(id)).findFirst();
        }

        @Override
        public List<AccountEntity> findAllByWorkspaceId(UUID workspaceId) {
            return items.stream().filter(e -> workspaceId.equals(e.getWorkspaceId())).toList();
        }

        @Override
        public Optional<AccountEntity> findByWorkspaceIdAndId(UUID workspaceId, String id) {
            return items.stream()
                    .filter(e -> workspaceId.equals(e.getWorkspaceId()) && e.getId().equals(id))
                    .findFirst();
        }

        @Override
        public <S extends AccountEntity> S save(S entity) {
            items.removeIf(e -> e.getId().equals(entity.getId()));
            items.add(entity);
            return entity;
        }

        @Override public <S extends AccountEntity> List<S> saveAll(Iterable<S> entities) { throw new UnsupportedOperationException(); }
        @Override public boolean existsById(String id) { throw new UnsupportedOperationException(); }
        @Override public List<AccountEntity> findAllById(Iterable<String> ids) { throw new UnsupportedOperationException(); }
        @Override public long count() { return items.size(); }
        @Override public void deleteById(String id) { throw new UnsupportedOperationException(); }
        @Override public void delete(AccountEntity entity) { items.remove(entity); }
        @Override public void deleteAllById(Iterable<? extends String> ids) { throw new UnsupportedOperationException(); }
        @Override public void deleteAll(Iterable<? extends AccountEntity> entities) { throw new UnsupportedOperationException(); }
        @Override public void deleteAll() { items.clear(); }
        @Override public void flush() {}
        @Override public <S extends AccountEntity> S saveAndFlush(S entity) { return save(entity); }
        @Override public <S extends AccountEntity> List<S> saveAllAndFlush(Iterable<S> entities) { throw new UnsupportedOperationException(); }
        @Override public void deleteAllInBatch(Iterable<AccountEntity> entities) { throw new UnsupportedOperationException(); }
        @Override public void deleteAllByIdInBatch(Iterable<String> ids) { throw new UnsupportedOperationException(); }
        @Override public void deleteAllInBatch() { items.clear(); }
        @Override public AccountEntity getOne(String id) { throw new UnsupportedOperationException(); }
        @Override public AccountEntity getById(String id) { throw new UnsupportedOperationException(); }
        @Override public AccountEntity getReferenceById(String id) { throw new UnsupportedOperationException(); }
        @Override public <S extends AccountEntity> Optional<S> findOne(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends AccountEntity> List<S> findAll(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends AccountEntity> List<S> findAll(Example<S> example, Sort sort) { throw new UnsupportedOperationException(); }
        @Override public <S extends AccountEntity> Page<S> findAll(Example<S> example, Pageable pageable) { throw new UnsupportedOperationException(); }
        @Override public <S extends AccountEntity> long count(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends AccountEntity> boolean exists(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends AccountEntity, R> R findBy(Example<S> example, Function<FetchableFluentQuery<S>, R> queryFunction) { throw new UnsupportedOperationException(); }
        @Override public List<AccountEntity> findAll(Sort sort) { throw new UnsupportedOperationException(); }
        @Override public Page<AccountEntity> findAll(Pageable pageable) { throw new UnsupportedOperationException(); }
    }
}
