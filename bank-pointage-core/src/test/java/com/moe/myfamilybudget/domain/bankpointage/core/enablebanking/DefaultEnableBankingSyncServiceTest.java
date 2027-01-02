package com.moe.myfamilybudget.domain.bankpointage.core.enablebanking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.moe.myfamilybudget.domain.bankpointage.model.Account;
import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingAccountMatchStatus;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingException;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncResult;
import com.moe.myfamilybudget.domain.bankpointage.port.AccountStore;
import com.moe.myfamilybudget.domain.bankpointage.port.BankImportChange;
import com.moe.myfamilybudget.domain.bankpointage.port.BankImportModifier;
import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingAccountLinkStore;
import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingSyncStateStore;

/**
 * SILO-170 : la synchronisation Enable Banking, désormais dans {@code bank-pointage-core}, reste silencieuse
 * tant que la configuration est absente (distribution portable) et ne touche à aucun port.
 */
class DefaultEnableBankingSyncServiceTest {

    @Test
    @DisplayName("sans configuration : service indisponible, motif explicite, aucun accès aux ports")
    void unconfigured_service_reports_reason_and_refuses_to_sync() {
        EnableBankingConfig config = new EnableBankingConfig("", "", "", "https://api.enablebanking.com", 15);
        config.init();
        AtomicInteger portCalls = new AtomicInteger();
        EnableBankingSyncStateStore stateStore = new EnableBankingSyncStateStore() {
            @Override
            public Optional<String> findLastBookingDate(String accountUid) {
                portCalls.incrementAndGet();
                return Optional.empty();
            }

            @Override
            public void save(String accountUid, String lastBookingDate, Instant lastSyncAt) {
                portCalls.incrementAndGet();
            }
        };
        DefaultEnableBankingSyncService service = new DefaultEnableBankingSyncService(
                config,
                new EnableBankingClient(config),
                stateStore,
                new BankImportModifier() {
                    @Override
                    public <T> T modifyBankImport(Function<BankImportModel, BankImportChange<T>> modification) {
                        portCalls.incrementAndGet();
                        return null;
                    }
                },
                null);

        assertFalse(service.isConfigured());
        assertTrue(service.unavailableReason().contains("MYFAMILYBUDGET_ENABLE_BANKING_APPLICATION_ID"));
        assertThrows(EnableBankingException.class, service::sync);
        assertTrue(portCalls.get() == 0, "aucun port ne doit être appelé quand la synchronisation est désactivée");
    }

    @Test
    @DisplayName("CPT-06 : compte clos rapproché par libellé -> synchronisation sautée, "
            + "aucun accès à stateStore ni écriture de l'import, mapping uid conservé")
    void closed_account_is_skipped_without_touching_state_store_or_import(@TempDir Path tempDir) throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair kp = gen.generateKeyPair();
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        Path keyFile = tempDir.resolve("private_key.pem");
        Files.writeString(keyFile, pem);

        EnableBankingConfig config = new EnableBankingConfig("", "", "", "https://api.enablebanking.com", 15);
        config.init();
        config.reconfigure("app-999", keyFile.toString(), "Compte Courant|uid-1");
        assertTrue(config.isConfigured());

        AtomicInteger stateStoreCalls = new AtomicInteger();
        EnableBankingSyncStateStore stateStore = new EnableBankingSyncStateStore() {
            @Override
            public Optional<String> findLastBookingDate(String accountUid) {
                stateStoreCalls.incrementAndGet();
                return Optional.empty();
            }

            @Override
            public void save(String accountUid, String lastBookingDate, Instant lastSyncAt) {
                stateStoreCalls.incrementAndGet();
            }
        };
        AtomicInteger modifierCalls = new AtomicInteger();
        BankImportModifier bankImportModifier = new BankImportModifier() {
            @Override
            public <T> T modifyBankImport(Function<BankImportModel, BankImportChange<T>> modification) {
                modifierCalls.incrementAndGet();
                return null;
            }
        };
        // Compte interne clos, meme libelle (apres trim) que le compte Enable Banking configure ci-dessus.
        AccountStore accountStore = new AccountStore() {
            @Override
            public List<Account> findAll() {
                return List.of(new Account("acc-1", "Compte Courant", Account.STATUS_CLOS));
            }

            @Override
            public Account create(String label) {
                throw new UnsupportedOperationException("non appele par ce test");
            }

            @Override
            public void rename(String id, String label) {
                throw new UnsupportedOperationException("non appele par ce test");
            }

            @Override
            public void close(String id) {
                throw new UnsupportedOperationException("non appele par ce test");
            }

            @Override
            public void reopen(String id) {
                throw new UnsupportedOperationException("non appele par ce test");
            }
        };

        // bankImportCalculationService a null : jamais atteint si le saut fonctionne.
        DefaultEnableBankingSyncService service = new DefaultEnableBankingSyncService(
                config, new EnableBankingClient(config), stateStore, bankImportModifier, null, accountStore);

