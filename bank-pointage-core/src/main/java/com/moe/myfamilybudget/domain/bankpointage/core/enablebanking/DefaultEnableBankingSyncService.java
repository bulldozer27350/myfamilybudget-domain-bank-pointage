package com.moe.myfamilybudget.domain.bankpointage.core.enablebanking;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.moe.myfamilybudget.domain.bankpointage.calculation.BankImportCalculationService;
import com.moe.myfamilybudget.domain.bankpointage.calculation.EnableBankingSyncService;
import com.moe.myfamilybudget.domain.bankpointage.model.Account;
import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;
import com.moe.myfamilybudget.domain.bankpointage.model.BankImportSummaryModel;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingAccountMatchStatus;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingException;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncResult;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncResult.AccountResult;
import com.moe.myfamilybudget.domain.bankpointage.port.AccountStore;
import com.moe.myfamilybudget.domain.bankpointage.port.BankImportChange;
import com.moe.myfamilybudget.domain.bankpointage.port.BankImportModifier;
import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingAccountLinkStore;
import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingSyncStateStore;

/**
 * Récupère les transactions bancaires via Enable Banking (DSP2) et les importe, en réutilisant
 * directement {@link BankImportCalculationService#importTransactions} — le même moteur que l'import CSV
 * manuel, avec la même déduplication (date + libellé + montant), scopée au compte résolu quand il y en a
 * un (CPT-12D ci-dessous). Contrairement à un script
 * externe, aucun appel HTTP n'est nécessaire ici pour "revenir" vers l'application : le mapping
 * et la persistance se font dans le même processus. La persistance passe par les ports du silo Banque
 * ({@link BankWriter}, {@link EnableBankingSyncStateStore}) ; le câblage Spring est fait par le composition root.
 *
 * <p>CPT-06 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt MyFamilyBudget) :
 * un compte Enable Banking ({@link com.moe.myfamilybudget.domain.bankpointage.core.enablebanking.EnableBankingAccounts.Account},
 * identifié par son libellé et son {@code uid} technique) est rapproché du compte courant interne
 * ({@link Account}) de même libellé via {@code accountStore}. Si ce compte interne est clos, sa
 * synchronisation est sautée sans aucun accès à {@code stateStore} ni à {@code client} : le mapping
 * {@code uid} -> dernière date comptabilisée reste inchangé, prêt à reprendre tel quel à la réouverture
 * (section 3.2 du document 35). Aucun libellé correspondant trouvé (ex. compte Enable Banking non encore
 * déclaré dans l'écran de gestion des comptes) : comportement inchangé, la synchronisation a lieu.
 *
 * <p>CPT-07, reste à faire : {@code accountLinkStore} permet d'associer explicitement un compte Enable
 * Banking à un compte interne, indépendamment de toute égalité de libellé — consulté en priorité par
 * {@link #resolveAccount}, avant le rapprochement par libellé ci-dessus, qui reste le comportement par
 * défaut (association absente ou {@code accountLinkStore} non câblé).
 *
 * <p>CPT-12D (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 5, lot D) : la
 * détection de doublon relancée par {@link BankImportCalculationService#importTransactions} ne compare
 * plus les transactions reçues qu'aux transactions déjà rattachées au compte interne résolu
 * ({@link BankImportModifier#findTransactionsByAccount}), au lieu de toutes les transactions du silo —
 * sinon une transaction identique importée sur un autre compte était ignorée à tort comme doublon.
 */
public class DefaultEnableBankingSyncService implements EnableBankingSyncService {

    private static final Logger log = LoggerFactory.getLogger(DefaultEnableBankingSyncService.class);

    /**
     * Recouvrement de sécurité (en jours) appliqué à la date de dernière synchronisation, pour ne
     * pas rater une transaction passée de "en attente" à "comptabilisée" avec une date légèrement
     * différente. La déduplication côté import absorbe les doublons.
     */
    private static final int OVERLAP_DAYS = 3;
    private static final List<String> COL_ROLES = List.of("date", "label", "type", "amount");

