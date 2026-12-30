package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.ApplicationEventPublisher;

import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * CPT-10 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.3) :
 * {@link JpaBankStore#findTransactionsByAccount} alimente la détection de doublon scopée au compte de
 * destination d'un déplacement.
 */
@ExtendWith(JpaAccountStoreTest.WorkspaceExtension.class)
class JpaBankStoreFindByAccountTest {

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
    @DisplayName("findTransactionsByAccount renvoie les transactions du compte, ventilations incluses")
    void testReturnsTransactionsOfAccount() {
        BankTransactionEntity tx = new BankTransactionEntity("tx-1", "2026-01-15", "LOYER", "AUTRE", new BigDecimal("-650.00"), null);
        tx.setAccountId("compte-a");
        when(transactionRepository.findByWorkspaceIdAndAccountId(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "compte-a")).thenReturn(List.of(tx));
        when(transactionSplitRepository.findByTransactionIdIn(List.of("tx-1"))).thenReturn(List.of());

        List<BankImportModel.BankTransactionModel> result = store.findTransactionsByAccount("compte-a");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("tx-1");
        assertThat(result.get(0).label()).isEqualTo("LOYER");
    }

    @Test
    @DisplayName("findTransactionsByAccount renvoie une liste vide sans requête pour un identifiant null ou vide")
    void testEmptyOrBlankAccountId() {
        assertThat(store.findTransactionsByAccount(null)).isEmpty();
        assertThat(store.findTransactionsByAccount("")).isEmpty();
        assertThat(store.findTransactionsByAccount("   ")).isEmpty();

        verifyNoInteractions(transactionRepository);
    }

    @Test
    @DisplayName("findTransactionsByAccount renvoie une liste vide si le compte n'a aucune transaction")
    void testNoTransactionsForAccount() {
        when(transactionRepository.findByWorkspaceIdAndAccountId(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "compte-vide")).thenReturn(List.of());

        List<BankImportModel.BankTransactionModel> result = store.findTransactionsByAccount("compte-vide");

        assertThat(result).isEmpty();
        verify(transactionRepository, never()).findByWorkspaceIdAndAccountId(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "autre");
        verifyNoInteractions(transactionSplitRepository);
    }
}
