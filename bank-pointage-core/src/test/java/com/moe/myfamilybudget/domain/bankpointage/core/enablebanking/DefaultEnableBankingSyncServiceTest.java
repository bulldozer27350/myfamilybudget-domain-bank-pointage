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
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.moe.myfamilybudget.domain.bankpointage.model.Account;
import com.moe.myfamilybudget.domain.bankpointage.model.BankImportModel;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingException;
import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncResult;
import com.moe.myfamilybudget.domain.bankpointage.port.AccountStore;
import com.moe.myfamilybudget.domain.bankpointage.port.BankImportChange;
import com.moe.myfamilybudget.domain.bankpointage.port.BankImportModifier;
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
}