    private final EnableBankingConfig config;
    private final EnableBankingClient client;
    private final EnableBankingSyncStateStore stateStore;
    private final BankImportModifier bankImportModifier;
    private final BankImportCalculationService bankImportCalculationService;
    private final AccountStore accountStore;
    private final EnableBankingAccountLinkStore accountLinkStore;

    /** @deprecated utiliser le constructeur à 6 arguments (CPT-06) ; {@code accountStore} vaut alors {@code null},
     * aucun compte n'est jamais considéré comme clos (comportement inchangé). */
    @Deprecated
    public DefaultEnableBankingSyncService(
            EnableBankingConfig config,
            EnableBankingClient client,
            EnableBankingSyncStateStore stateStore,
            BankImportModifier bankImportModifier,
            BankImportCalculationService bankImportCalculationService) {
        this(config, client, stateStore, bankImportModifier, bankImportCalculationService, null);
    }

    /** @deprecated utiliser le constructeur à 7 arguments (CPT-07) ; {@code accountLinkStore} vaut alors
     * {@code null}, aucune association explicite n'est jamais consultée (comportement inchangé, seul le
     * rapprochement par libellé de CPT-06 s'applique). */
    @Deprecated
    public DefaultEnableBankingSyncService(
            EnableBankingConfig config,
            EnableBankingClient client,
            EnableBankingSyncStateStore stateStore,
            BankImportModifier bankImportModifier,
            BankImportCalculationService bankImportCalculationService,
            AccountStore accountStore) {
        this(config, client, stateStore, bankImportModifier, bankImportCalculationService, accountStore, null);
    }

    public DefaultEnableBankingSyncService(
            EnableBankingConfig config,
            EnableBankingClient client,
            EnableBankingSyncStateStore stateStore,
            BankImportModifier bankImportModifier,
            BankImportCalculationService bankImportCalculationService,
            AccountStore accountStore,
            EnableBankingAccountLinkStore accountLinkStore) {
        this.config = config;
        this.client = client;
        this.stateStore = stateStore;
        this.bankImportModifier = bankImportModifier;
        this.bankImportCalculationService = bankImportCalculationService;
        this.accountStore = accountStore;
        this.accountLinkStore = accountLinkStore;
    }

    @Override
    public boolean isConfigured() {
        return config.isConfigured();
    }

    @Override
    public String unavailableReason() {
        return config.unavailableReason();
    }

    /** @throws EnableBankingException si la synchronisation n'est pas configurée */
    @Override
    public EnableBankingSyncResult sync() {
        if (!config.isConfigured()) {
            throw new EnableBankingException(config.unavailableReason());
        }

        List<AccountResult> results = new ArrayList<>();
        for (EnableBankingAccounts.Account account : config.accounts()) {
            results.add(syncAccountSafely(account));
        }
        return new EnableBankingSyncResult(results);
    }

    /**
     * CPT-INC-01 (incident constaté : une erreur inattendue sur un compte, par ex. un adaptateur
     * {@code BankImportModifier} ne surchargeant pas encore {@link BankImportModifier#findTransactionsByAccount}
     * ou {@link BankImportModifier#assignAccountToTransactions}, faisait échouer {@link #sync()} avant même
     * d'atteindre les comptes suivants de {@link EnableBankingConfig#accounts()}) : isole {@link #syncAccount}
     * par compte, pour qu'une erreur sur l'un d'eux n'empêche pas la synchronisation des autres. {@link
     * EnableBankingException} est déjà traitée à l'intérieur de {@link #syncAccount} (résultat avec message
     * d'erreur, sans lever) ; cette coquille ne traite donc que l'imprévu, qu'elle journalise avec sa trace
     * complète (contrairement au cas {@link EnableBankingException}, déjà attendu et donc journalisé sans
     * trace) avant de le refléter dans {@link AccountResult#error()} comme n'importe quel autre échec de
     * compte.
     */
    private AccountResult syncAccountSafely(EnableBankingAccounts.Account account) {
        try {
            return syncAccount(account);
        } catch (RuntimeException e) {
            log.error("Échec inattendu de la synchronisation pour {} : {}", account.label(), e.getMessage(), e);
            return new AccountResult(account.label(), 0, 0, 0, e.getMessage(), false);
        }
    }

