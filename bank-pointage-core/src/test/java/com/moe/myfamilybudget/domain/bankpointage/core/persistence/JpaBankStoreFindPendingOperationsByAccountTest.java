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
 * CPT-11A (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.5) :
 * {@link JpaBankStore#findPendingOperationsByAccount} alimente la vérification avant réaffectation
 * (CPT-11C) et la répartition par compte de la vue Pointage (CPT-12A).
 */
@ExtendWith(JpaAccountStoreTest.WorkspaceExtension.class)
class JpaBankStoreFindPendingOperationsByAccountTest {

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
    @DisplayName("findPendingOperationsByAccount renvoie les operations en attente du compte, ventilations incluses")
    void testReturnsPendingOperationsOfAccount() {
        BankPendingOperationEntity op = new BankPendingOperationEntity("op-1", "2026-01-15", "2026-01-20", "cheque",
                "", "LOYER", new BigDecimal("-650.00"), null, "pending", null, null, "", "");
        op.setAccountId("compte-a");
        when(pendingOperationRepository.findByWorkspaceIdAndAccountId(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "compte-a")).thenReturn(List.of(op));
        when(pendingOperationSplitRepository.findByPendingOperationIdIn(List.of("op-1"))).thenReturn(List.of());

        List<BankImportModel.PendingOperationModel> result = store.findPendingOperationsByAccount("compte-a");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("op-1");
        assertThat(result.get(0).label()).isEqualTo("LOYER");
    }

    @Test
    @DisplayName("findPendingOperationsByAccount renvoie une liste vide sans requete pour un identifiant null ou vide")
    void testEmptyOrBlankAccountId() {
        assertThat(store.findPendingOperationsByAccount(null)).isEmpty();
        assertThat(store.findPendingOperationsByAccount("")).isEmpty();
        assertThat(store.findPendingOperationsByAccount("   ")).isEmpty();

        verifyNoInteractions(pendingOperationRepository);
    }

    @Test
    @DisplayName("findPendingOperationsByAccount renvoie une liste vide si le compte n'a aucune operation en attente")
    void testNoPendingOperationsForAccount() {
        when(pendingOperationRepository.findByWorkspaceIdAndAccountId(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "compte-vide")).thenReturn(List.of());

        List<BankImportModel.PendingOperationModel> result = store.findPendingOperationsByAccount("compte-vide");

        assertThat(result).isEmpty();
        verify(pendingOperationRepository, never()).findByWorkspaceIdAndAccountId(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "autre");
        verifyNoInteractions(pendingOperationSplitRepository);
    }
}
