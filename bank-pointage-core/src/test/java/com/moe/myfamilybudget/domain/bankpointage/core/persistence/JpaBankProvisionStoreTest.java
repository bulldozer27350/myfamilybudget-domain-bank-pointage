package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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

import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(JpaBankProvisionStoreTest.WorkspaceExtension.class)
class JpaBankProvisionStoreTest {

    static class WorkspaceExtension implements InvocationInterceptor {
        @Override
        public void interceptTestMethod(Invocation<Void> invocation,
                                        ReflectiveInvocationContext<java.lang.reflect.Method> invocationContext,
                                        ExtensionContext extensionContext) throws Throwable {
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

    private InMemoryBankLineProvisionRepository repository;
    private JpaBankProvisionStore store;

    @BeforeEach
    void setUp() {
        repository = new InMemoryBankLineProvisionRepository();
        store = new JpaBankProvisionStore(repository);
    }

    @Test
    @DisplayName("toggleProvision crée une provision cochée si elle n'existe pas")
    void testToggleProvisionNew() {
        boolean result = store.toggleProvision("2026-03", "c1");
        assertThat(result).isTrue();
        assertThat(store.isProvisioned("2026-03", "c1")).isTrue();
    }

    private static BankLineProvisionEntity entity(String month, String lineId, boolean provisioned) {
        BankLineProvisionEntity e = new BankLineProvisionEntity(month, lineId, provisioned);
        e.setWorkspaceId(WorkspaceContext.SINGLE_USER_WORKSPACE_ID);
        return e;
    }

    @Test
    @DisplayName("toggleProvision inverse l'état si l'entité existe")
    void testToggleProvisionExisting() {
        repository.save(entity("2026-03", "c1", true));

        boolean result = store.toggleProvision("2026-03", "c1");
        assertThat(result).isFalse();
        assertThat(store.isProvisioned("2026-03", "c1")).isFalse();

        boolean result2 = store.toggleProvision("2026-03", "c1");
        assertThat(result2).isTrue();
        assertThat(store.isProvisioned("2026-03", "c1")).isTrue();
    }

    @Test
    @DisplayName("getProvisionedLineIds retourne les ids cochés pour le mois")
    void testGetProvisionedLineIds() {
        repository.save(entity("2026-03", "c1", true));
        repository.save(entity("2026-03", "c2", false));
        repository.save(entity("2026-03", "c3", true));
        repository.save(entity("2026-04", "c1", true));

        Set<String> provisioned = store.getProvisionedLineIds("2026-03");
        assertThat(provisioned).containsExactlyInAnyOrder("c1", "c3");
    }

    private static class InMemoryBankLineProvisionRepository implements BankLineProvisionRepository {
        private final List<BankLineProvisionEntity> items = new ArrayList<>();
        private long seq = 1;

        @Override
        public List<BankLineProvisionEntity> findAllByMonth(String month) {
            return items.stream().filter(e -> month.equals(e.getMonth())).toList();
        }

        @Override
        public Optional<BankLineProvisionEntity> findByMonthAndBudgetLineId(String month, String budgetLineId) {
            return items.stream()
                    .filter(e -> month.equals(e.getMonth()) && budgetLineId.equals(e.getBudgetLineId()))
                    .findFirst();
        }

        @Override
        public void deleteAllByMonth(String month) {
            items.removeIf(e -> month.equals(e.getMonth()));
        }

        @Override
        public List<BankLineProvisionEntity> findAllByWorkspaceId(UUID workspaceId) {
            return items.stream().filter(e -> workspaceId.equals(e.getWorkspaceId())).toList();
        }

        @Override
        public List<BankLineProvisionEntity> findAllByWorkspaceIdAndMonth(UUID workspaceId, String month) {
            return items.stream()
                    .filter(e -> workspaceId.equals(e.getWorkspaceId()) && month.equals(e.getMonth()))
                    .toList();
        }

        @Override
        public Optional<BankLineProvisionEntity> findByWorkspaceIdAndMonthAndBudgetLineId(UUID workspaceId, String month, String budgetLineId) {
            return items.stream()
                    .filter(e -> workspaceId.equals(e.getWorkspaceId()) && month.equals(e.getMonth()) && budgetLineId.equals(e.getBudgetLineId()))
                    .findFirst();
        }

        @Override
        public <S extends BankLineProvisionEntity> S save(S entity) {
            if (entity.getId() == null) {
                entity.setId(seq++);
                items.add(entity);
            } else {
                for (int i = 0; i < items.size(); i++) {
                    if (items.get(i).getId().equals(entity.getId())) {
                        items.set(i, entity);
                        return entity;
                    }
                }
                items.add(entity);
            }
            return entity;
        }

        @Override public <S extends BankLineProvisionEntity> List<S> saveAll(Iterable<S> entities) { throw new UnsupportedOperationException(); }
        @Override public Optional<BankLineProvisionEntity> findById(Long aLong) { throw new UnsupportedOperationException(); }
        @Override public boolean existsById(Long aLong) { throw new UnsupportedOperationException(); }
        @Override public List<BankLineProvisionEntity> findAll() { return List.copyOf(items); }
        @Override public List<BankLineProvisionEntity> findAllById(Iterable<Long> longs) { throw new UnsupportedOperationException(); }
        @Override public long count() { return items.size(); }
        @Override public void deleteById(Long aLong) { throw new UnsupportedOperationException(); }
        @Override public void delete(BankLineProvisionEntity entity) { items.remove(entity); }
        @Override public void deleteAllById(Iterable<? extends Long> longs) { throw new UnsupportedOperationException(); }
        @Override public void deleteAll(Iterable<? extends BankLineProvisionEntity> entities) { throw new UnsupportedOperationException(); }
        @Override public void deleteAll() { items.clear(); }
        @Override public void flush() {}
        @Override public <S extends BankLineProvisionEntity> S saveAndFlush(S entity) { return save(entity); }
        @Override public <S extends BankLineProvisionEntity> List<S> saveAllAndFlush(Iterable<S> entities) { throw new UnsupportedOperationException(); }
        @Override public void deleteAllInBatch(Iterable<BankLineProvisionEntity> entities) { throw new UnsupportedOperationException(); }
        @Override public void deleteAllByIdInBatch(Iterable<Long> longs) { throw new UnsupportedOperationException(); }
        @Override public void deleteAllInBatch() { items.clear(); }
        @Override public BankLineProvisionEntity getOne(Long aLong) { throw new UnsupportedOperationException(); }
        @Override public BankLineProvisionEntity getById(Long aLong) { throw new UnsupportedOperationException(); }
        @Override public BankLineProvisionEntity getReferenceById(Long aLong) { throw new UnsupportedOperationException(); }
        @Override public <S extends BankLineProvisionEntity> Optional<S> findOne(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends BankLineProvisionEntity> List<S> findAll(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends BankLineProvisionEntity> List<S> findAll(Example<S> example, Sort sort) { throw new UnsupportedOperationException(); }
        @Override public <S extends BankLineProvisionEntity> Page<S> findAll(Example<S> example, Pageable pageable) { throw new UnsupportedOperationException(); }
        @Override public <S extends BankLineProvisionEntity> long count(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends BankLineProvisionEntity> boolean exists(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends BankLineProvisionEntity, R> R findBy(Example<S> example, Function<FetchableFluentQuery<S>, R> queryFunction) { throw new UnsupportedOperationException(); }
        @Override public List<BankLineProvisionEntity> findAll(Sort sort) { throw new UnsupportedOperationException(); }
        @Override public Page<BankLineProvisionEntity> findAll(Pageable pageable) { throw new UnsupportedOperationException(); }
    }
}
