package com.moe.myfamilybudget.domain.bankpointage.core.persistence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;
import com.moe.myfamilybudget.domain.bankpointage.model.BankImportMutatedEvent;
import com.moe.myfamilybudget.domain.bankpointage.model.BankTransactionPage;
import com.moe.myfamilybudget.domain.bankpointage.port.BankReader;
import com.moe.myfamilybudget.domain.bankpointage.port.BankSnapshotWriter;
import com.moe.myfamilybudget.domain.bankpointage.port.BankTransactionPageReader;
import com.moe.myfamilybudget.domain.bankpointage.port.BankWriter;
import com.moe.myfamilybudget.infra.jpa.workspace.WorkspaceContext;

/**
 * Adaptateur JPA du silo Banque/Pointage : implemente {@link BankReader}, {@link BankWriter} et
 * {@link BankSnapshotWriter} directement sur le schema relationnel introduit par l'etape 1/5 de la
 * migration (areas/bank-pointage-relational-migration.md, cote projet : {@code bank-reloc-core-1} a
 * {@code -10}), sans passer par le cache global ni par le {@code PersistenceManager}.
 *
 * <p><strong>Etape 3/5</strong> : avant cette classe, l'import bancaire etait stocke comme un document JSON
 * unique ({@code bank_import_document}, voir {@link BankImportDocumentEntity}). Cette table n'est plus lue
 * ni ecrite a partir d'ici (elle reste en base intacte, comme copie de secours, jusqu'a l'etape 5) ; seule
 * {@code com.moe.myfamilybudget.server.internal.migration.BankImportRelationalMigration} (depot
 * MyFamilyBudget, etape 2/5) la lit encore, une seule fois, pour peupler le schema relationnel au moment de
 * la mise a jour.
 *
 * <p>Les ecritures ne s'appellent que dans une transaction deja ouverte ({@code TransactionRunner}) et apres
 * la prise du verrou du silo ({@code MutationSilo.BANK_POINTAGE}) par l'appelant : l'adaptateur ne porte ni
 * {@code @Transactional} ni verrou. Chaque ecriture remplace l'integralite des tables par l'import resultant
 * (suppression puis insertion, dans un ordre qui respecte les contraintes de cle etrangere entre tables :
 * enfants avant parents a la suppression, parents avant enfants a l'insertion). Pas de relation JPA
 * {@code @OneToMany}/{@code @ManyToOne} entre entites : la lecture charge systematiquement l'integralite de
 * chaque table et recompose les listes en memoire ({@link BankRelationalMapper}), ce qui evite tout risque
 * de requetes N+1 — le cas d'usage n'est jamais une navigation entite par entite, mais toujours un
 * chargement ou un remplacement complet.
 *
 * <p>Lecture : sans ligne en base, un import vide est restitue (aucun consommateur ne recoit {@code null}).
 *
 * <p>Apres chaque ecriture, un {@link BankImportMutatedEvent} est publie : l'ecoute apres commit declenche le
 * controle automatique des notifications, comme avant l'etape 3.
 *
 * <p><strong>Etape 4/5</strong> : {@link BankTransactionPageReader#findTransactions} complete {@link BankReader}
 * (qui reste un chargement complet) par une lecture paginee et filtree par etat de categorisation, pour
 * l'ecran de categorisation : seule la page demandee est chargee en memoire (serveur comme navigateur),
 * via l'index {@code bank_transaction_category_id_idx} (changeSet {@code bank-reloc-core-4}).
 *
 * <p><strong>perf-pointage-01</strong> : {@link #replaceMatchingForMonth} deroge a la regle de remplacement
 * complet ci-dessus. Un pointage (association transaction <-> ligne de budget) ne modifie qu'un seul mois ;
 * passer par {@link #updateBankImport} pour cela recrit a chaque fois les 10 tables du silo, avec un cout
 * proportionnel a tout l'historique bancaire importe plutot qu'a la modification reelle. Cette methode ne
 * supprime/reinsere que les 3 tables de rapprochement ({@code bank_matching}, {@code bank_matching_link},
 * {@code bank_matching_link_tx}) du seul mois concerne.
 */