        EnableBankingSyncResult result = service.sync();

        assertEquals(1, result.accounts().size());
        EnableBankingSyncResult.AccountResult accountResult = result.accounts().get(0);
        assertTrue(accountResult.skipped());
        assertNull(accountResult.error());
        assertEquals(0, accountResult.imported());
        assertEquals(0, stateStoreCalls.get(),
                "le mapping uid -> derniere date comptabilisee ne doit pas etre touche pour un compte clos");
        assertEquals(0, modifierCalls.get(), "aucune ecriture de l'import bancaire pour un compte clos");
    }

    @Test
    @DisplayName("CPT-07 : matchStatus rapproche par libelle quand aucune association explicite n'existe")
    void matchStatus_falls_back_to_label_match_without_explicit_link(@TempDir Path tempDir) throws Exception {
        EnableBankingConfig config = configuredWith(tempDir, "Compte Courant|uid-1");
        InMemoryAccountStore accountStore = new InMemoryAccountStore();
        Account account = accountStore.create("Compte Courant");

        DefaultEnableBankingSyncService service = new DefaultEnableBankingSyncService(
                config, new EnableBankingClient(config), noOpStateStore(), noOpModifier(), null,
                accountStore, new InMemoryAccountLinkStore());

        List<EnableBankingAccountMatchStatus> statuses = service.matchStatus();

        assertEquals(1, statuses.size());
        assertTrue(statuses.get(0).matched());
        assertEquals(account.id(), statuses.get(0).accountId());
        assertEquals("Compte Courant", statuses.get(0).accountLabel());
    }

    @Test
    @DisplayName("CPT-07 : matchStatus signale un compte non apparie quand aucun libelle ne correspond")
    void matchStatus_reports_unmatched_account(@TempDir Path tempDir) throws Exception {
        EnableBankingConfig config = configuredWith(tempDir, "Compte ****1234|uid-1");
        DefaultEnableBankingSyncService service = new DefaultEnableBankingSyncService(
                config, new EnableBankingClient(config), noOpStateStore(), noOpModifier(), null,
                new InMemoryAccountStore(), new InMemoryAccountLinkStore());

        List<EnableBankingAccountMatchStatus> statuses = service.matchStatus();

        assertEquals(1, statuses.size());
        assertFalse(statuses.get(0).matched());
        assertNull(statuses.get(0).accountId());
        assertNull(statuses.get(0).accountLabel());
    }

    @Test
    @DisplayName("CPT-07 : une association explicite l'emporte sur le rapprochement par libelle")
    void matchStatus_prefers_explicit_link_over_label_match(@TempDir Path tempDir) throws Exception {
        EnableBankingConfig config = configuredWith(tempDir, "Compte ****1234|uid-1");
        InMemoryAccountStore accountStore = new InMemoryAccountStore();
        Account sameLabel = accountStore.create("Compte ****1234");
        Account explicitlyLinked = accountStore.create("Mon vrai compte");
        InMemoryAccountLinkStore linkStore = new InMemoryAccountLinkStore();
        linkStore.link("Compte ****1234", explicitlyLinked.id());

        DefaultEnableBankingSyncService service = new DefaultEnableBankingSyncService(
                config, new EnableBankingClient(config), noOpStateStore(), noOpModifier(), null,
                accountStore, linkStore);

        EnableBankingAccountMatchStatus status = service.matchStatus().get(0);

        assertTrue(status.matched());
        assertEquals(explicitlyLinked.id(), status.accountId());
        assertEquals("Mon vrai compte", status.accountLabel());
        assertTrue(!explicitlyLinked.id().equals(sameLabel.id()));
    }

    @Test
    @DisplayName("CPT-07 : linkAccount enregistre l'association si le compte cible existe")
    void linkAccount_persists_the_link_when_target_account_exists(@TempDir Path tempDir) throws Exception {
        EnableBankingConfig config = configuredWith(tempDir, "Compte ****1234|uid-1");
        InMemoryAccountStore accountStore = new InMemoryAccountStore();
        Account target = accountStore.create("Mon vrai compte");
        InMemoryAccountLinkStore linkStore = new InMemoryAccountLinkStore();

        DefaultEnableBankingSyncService service = new DefaultEnableBankingSyncService(
                config, new EnableBankingClient(config), noOpStateStore(), noOpModifier(), null,
                accountStore, linkStore);

        service.linkAccount("Compte ****1234", target.id());

        assertEquals(Optional.of(target.id()), linkStore.findAccountId("Compte ****1234"));
    }

    @Test
    @DisplayName("CPT-07 : linkAccount refuse un compte cible inconnu")
    void linkAccount_rejects_unknown_target_account(@TempDir Path tempDir) throws Exception {
        EnableBankingConfig config = configuredWith(tempDir, "Compte ****1234|uid-1");
        DefaultEnableBankingSyncService service = new DefaultEnableBankingSyncService(
                config, new EnableBankingClient(config), noOpStateStore(), noOpModifier(), null,
                new InMemoryAccountStore(), new InMemoryAccountLinkStore());

        assertThrows(IllegalArgumentException.class, () -> service.linkAccount("Compte ****1234", "inconnu"));
    }

    @Test
    @DisplayName("CPT-07 : linkAccount refuse si accountLinkStore n'est pas cable (retrocompatibilite)")
    void linkAccount_throws_when_account_link_store_not_wired(@TempDir Path tempDir) throws Exception {
        EnableBankingConfig config = configuredWith(tempDir, "Compte ****1234|uid-1");
        DefaultEnableBankingSyncService service = new DefaultEnableBankingSyncService(
                config, new EnableBankingClient(config), noOpStateStore(), noOpModifier(), null,
                new InMemoryAccountStore());

        assertThrows(UnsupportedOperationException.class, () -> service.linkAccount("Compte ****1234", "peu-importe"));
    }

    @Test
    @DisplayName("CPT-INC-01 : une erreur inattendue sur un compte n'interrompt pas la synchronisation des "
            + "autres comptes configures")
    void unexpected_failure_on_one_account_does_not_abort_sync_of_the_others(@TempDir Path tempDir) throws Exception {
        EnableBankingConfig config = configuredWith(tempDir, "Compte A|uid-1;Compte B|uid-2");
        RuntimeException boom = new IllegalStateException("boom");
        EnableBankingSyncStateStore stateStore = new EnableBankingSyncStateStore() {
            @Override
            public Optional<String> findLastBookingDate(String accountUid) {
                if ("uid-1".equals(accountUid)) {
                    throw boom;
                }
                return Optional.empty();
            }

            @Override
            public void save(String accountUid, String lastBookingDate, Instant lastSyncAt) {
            }
        };

        DefaultEnableBankingSyncService service = new DefaultEnableBankingSyncService(
                config, new EnableBankingClient(config), stateStore, noOpModifier(), null,
                new InMemoryAccountStore(), new InMemoryAccountLinkStore());

        EnableBankingSyncResult result = service.sync();

        assertEquals(2, result.accounts().size());
        EnableBankingSyncResult.AccountResult firstAccountResult = result.accounts().get(0);
        assertEquals("Compte A", firstAccountResult.label());
        assertFalse(firstAccountResult.skipped());
        assertEquals("boom", firstAccountResult.error());
        // Le compte B a ete atteint malgre l'echec du compte A ci-dessus : que sa propre synchronisation
        // reussisse ou non (client Enable Banking injoignable dans cet environnement de test), ce second
        // AccountResult existe, preuve que la boucle sync() n'a pas ete interrompue par l'exception du
        // premier compte.
        assertEquals("Compte B", result.accounts().get(1).label());
    }

    private static EnableBankingConfig configuredWith(Path tempDir, String accountsRaw) throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair kp = gen.generateKeyPair();
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        Path keyFile = tempDir.resolve("private_key.pem");
        Files.writeString(keyFile, pem);

        EnableBankingConfig config = new EnableBankingConfig("", "", "", "https://api.enablebanking.com", 15);
        config.init();
        config.reconfigure("app-999", keyFile.toString(), accountsRaw);
        return config;
    }

    private static EnableBankingSyncStateStore noOpStateStore() {
        return new EnableBankingSyncStateStore() {
            @Override
            public Optional<String> findLastBookingDate(String accountUid) {
                return Optional.empty();
            }

            @Override
            public void save(String accountUid, String lastBookingDate, Instant lastSyncAt) {
            }
        };
    }

    private static BankImportModifier noOpModifier() {
        return new BankImportModifier() {
            @Override
            public <T> T modifyBankImport(Function<BankImportModel, BankImportChange<T>> modification) {
                return null;
            }
        };
    }

    private static class InMemoryAccountStore implements AccountStore {
        private final List<Account> accounts = new ArrayList<>();

        @Override
        public List<Account> findAll() {
            return List.copyOf(accounts);
        }

        @Override
        public Account create(String label) {
            Account account = Account.create(label);
            accounts.add(account);
            return account;
        }

        @Override
        public void rename(String id, String label) {
            throw new UnsupportedOperationException("non appele par ce test");
        }

        @Override
        public void close(String id) {
            throw new UnsupportedOperationException("non appele par ce test");
        }

        @Override
        public void reopen(String id) {
            throw new UnsupportedOperationException("non appele par ce test");
        }
    }

    private static class InMemoryAccountLinkStore implements EnableBankingAccountLinkStore {
        private final Map<String, String> links = new HashMap<>();

        @Override
        public Optional<String> findAccountId(String enableBankingLabel) {
            return Optional.ofNullable(links.get(enableBankingLabel));
        }

        @Override
        public void link(String enableBankingLabel, String accountId) {
            links.put(enableBankingLabel, accountId);
        }
    }
}
