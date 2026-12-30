package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.ApplicationEventPublisher;

import com.moe.myfamilybudget.domain.bankpointage.model.BankImportMutatedEvent;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * CPT-07 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt MyFamilyBudget) :
 * {@link JpaBankStore#assignAccountToTransactions} doit être une écriture ciblée, comme
 * {@link JpaBankStore#replaceMatchingForMonth} (voir {@code JpaBankStoreMatchingReplaceTest}) —
 * jamais les 9 autres repositories du silo.
 */
@ExtendWith(JpaAccountStoreTest.WorkspaceExtension.class)
class JpaBankStoreAssignAccountTest {

    private BankColumnMappingRepository columnMappingRepository;
    private BankCategoryRepository categoryRepository;
    private BankRuleRepository ruleRepository;
    private BankTransactionRepository transactionRepository;
    private BankTransactionSplitRepository transactionSplitRepository;
    private BankPendingOperationRepository pendingOperationRepository;
    private BankPendingOperationSplitRepository pendingOperationSplitRepository;
    private BankMatchingRepository matchingRepository;
    private BankMatchingLinkRepository matchingLinkRepository;
    private BankMatchingLinkTxRepository matchingLinkTxRepository;
    private ApplicationEventPublisher eventPublisher;
    private JpaBankStore store;

    @BeforeEach
    void setUp() {
        columnMappingRepository = mock(BankColumnMappingRepository.class);
        categoryRepository = mock(BankCategoryRepository.class);
        ruleRepository = mock(BankRuleRepository.class);
        transactionRepository = mock(BankTransactionRepository.class);
        transactionSplitRepository = mock(BankTransactionSplitRepository.class);
        pendingOperationRepository = mock(BankPendingOperationRepository.class);
        pendingOperationSplitRepository = mock(BankPendingOperationSplitRepository.class);
        matchingRepository = mock(BankMatchingRepository.class);
        matchingLinkRepository = mock(BankMatchingLinkRepository.class);
        matchingLinkTxRepository = mock(BankMatchingLinkTxRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        store = new JpaBankStore(columnMappingRepository, categoryRepository, ruleRepository, transactionRepository,
                transactionSplitRepository, pendingOperationRepository, pendingOperationSplitRepository,
                matchingRepository, matchingLinkRepository, matchingLinkTxRepository, eventPublisher);
    }

    @Test
    @DisplayName("assignAccountToTransactions rattache les transactions trouvées au compte donné")
    void testAssignsAccountToFoundTransactions() {
        BankTransactionEntity tx1 = newTransaction("tx-1");
        BankTransactionEntity tx2 = newTransaction("tx-2");
        when(transactionRepository.findAllByWorkspaceIdAndIdIn(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, List.of("tx-1", "tx-2"))).thenReturn(List.of(tx1, tx2));

        store.assignAccountToTransactions(List.of("tx-1", "tx-2"), "compte-principal");

        assertAccountId(tx1, "compte-principal");
        assertAccountId(tx2, "compte-principal");
        verify(transactionRepository).saveAll(List.of(tx1, tx2));
        verify(eventPublisher).publishEvent(any(BankImportMutatedEvent.class));
    }

    @Test
    @DisplayName("assignAccountToTransactions ignore silencieusement les identifiants introuvables")
    void testIgnoresUnknownIds() {
        when(transactionRepository.findAllByWorkspaceIdAndIdIn(any(), anyList())).thenReturn(List.of());

        store.assignAccountToTransactions(List.of("tx-disparue"), "compte-principal");

        verify(transactionRepository, never()).saveAll(anyList());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("assignAccountToTransactions n'a aucun effet sur une liste null ou vide")
    void testNoEffectOnNullOrEmptyList() {
        store.assignAccountToTransactions(null, "compte-principal");
        store.assignAccountToTransactions(List.of(), "compte-principal");

        verifyNoInteractions(transactionRepository, eventPublisher);
    }

    @Test
    @DisplayName("assignAccountToTransactions ne touche a aucune autre table du silo")
    void testDoesNotTouchUnrelatedTables() {
        BankTransactionEntity tx = newTransaction("tx-1");
        when(transactionRepository.findAllByWorkspaceIdAndIdIn(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, List.of("tx-1"))).thenReturn(List.of(tx));

        store.assignAccountToTransactions(List.of("tx-1"), "compte-principal");

        verifyNoInteractions(columnMappingRepository, categoryRepository, ruleRepository,
                transactionSplitRepository, pendingOperationRepository, pendingOperationSplitRepository,
                matchingRepository, matchingLinkRepository, matchingLinkTxRepository);
    }

    private static BankTransactionEntity newTransaction(String id) {
        return new BankTransactionEntity(id, "2026-01-01", "Libelle", "AUTRE", java.math.BigDecimal.TEN, null);
    }

    private static void assertAccountId(BankTransactionEntity entity, String expected) {
        org.assertj.core.api.Assertions.assertThat(entity.getAccountId()).isEqualTo(expected);
    }
}