@Component
public class JpaBankStore implements BankReader, BankWriter, BankSnapshotWriter, BankTransactionPageReader {

    private final BankColumnMappingRepository columnMappingRepository;
    private final BankCategoryRepository categoryRepository;
    private final BankRuleRepository ruleRepository;
    private final BankTransactionRepository transactionRepository;
    private final BankTransactionSplitRepository transactionSplitRepository;
    private final BankPendingOperationRepository pendingOperationRepository;
    private final BankPendingOperationSplitRepository pendingOperationSplitRepository;
    private final BankMatchingRepository matchingRepository;
    private final BankMatchingLinkRepository matchingLinkRepository;
    private final BankMatchingLinkTxRepository matchingLinkTxRepository;
    private final ApplicationEventPublisher eventPublisher;

    @PersistenceContext
    private EntityManager entityManager;

    public JpaBankStore(
            BankColumnMappingRepository columnMappingRepository,
            BankCategoryRepository categoryRepository,
            BankRuleRepository ruleRepository,
            BankTransactionRepository transactionRepository,
            BankTransactionSplitRepository transactionSplitRepository,
            BankPendingOperationRepository pendingOperationRepository,
            BankPendingOperationSplitRepository pendingOperationSplitRepository,
            BankMatchingRepository matchingRepository,
            BankMatchingLinkRepository matchingLinkRepository,
            BankMatchingLinkTxRepository matchingLinkTxRepository,
            ApplicationEventPublisher eventPublisher) {
        this.columnMappingRepository = columnMappingRepository;
        this.categoryRepository = categoryRepository;
        this.ruleRepository = ruleRepository;
        this.transactionRepository = transactionRepository;
        this.transactionSplitRepository = transactionSplitRepository;
        this.pendingOperationRepository = pendingOperationRepository;
        this.pendingOperationSplitRepository = pendingOperationSplitRepository;
        this.matchingRepository = matchingRepository;
        this.matchingLinkRepository = matchingLinkRepository;
        this.matchingLinkTxRepository = matchingLinkTxRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public BankImportModel getBankImport() {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        BankColumnMappingEntity mapping = columnMappingRepository.findFirstByWorkspaceId(workspaceId)
                .orElse(null);
        return BankRelationalMapper.toModel(
                mapping,
                categoryRepository.findAllByWorkspaceId(workspaceId),
                ruleRepository.findAllByWorkspaceId(workspaceId),
                transactionRepository.findAllByWorkspaceId(workspaceId),
                transactionSplitRepository.findAllByWorkspaceId(workspaceId),
                pendingOperationRepository.findAllByWorkspaceId(workspaceId),
                pendingOperationSplitRepository.findAllByWorkspaceId(workspaceId),
                matchingRepository.findAllByWorkspaceId(workspaceId),
                matchingLinkRepository.findAllByWorkspaceId(workspaceId),
                matchingLinkTxRepository.findAllByWorkspaceId(workspaceId));
    }

    /**
     * CPT-10 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.3) : toutes les
     * transactions (avec leurs ventilations) rattachées au compte donné, pour la détection de doublon
     * scopée au compte de destination au moment d'un déplacement. Identifiant {@code null} ou vide :
     * liste vide, sans requête (un déplacement sans compte cible n'a pas de sens).
     */
    @Override
    public List<BankImportModel.BankTransactionModel> findTransactionsByAccount(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return List.of();
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        List<BankTransactionEntity> entities = transactionRepository.findByWorkspaceIdAndAccountId(workspaceId, accountId);
        if (entities.isEmpty()) {
            return List.of();
        }
        List<String> transactionIds = entities.stream().map(BankTransactionEntity::getId).toList();
        Map<String, List<BankTransactionSplitEntity>> splitsByTransactionId = transactionSplitRepository
                .findByTransactionIdIn(transactionIds).stream()
                .collect(Collectors.groupingBy(BankTransactionSplitEntity::getTransactionId));
        return entities.stream()
                .map(tx -> BankRelationalMapper.toTransactionModel(tx,
                        splitsByTransactionId.getOrDefault(tx.getId(), List.of())))
                .toList();
    }

    /**
     * CPT-11A (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.5) : toutes
     * les opérations en attente (avec leurs ventilations) rattachées au compte donné, même principe que
     * {@link #findTransactionsByAccount}. Identifiant {@code null} ou vide : liste vide, sans requête.
     */
    @Override
    public List<BankImportModel.PendingOperationModel> findPendingOperationsByAccount(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return List.of();
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        List<BankPendingOperationEntity> entities = pendingOperationRepository.findByWorkspaceIdAndAccountId(workspaceId, accountId);
        if (entities.isEmpty()) {
            return List.of();
        }
        List<String> pendingOperationIds = entities.stream().map(BankPendingOperationEntity::getId).toList();
        Map<String, List<BankPendingOperationSplitEntity>> splitsByPendingOperationId = pendingOperationSplitRepository
                .findByPendingOperationIdIn(pendingOperationIds).stream()
                .collect(Collectors.groupingBy(BankPendingOperationSplitEntity::getPendingOperationId));
        return entities.stream()
                .map(op -> BankRelationalMapper.toPendingOperationModel(op,
                        splitsByPendingOperationId.getOrDefault(op.getId(), List.of())))
                .toList();
    }

    /**
     * Colonnes triables cote serveur (cle UI, telle qu'envoyee par le front, -> propriete de
     * {@link BankTransactionEntity}) : volontairement restreint a une whitelist plutot que de construire un
     * {@link Sort} depuis le texte client tel quel. "categoryId" (Categorie / Ventilation) est absente
     * expres : pas d'ordre total simple des lors qu'une transaction peut etre ventilee sur plusieurs
     * categories a la fois ; retombe donc sur le tri par defaut, comme toute cle non reconnue.
     */
    private static final Map<String, String> SORTABLE_COLUMNS = Map.of(
            "date", "transactionDate",
            "label", "label",
            "amount", "amount");

    /**
     * Etape 4/5 : lecture paginee, filtree par etat de categorisation et par les quatre filtres de colonne
     * (libelle, date, montant, categorie), et triee, pour l'ecran de categorisation. Chaque filtre ainsi que
     * le tri sont appliques par la base, dans la meme requete que la categorisation et avant la pagination :
     * les resultats d'un filtre, sur quelque colonne que ce soit, ou l'ordre d'un tri, ne sont jamais repartis
     * sur plusieurs pages distinctes de celles que {@link BankTransactionPage} retourne. Charge uniquement
     * les repartitions ({@code bank_transaction_split}) des transactions de la page (pas l'integralite de la
     * table), via {@link BankTransactionSplitRepository#findByTransactionIdIn}.
     *
     * <p>{@code amountFilter} est normalise ici (virgule -> point, espaces et symbole monetaire retires) afin
     * de comparer a la representation decimale brute du montant en base ({@code CAST(... AS string)}) : une
     * saisie au format affiche a l'ecran ("1 234,56 €") n'est donc pas comparee caractere a caractere a cette
     * representation brute, mais une recherche sur les chiffres significatifs (ex. "1234,56" ou "80") trouve
     * son resultat de la meme maniere, quelle que soit la page ou il se trouve.
     */
    @Override
    public BankTransactionPage findTransactions(Boolean categorized, String search, String dateFilter,
            String amountFilter, String categoryFilter, String sortBy, String sortDir, int page, int size,
            String accountId) {
        Pageable pageable = PageRequest.of(page, size, resolveSort(sortBy, sortDir));
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        String normalizedDateFilter = (dateFilter == null || dateFilter.isBlank()) ? null : dateFilter.trim();
        String normalizedAmountFilter = (amountFilter == null || amountFilter.isBlank())
                ? null
                : amountFilter.trim().replace(",", ".").replaceAll("[\\s€]", "");
        String normalizedCategoryFilter = (categoryFilter == null || categoryFilter.isBlank())
                ? null
                : categoryFilter.trim();
        String normalizedAccountId = (accountId == null || accountId.isBlank()) ? null : accountId.trim();
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        Page<BankTransactionEntity> entityPage = transactionRepository.search(workspaceId, categorized, normalizedSearch,
                normalizedDateFilter, normalizedAmountFilter, normalizedCategoryFilter, normalizedAccountId,
                pageable);

        List<String> transactionIds = entityPage.getContent().stream().map(BankTransactionEntity::getId).toList();
        Map<String, List<BankTransactionSplitEntity>> splitsByTransactionId = transactionSplitRepository
                .findByTransactionIdIn(transactionIds).stream()
                .collect(Collectors.groupingBy(BankTransactionSplitEntity::getTransactionId));

        List<BankImportModel.BankTransactionModel> transactions = entityPage.getContent().stream()
                .map(tx -> BankRelationalMapper.toTransactionModel(tx,
                        splitsByTransactionId.getOrDefault(tx.getId(), List.of())))
                .toList();

        return new BankTransactionPage(transactions, entityPage.getNumber(), entityPage.getSize(),
                entityPage.getTotalElements(), entityPage.getTotalPages());
    }

    /**
     * {@code sortBy} non reconnu (absent, vide, ou colonne non listee dans {@link #SORTABLE_COLUMNS}, par
     * exemple "categoryId") -> tri par defaut inchange (date decroissante). {@code sortDir} n'est consulte
     * que si {@code sortBy} est reconnu ; toute valeur autre que "asc" (insensible a la casse) vaut "desc".
     */
    private static Sort resolveSort(String sortBy, String sortDir) {
        String property = sortBy == null ? null : SORTABLE_COLUMNS.get(sortBy.trim().toLowerCase(Locale.ROOT));
        if (property == null) {
            return Sort.by(Sort.Direction.DESC, "transactionDate");
        }
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, property);
    }