    private AccountResult syncAccount(EnableBankingAccounts.Account account) {
        Account matchedAccount = resolveAccount(account);
        if (matchedAccount != null && !matchedAccount.isActif()) {
            log.info("Compte Enable Banking {} rapproché du compte clos {} ({}) : synchronisation sautée, "
                    + "mapping uid conservé.", account.label(), matchedAccount.label(), matchedAccount.id());
            return new AccountResult(account.label(), 0, 0, 0, null, true);
        }

        log.info("=== Synchronisation Enable Banking : {} ===", account.label());
        String lastBookingDate = stateStore.findLastBookingDate(account.uid()).orElse(null);

        String dateFrom = null;
        if (lastBookingDate != null) {
            dateFrom = LocalDate.parse(lastBookingDate).minusDays(OVERLAP_DAYS).toString();
        }

        List<JsonNode> rawTransactions;
        try {
            // Le solde n'est pas utilisé ici (l'import ne porte que sur les transactions), mais
            // l'appel est conservé : une erreur d'authentification ou de consentement expiré se
            // manifeste dès ce premier appel, avant de tenter les transactions.
            client.fetchBalances(account.uid());
            rawTransactions = client.fetchTransactions(account.uid(), dateFrom);
        } catch (EnableBankingException e) {
            log.error("Échec de récupération pour {} : {}", account.label(), e.getMessage());
            return new AccountResult(account.label(), 0, 0, 0, e.getMessage(), false);
        }

        List<List<String>> rows = new ArrayList<>();
        for (JsonNode tx : rawTransactions) {
            JsonNode statusNode = tx.get("status");
            if (statusNode == null || !"BOOK".equals(statusNode.asText())) {
                // Seules les opérations comptabilisées sont importées ; les opérations en attente
                // (PDNG) restent gérées par le module "opérations en attente" de MyFamilyBudget.
                continue;
            }
            EnableBankingTransactionMapper.map(tx).ifPresent(row ->
                    rows.add(List.of(row.date(), row.label(), row.type(), row.amount())));
        }

        log.info("{} transaction(s) comptabilisée(s) récupérée(s) pour {}", rows.size(), account.label());

        if (rows.isEmpty()) {
            return new AccountResult(account.label(), 0, 0, 0, null, false);
        }

        BankImportModel.BankColumnMappingModel mapping = new BankImportModel.BankColumnMappingModel(
                ";", "YYYY-MM-DD", false, null, null, null, null);

        // CPT-12D (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 5, lot D) :
        // la detection de doublon est relancee contre les seules transactions deja rattachees au compte
        // resolu, pas contre tout le silo -- sinon une transaction identique sur un autre compte est
        // ignoree a tort. Lu hors du verrou d'ecriture principal, meme raisonnement que le rattachement
        // post-import ci-dessous (CPT-07) et que CPT-10 cote MyFamilyBudget. Aucun compte resolu (compte
        // Enable Banking non encore declare/associe) : comportement inchange, dedoublonnage global sur
        // les transactions courantes.
        List<BankImportModel.BankTransactionModel> existingForDedup = matchedAccount != null
                ? bankImportModifier.findTransactionsByAccount(matchedAccount.id())
                : null;

        // SILO-213 (lot B, etape b3) : l'import est lu, complete puis ecrit sous le verrou du silo Banque ; une
        // action simultanee de l'utilisateur (import CSV, categorie, pointage) ne perd plus les transactions
        // importees, et inversement. Seul le calcul reste sous verrou : l'appel reseau a eu lieu avant.
        BankImportSummaryModel summary = bankImportModifier.modifyBankImport(current -> {
            List<BankImportModel.BankTransactionModel> dedupScope = existingForDedup != null
                    ? existingForDedup
                    : (current.transactions() != null ? current.transactions() : Collections.emptyList());
            BankImportSummaryModel computed = bankImportCalculationService.importTransactions(
                    rows, COL_ROLES, mapping,
                    dedupScope,
                    current.rules());

            List<BankImportModel.BankTransactionModel> allTransactions =
                    new ArrayList<>(current.transactions() != null ? current.transactions() : Collections.emptyList());
            allTransactions.addAll(computed.newTransactions());

            return BankImportChange.write(new BankImportModel(
                    computed.updatedMapping(),
                    current.categories(),
                    current.rules(),
                    allTransactions,
                    current.pendingOperations(),
                    current.matchings()), computed);
        });

        // CPT-07 (back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt MyFamilyBudget) :
        // les transactions nouvellement importées ne portent pas de compte par défaut (voir le commentaire
        // de JpaBankStore#rewrite) — on les rattache explicitement au compte interne résolu ci-dessus,
        // quand il y en a un (rapprochement par libellé ou association explicite, voir #resolveAccount).
        // Aucun compte interne résolu (ex. compte Enable Banking non encore déclaré ou associé) :
        // comportement inchangé, les transactions restent sans compte — l'écran « Connexion bancaire » des
        // Paramètres invite alors l'utilisateur à créer le compte dans la vue Import puis à l'associer.
        if (matchedAccount != null && !summary.newTransactions().isEmpty()) {
            bankImportModifier.assignAccountToTransactions(
                    summary.newTransactions().stream().map(BankImportModel.BankTransactionModel::id).toList(),
                    matchedAccount.id());
        }

        String latestBookingDate = rows.stream()
                .map(row -> row.get(0))
                .filter(date -> date != null && !date.isBlank())
                .max(String::compareTo)
                .map(latest -> (lastBookingDate != null && lastBookingDate.compareTo(latest) > 0) ? lastBookingDate : latest)
                .orElse(lastBookingDate);
        stateStore.save(account.uid(), latestBookingDate, Instant.now());

        log.info("Import terminé pour {} : {} importée(s), {} doublon(s) ignoré(s), {} catégorisée(s) automatiquement",
                account.label(), summary.imported(), summary.duplicates(), summary.autoCategorized());

        return new AccountResult(account.label(), summary.imported(), summary.duplicates(), summary.autoCategorized(), null, false);
    }

