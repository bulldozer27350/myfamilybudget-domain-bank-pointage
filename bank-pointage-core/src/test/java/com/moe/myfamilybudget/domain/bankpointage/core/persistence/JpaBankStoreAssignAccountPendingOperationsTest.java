package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.ApplicationEventPublisher;

import com.moe.myfamilybudget.domain.bankpointage.model.BankImportMutatedEvent;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * CPT-11B (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.5) :
 * {@link JpaBankStore#assignAccountToPendingOperations} doit être une écriture ciblée, même
 * principe que {@link JpaBankStore#assignAccountToTransactions} (CPT-07, voir
 * {@code JpaBankStoreAssignAccountTest}) — jamais les 9 autres repositories du silo.
 */
@ExtendWith(JpaAccountStoreTest.WorkspaceExtension.class)
class JpaBankStoreAssignAccountPendingOperationsTest {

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
    @DisplayName("assignAccountToPendingOperations rattache les operations trouvees au compte donne")
    void testAssignsAccountToFoundPendingOperations() {
        BankPendingOperationEntity op1 = newPendingOperation("op-1");
        BankPendingOperationEntity op2 = newPendingOperation("op-2");
        when(pendingOperationRepository.findAllByWorkspaceIdAndIdIn(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, List.of("op-1", "op-2"))).thenReturn(List.of(op1, op2));

        store.assignAccountToPendingOperations(List.of("op-1", "op-2"), "compte-principal");

        assertAccountId(op1, "compte-principal");
        assertAccountId(op2, "compte-principal");
        verify(pendingOperationRepository).saveAll(List.of(op1, op2));
        verify(eventPublisher).publishEvent(any(BankImportMutatedEvent.class));
    }

    @Test
    @DisplayName("assignAccountToPendingOperations ignore silencieusement les identifiants introuvables")
    void testIgnoresUnknownIds() {
        when(pendingOperationRepository.findAllByWorkspaceIdAndIdIn(any(), anyList())).thenReturn(List.of());

        store.assignAccountToPendingOperations(List.of("op-disparue"), "compte-principal");

        verify(pendingOperationRepository, never()).saveAll(anyList());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("assignAccountToPendingOperations n'a aucun effet sur une liste null ou vide")
    void testNoEffectOnNullOrEmptyList() {
        store.assignAccountToPendingOperations(null, "compte-principal");
        store.assignAccountToPendingOperations(List.of(), "compte-principal");

        verifyNoInteractions(pendingOperationRepository, eventPublisher);
    }

    @Test
    @DisplayName("assignAccountToPendingOperations ne touche a aucune autre table du silo")
    void testDoesNotTouchUnrelatedTables() {
        BankPendingOperationEntity op = newPendingOperation("op-1");
        when(pendingOperationRepository.findAllByWorkspaceIdAndIdIn(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, List.of("op-1"))).thenReturn(List.of(op));

        store.assignAccountToPendingOperations(List.of("op-1"), "compte-principal");

        verifyNoInteractions(columnMappingRepository, categoryRepository, ruleRepository,
                transactionRepository, transactionSplitRepository, pendingOperationSplitRepository,
                matchingRepository, matchingLinkRepository, matchingLinkTxRepository);
    }

    private static BankPendingOperationEntity newPendingOperation(String id) {
        return new BankPendingOperationEntity(id, "2026-01-01", "2026-01-05", "cheque", "", "Libelle",
                BigDecimal.TEN, null, "pending", null, null, "", "");
    }

    private static void assertAccountId(BankPendingOperationEntity entity, String expected) {
        assertThat(entity.getAccountId()).isEqualTo(expected);
    }
}