    /** Un import {@code null} est ignore (aucune ecriture, aucun evenement), comme avant l'etape 3. */
    @Override
    public void updateBankImport(BankImportModel bankImport) {
        if (bankImport == null) {
            return;
        }
        rewrite(bankImport);
        publishMutated("updateBankImport");
    }

    /**
     * {@inheritDoc}
     *
     * <p>perf-pointage-01 : ne touche qu'aux 3 tables de rapprochement, et seulement pour {@code monthISO} —
     * voir le javadoc de la classe. La ligne {@code bank_matching} du mois n'est creee que si elle n'existe
     * pas deja (elle n'est jamais supprimee ici, contrairement a {@link #rewrite} : {@link BankMatchingEntity}
     * est un {@link org.springframework.data.domain.Persistable} toujours "nouveau", une reinsertion sur une
     * ligne deja presente violerait sa cle primaire) -- et son insertion est immediatement flushee : sans cle
     * generee par la base (contrairement a {@link BankMatchingLinkEntity}, {@code IDENTITY}), Hibernate ne
     * l'ecrit pas forcement avant les {@code bank_matching_link} qui la referencent (contrainte
     * {@code bank_matching_link_month_fkey}), d'ou une violation de cle etrangere sans ce flush explicite.
     * Meme precaution, sens inverse, pour la suppression : {@code deleteByMatchingLinkIdIn} est une methode
     * derivee Spring Data (select puis {@code entityManager.remove(...)} par entite), pas un DELETE en masse
     * immediat comme {@link org.springframework.data.jpa.repository.JpaRepository#deleteAllInBatch(Iterable)} ;
     * sans flush explicite entre les deux, le DELETE en masse qui suit sur {@code bank_matching_link} s'execute
     * alors que ses {@code bank_matching_link_tx} ne sont pas encore physiquement supprimees, ce qui viole la
     * contrainte {@code bank_matching_link_tx_link_fkey}.
     */
    @Override
    public void replaceMatchingForMonth(String monthISO, List<BankImportModel.MatchingLinkModel> links) {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        List<BankMatchingLinkEntity> existingLinks = matchingLinkRepository.findByWorkspaceIdAndMonth(workspaceId, monthISO);
        if (!existingLinks.isEmpty()) {
            matchingLinkTxRepository.deleteByMatchingLinkIdIn(
                    existingLinks.stream().map(BankMatchingLinkEntity::getId).toList());
            matchingLinkTxRepository.flush();
            matchingLinkRepository.deleteAllInBatch(existingLinks);
        }
        if (matchingRepository.findByWorkspaceIdAndMonth(workspaceId, monthISO).isEmpty()) {
            BankMatchingEntity matching = new BankMatchingEntity(monthISO);
            matching.setWorkspaceId(workspaceId);
            matchingRepository.saveAndFlush(matching);
        }
        List<BankMatchingLinkTxEntity> allLinkTxRows = new ArrayList<>();
        for (BankImportModel.MatchingLinkModel link : links == null ? List.<BankImportModel.MatchingLinkModel>of()
                : links) {
            BankMatchingLinkEntity linkEntity = new BankMatchingLinkEntity(monthISO, link.budgetLineId());
            linkEntity.setWorkspaceId(workspaceId);
            BankMatchingLinkEntity savedLink = matchingLinkRepository.save(linkEntity);
            for (String txId : link.txIds()) {
                BankMatchingLinkTxEntity txRow = new BankMatchingLinkTxEntity(savedLink.getId(), txId);
                txRow.setWorkspaceId(workspaceId);
                allLinkTxRows.add(txRow);
            }
        }
        matchingLinkTxRepository.saveAll(allLinkTxRows);
        publishMutated("replaceMatchingForMonth");
    }