    @Override
    public List<EnableBankingAccountMatchStatus> matchStatus() {
        List<EnableBankingAccountMatchStatus> statuses = new ArrayList<>();
        for (EnableBankingAccounts.Account account : config.accounts()) {
            Account matched = resolveAccount(account);
            statuses.add(new EnableBankingAccountMatchStatus(
                    account.label(),
                    matched != null,
                    matched != null ? matched.id() : null,
                    matched != null ? matched.label() : null));
        }
        return statuses;
    }

    @Override
    public void linkAccount(String enableBankingLabel, String accountId) {
        if (accountStore == null || accountLinkStore == null) {
            throw new UnsupportedOperationException("linkAccount non pris en charge par cette implémentation");
        }
        String label = enableBankingLabel == null ? "" : enableBankingLabel.trim();
        if (label.isEmpty()) {
            throw new IllegalArgumentException("Le libellé du compte Enable Banking est obligatoire.");
        }
        accountStore.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Compte introuvable : " + accountId));
        accountLinkStore.link(label, accountId);
    }

    /**
     * Rapproche un compte Enable Banking d'un compte courant interne. CPT-07 : consulte d'abord
     * l'association explicite ({@code accountLinkStore}), qui l'emporte même si le libellé associé
     * diffère ; à défaut, retombe sur le rapprochement par libellé de CPT-06 (comparaison sur le libellé
     * après suppression des espaces en début/fin, sensible à la casse). {@code null} si ni l'un ni
     * l'autre ne trouvent de compte, ou si {@code accountStore} n'est pas câblé (rétrocompatibilité) : la
     * synchronisation se comporte alors comme avant CPT-06.
     */
    private Account resolveAccount(EnableBankingAccounts.Account account) {
        if (accountStore == null) {
            return null;
        }
        String label = account.label() == null ? "" : account.label().trim();

        if (accountLinkStore != null) {
            Optional<Account> linked = accountLinkStore.findAccountId(label).flatMap(accountStore::findById);
            if (linked.isPresent()) {
                return linked.get();
            }
        }

        return accountStore.findAll().stream()
                .filter(a -> label.equals(a.label() == null ? "" : a.label().trim()))
                .findFirst()
                .orElse(null);
    }
}
