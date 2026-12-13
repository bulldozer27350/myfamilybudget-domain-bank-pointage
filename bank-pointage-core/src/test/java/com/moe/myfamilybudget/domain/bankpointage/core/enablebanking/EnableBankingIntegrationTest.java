package com.moe.myfamilybudget.domain.bankpointage.core.enablebanking;

import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingSyncSettings;
import com.moe.myfamilybudget.domain.bankpointage.port.EnableBankingSyncSettingsStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnableBankingIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldHotReconfigureEnableBankingConfig() throws Exception {
        EnableBankingConfig config = new EnableBankingConfig("", "", "", "https://api.enablebanking.com", 15);
        config.init();
        assertThat(config.isConfigured()).isFalse();

        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair kp = gen.generateKeyPair();
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getEncoder().encodeToString(kp.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        Path keyFile = tempDir.resolve("private_key.pem");
        Files.writeString(keyFile, pem);

        config.reconfigure("app-999", keyFile.toString(), "FR760001|uid-1");

        assertThat(config.isConfigured()).isTrue();
        assertThat(config.accounts()).hasSize(1);
        assertThat(config.issueToken()).isNotBlank();
    }

    @Test
    void shouldDetectConsentExpirationResponses() {
        assertThat(EnableBankingClient.isConsentExpiredResponse(401, "unauthorized")).isTrue();
        assertThat(EnableBankingClient.isConsentExpiredResponse(403, "forbidden")).isTrue();
        assertThat(EnableBankingClient.isConsentExpiredResponse(404, "{\"error\":\"ACCOUNT_DOES_NOT_EXIST\"}")).isTrue();
        assertThat(EnableBankingClient.isConsentExpiredResponse(500, "internal error")).isFalse();
    }

    @Test
    void shouldUpdateAndPersistSyncSettings() {
        AtomicReference<EnableBankingSyncSettings> saved = new AtomicReference<>(EnableBankingSyncSettings.defaults());
        EnableBankingSyncSettingsStore store = new EnableBankingSyncSettingsStore() {
            @Override
            public EnableBankingSyncSettings load() {
                return saved.get();
            }

            @Override
            public void save(EnableBankingSyncSettings settings) {
                saved.set(settings);
            }
        };

        DefaultEnableBankingSyncSettingsService service = new DefaultEnableBankingSyncSettingsService(store);
        Instant expires = Instant.parse("2027-03-13T08:00:00Z");
        service.recordConsentExpiresAt(expires);

        EnableBankingSyncSettings updated = service.updateSchedule(true, true, 12);
        assertThat(updated.syncOnStartup()).isTrue();
        assertThat(updated.periodicSyncEnabled()).isTrue();
        assertThat(updated.periodicSyncIntervalHours()).isEqualTo(12);
        assertThat(updated.consentExpiresAt()).isEqualTo(expires);

        assertThatThrownBy(() -> service.updateSchedule(false, true, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