    /** Import de l'import bancaire ({@code null} accepte : tables vides). */
    @Override
    public void replace(BankImportModel bankImport) {
        rewrite(bankImport);
        publishMutated("replace");
    }

    /** Remise a vide de l'import bancaire (tables videes, rien n'est reinsere). */
    @Override
    public void reset() {
        rewrite(emptyImport());
        publishMutated("reset");
    }

    /** Remplace le contenu des tables par {@code bankImport} ({@code null} : tables vides). */
    /**
     * CPT-02/CPT-04B : {@code account_id} (sur {@code bank_transaction} et
     * {@code bank_pending_operation}) n'existe pas dans {@link BankImportModel}, donc pas davantage
     * dans {@link BankRelationalMapper#toTransactionEntities}/{@code toPendingOperationEntities} : une
     * réécriture complète sans précaution perdrait silencieusement cette colonne au premier
     * enregistrement venu (catégorisation d'une transaction, ajout d'une règle...) après le backfill
     * de CPT-02. {@code account_id} est donc explicitement relevé avant la suppression des lignes,
     * puis réappliqué après la réinsertion, pour les identifiants qui existaient déjà.
     */
    private void rewrite(BankImportModel bankImport) {
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        Map<String, String> existingTransactionAccountIds = transactionRepository.findAllByWorkspaceId(workspaceId).stream()
                .filter(e -> e.getAccountId() != null)
                .collect(Collectors.toMap(BankTransactionEntity::getId, BankTransactionEntity::getAccountId));
        Map<String, String> existingPendingOperationAccountIds = pendingOperationRepository.findAllByWorkspaceId(workspaceId).stream()
                .filter(e -> e.getAccountId() != null)
                .collect(Collectors.toMap(BankPendingOperationEntity::getId, BankPendingOperationEntity::getAccountId));
        deleteAllRows(workspaceId);
        if (entityManager != null && TransactionSynchronizationManager.isActualTransactionActive()) {
            entityManager.flush();
            entityManager.clear();
        }
        if (bankImport == null) {
            return;
        }
        insertAllRows(workspaceId, bankImport, existingTransactionAccountIds, existingPendingOperationAccountIds);
        // Par prudence (comme l'ancien code, qui devait forcer l'ordre suppression/insertion) : garantit
        // que les insertions encore en attente (entites a identifiant assigne, non genere, que Hibernate
        // peut differer jusqu'au flush) sont bien ecrites avant de rendre la main a l'appelant.
        if (entityManager != null && TransactionSynchronizationManager.isActualTransactionActive()) {
            entityManager.flush();
        } else {
            columnMappingRepository.flush();
        }
    }

