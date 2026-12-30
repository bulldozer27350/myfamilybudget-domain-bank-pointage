package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;

import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;
import com.moe.myfamilybudget.domain.bankpointage.model.BankImportMutatedEvent;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * perf-pointage-01 : {@link JpaBankStore#replaceMatchingForMonth} ne doit solliciter que les 3 repositories
 * de rapprochement ({@code bank_matching}, {@code bank_matching_link}, {@code bank_matching_link_tx}), jamais
 * les 7 autres tables du silo (transactions, categories, regles, operations en cours) — contrairement a
 * {@link JpaBankStore#updateBankImport}, qui reecrit tout. Les 10 repositories sont des doublures Mockito :
 * {@code JpaBankStore} n'a pas de constructeur allege et le but du test est justement de verifier qu'ils ne
 * sont pas tous sollicites.
 */
@ExtendWith(JpaAccountStoreTest.WorkspaceExtension.class)
class JpaBankStoreMatchingReplaceTest {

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
        // Sans ce stub, matchingLinkRepository.save(...) renvoie null par defaut (Mockito) : JpaBankStore
        // appelle aussitot getId() sur ce retour pour creer les lignes bank_matching_link_tx, d'ou une NPE des
        // qu'un test sauvegarde reellement un lien (identifiant genere en base, simule ici par un simple echo).
        when(matchingLinkRepository.save(any(BankMatchingLinkEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("replaceMatchingForMonth ne touche qu'aux 3 tables de rapprochement, jamais aux 7 autres")
    void testDoesNotTouchUnrelatedTables() {
        when(matchingLinkRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(List.of());
        when(matchingRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(Optional.empty());

        store.replaceMatchingForMonth("2026-03",
                List.of(new BankImportModel.MatchingLinkModel("ligne-1", List.of("tx-1", "tx-2"))));

        verifyNoInteractions(columnMappingRepository, categoryRepository, ruleRepository, transactionRepository,
                transactionSplitRepository, pendingOperationRepository, pendingOperationSplitRepository);
    }

    @Test
    @DisplayName("replaceMatchingForMonth cree la ligne bank_matching du mois si elle n'existe pas encore")
    void testCreatesMatchingRowWhenAbsent() {
        when(matchingLinkRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(List.of());
        when(matchingRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(Optional.empty());

        store.replaceMatchingForMonth("2026-03", List.of());

        verify(matchingRepository).saveAndFlush(any(BankMatchingEntity.class));
    }

    @Test
    @DisplayName("replaceMatchingForMonth ne reinsere pas la ligne bank_matching si elle existe deja")
    void testDoesNotReinsertExistingMatchingRow() {
        when(matchingLinkRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(List.of());
        when(matchingRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(Optional.of(new BankMatchingEntity("2026-03")));

        store.replaceMatchingForMonth("2026-03", List.of());

        verify(matchingRepository, never()).saveAndFlush(any(BankMatchingEntity.class));
    }

    @Test
    @DisplayName("replaceMatchingForMonth supprime les anciens liens du mois avant d'inserer les nouveaux")
    void testReplacesExistingLinks() {
        BankMatchingLinkEntity existing = new BankMatchingLinkEntity("2026-03", "ancienne-ligne");
        when(matchingLinkRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(List.of(existing));
        when(matchingRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(Optional.of(new BankMatchingEntity("2026-03")));

        store.replaceMatchingForMonth("2026-03",
                List.of(new BankImportModel.MatchingLinkModel("nouvelle-ligne", List.of("tx-9"))));

        InOrder deleteOrder = inOrder(matchingLinkTxRepository, matchingLinkRepository);
        deleteOrder.verify(matchingLinkTxRepository).deleteByMatchingLinkIdIn(anyList());
        deleteOrder.verify(matchingLinkTxRepository).flush();
        deleteOrder.verify(matchingLinkRepository).deleteAllInBatch(List.of(existing));
        ArgumentCaptor<BankMatchingLinkEntity> savedLink = ArgumentCaptor.forClass(BankMatchingLinkEntity.class);
        verify(matchingLinkRepository).save(savedLink.capture());
        assertThat(savedLink.getValue().getMonth()).isEqualTo("2026-03");
        assertThat(savedLink.getValue().getBudgetLineId()).isEqualTo("nouvelle-ligne");
    }

    @Test
    @DisplayName("replaceMatchingForMonth publie un BankImportMutatedEvent, comme les autres ecritures")
    void testPublishesMutatedEvent() {
        when(matchingLinkRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(List.of());
        when(matchingRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(Optional.empty());

        store.replaceMatchingForMonth("2026-03", List.of());

        verify(eventPublisher).publishEvent(any(BankImportMutatedEvent.class));
    }

    @Test
    @DisplayName("replaceMatchingForMonth accepte une liste de liens null (equivalent a une liste vide)")
    void testAcceptsNullLinks() {
        when(matchingLinkRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(List.of());
        when(matchingRepository.findByWorkspaceIdAndMonth(WorkspaceContext.SINGLE_USER_WORKSPACE_ID, "2026-03")).thenReturn(Optional.empty());

        store.replaceMatchingForMonth("2026-03", null);

        verify(matchingLinkRepository, never()).save(any(BankMatchingLinkEntity.class));
    }
}