    /** Ordre obligatoire : les tables enfants (contrainte de cle etrangere) avant leurs parents. */
    private void deleteAllRows(UUID workspaceId) {
        matchingLinkTxRepository.deleteAllByWorkspaceId(workspaceId);
        matchingLinkRepository.deleteAllByWorkspaceId(workspaceId);
        matchingRepository.deleteAllByWorkspaceId(workspaceId);
        pendingOperationSplitRepository.deleteAllByWorkspaceId(workspaceId);
        pendingOperationRepository.deleteAllByWorkspaceId(workspaceId);
        transactionSplitRepository.deleteAllByWorkspaceId(workspaceId);
        transactionRepository.deleteAllByWorkspaceId(workspaceId);
        ruleRepository.deleteAllByWorkspaceId(workspaceId);
        categoryRepository.deleteAllByWorkspaceId(workspaceId);
        columnMappingRepository.deleteAllByWorkspaceId(workspaceId);
    }

    /** Ordre obligatoire : les tables parents avant leurs enfants (contrainte de cle etrangere). */
    private void insertAllRows(UUID workspaceId, BankImportModel bankImport, Map<String, String> existingTransactionAccountIds,
            Map<String, String> existingPendingOperationAccountIds) {
        BankColumnMappingEntity mappingEntity = BankRelationalMapper.toColumnMappingEntity(bankImport.columnMapping());
        mappingEntity.setWorkspaceId(workspaceId);
        columnMappingRepository.save(mappingEntity);

        List<BankCategoryEntity> categoryEntities = BankRelationalMapper.toCategoryEntities(bankImport.categories());
        categoryEntities.forEach(e -> e.setWorkspaceId(workspaceId));
        categoryRepository.saveAll(categoryEntities);

        List<BankRuleEntity> ruleEntities = BankRelationalMapper.toRuleEntities(bankImport.rules());
        ruleEntities.forEach(e -> e.setWorkspaceId(workspaceId));
        ruleRepository.saveAll(ruleEntities);

        List<BankTransactionEntity> transactionEntities =
                BankRelationalMapper.toTransactionEntities(bankImport.transactions());
        transactionEntities.forEach(e -> {
            e.setWorkspaceId(workspaceId);
            if (!existingTransactionAccountIds.isEmpty()) {
                e.setAccountId(existingTransactionAccountIds.get(e.getId()));
            }
        });
        transactionRepository.saveAll(transactionEntities);

        List<BankTransactionSplitEntity> transactionSplitEntities =
                BankRelationalMapper.toTransactionSplitEntities(bankImport.transactions());
        transactionSplitEntities.forEach(e -> e.setWorkspaceId(workspaceId));
        transactionSplitRepository.saveAll(transactionSplitEntities);

        List<BankPendingOperationEntity> pendingOperationEntities =
                BankRelationalMapper.toPendingOperationEntities(bankImport.pendingOperations());
        pendingOperationEntities.forEach(e -> {
            e.setWorkspaceId(workspaceId);
            if (!existingPendingOperationAccountIds.isEmpty()) {
                e.setAccountId(existingPendingOperationAccountIds.get(e.getId()));
            }
        });
        pendingOperationRepository.saveAll(pendingOperationEntities);

        List<BankPendingOperationSplitEntity> pendingOperationSplitEntities =
                BankRelationalMapper.toPendingOperationSplitEntities(bankImport.pendingOperations());
        pendingOperationSplitEntities.forEach(e -> e.setWorkspaceId(workspaceId));
        pendingOperationSplitRepository.saveAll(pendingOperationSplitEntities);

        List<BankMatchingEntity> matchingEntities = BankRelationalMapper.toMatchingEntities(bankImport.matchings());
        matchingEntities.forEach(e -> e.setWorkspaceId(workspaceId));
        matchingRepository.saveAll(matchingEntities);
        insertMatchingLinksAndTransactions(workspaceId, bankImport);
    }

    /**
     * Les liens de rapprochement ont un identifiant genere (necessaire avant de pouvoir creer les lignes
     * {@code bank_matching_link_tx} correspondantes) : chaque lien est sauvegarde individuellement pour
     * recuperer son identifiant, puis ses transactions associees sont accumulees et sauvegardees en bloc a
     * la fin (volume attendu faible : quelques dizaines de mois de rapprochement, pas de souci de
     * performance a iterer ainsi).
     */
    private void insertMatchingLinksAndTransactions(UUID workspaceId, BankImportModel bankImport) {
        List<BankMatchingLinkTxEntity> allLinkTxRows = new ArrayList<>();
        for (BankImportModel.MatchingModel matching : bankImport.matchings()) {
            for (BankImportModel.MatchingLinkModel link : matching.links()) {
                BankMatchingLinkEntity linkEntity = new BankMatchingLinkEntity(matching.month(), link.budgetLineId());
                linkEntity.setWorkspaceId(workspaceId);
                BankMatchingLinkEntity savedLink = matchingLinkRepository.save(linkEntity);
                for (String txId : link.txIds()) {
                    BankMatchingLinkTxEntity txRow = new BankMatchingLinkTxEntity(savedLink.getId(), txId);
                    txRow.setWorkspaceId(workspaceId);
                    allLinkTxRows.add(txRow);
                }
            }
        }
        matchingLinkTxRepository.saveAll(allLinkTxRows);
    }

    /**
     * CPT-07 : écriture ciblée (3 tables de rapprochement non concernées, contrairement à {@link #rewrite}) —
     * ne charge et ne réenregistre que les transactions désignées, sans toucher aux autres tables du silo.
     * Identifiants absents de {@code bank_transaction} (transaction déjà supprimée entre-temps) : ignorés
     * silencieusement, comme {@link BankTransactionRepository#findAllById}.
     */
    @Override
    public void assignAccountToTransactions(List<String> transactionIds, String accountId) {
        if (transactionIds == null || transactionIds.isEmpty()) {
            return;
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        List<BankTransactionEntity> entities = transactionRepository.findAllByWorkspaceIdAndIdIn(workspaceId, transactionIds);
        if (entities.isEmpty()) {
            return;
        }
        entities.forEach(e -> e.setAccountId(accountId));
        transactionRepository.saveAll(entities);
        publishMutated("assignAccountToTransactions");
    }

    /**
     * CPT-11B : écriture ciblée, même principe que {@link #assignAccountToTransactions} (CPT-07) —
     * ne charge et ne réenregistre que les opérations en attente désignées, sans toucher aux autres
     * tables du silo. Identifiants absents de {@code bank_pending_operation} (opération déjà
     * supprimée ou soldée entre-temps) : ignorés silencieusement, comme
     * {@link BankPendingOperationRepository#findAllById}.
     */
    @Override
    public void assignAccountToPendingOperations(List<String> pendingOperationIds, String accountId) {
        if (pendingOperationIds == null || pendingOperationIds.isEmpty()) {
            return;
        }
        UUID workspaceId = WorkspaceContext.requireCurrentWorkspaceId();
        List<BankPendingOperationEntity> entities = pendingOperationRepository.findAllByWorkspaceIdAndIdIn(workspaceId, pendingOperationIds);
        if (entities.isEmpty()) {
            return;
        }
        entities.forEach(e -> e.setAccountId(accountId));
        pendingOperationRepository.saveAll(entities);
        publishMutated("assignAccountToPendingOperations");
    }

    private static BankImportModel emptyImport() {
        return new BankImportModel(List.of(), List.of(), List.of());
    }

    private void publishMutated(String mutationKind) {
        eventPublisher.publishEvent(new BankImportMutatedEvent(mutationKind));
    }
}
