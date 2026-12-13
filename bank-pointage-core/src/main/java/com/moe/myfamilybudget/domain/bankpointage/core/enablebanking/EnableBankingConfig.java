package com.moe.myfamilybudget.domain.bankpointage.core.enablebanking;

import com.moe.myfamilybudget.domain.bankpointage.model.EnableBankingException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Centralise la configuration Enable Banking et détermine si la synchronisation
 * automatique peut être activée.
 *
 * <p>EB-06 : l'état interne est encapsulé dans un instantané immuable ({@link ConfigSnapshot})
 * échangé atomiquement via {@link #reconfigure(String, String, String)}, ce qui permet une
 * reconfiguration à chaud sans redémarrage (y compris si une synchronisation est en cours).</p>
 */
public class EnableBankingConfig {

    private static final Logger log = LoggerFactory.getLogger(EnableBankingConfig.class);

    private record ConfigSnapshot(
            String applicationId,
            String privateKeyPath,
            List<EnableBankingAccounts.Account> accounts,
            boolean configured,
            String unavailableReason,
            EnableBankingJwtSigner signer) {
    }

    private final String initialApplicationId;
    private final String initialPrivateKeyPath;
    private final String initialAccountsRaw;
    private final String apiBaseUrl;
    private final Duration timeout;
    private final Clock clock;

    private volatile ConfigSnapshot state;

    public EnableBankingConfig(String applicationId, String privateKeyPath, String accountsRaw,
            String apiBaseUrl, int timeoutSeconds) {
        this(applicationId, privateKeyPath, accountsRaw, apiBaseUrl, timeoutSeconds, Clock.systemUTC());
    }

    EnableBankingConfig(String applicationId, String privateKeyPath, String accountsRaw,
            String apiBaseUrl, int timeoutSeconds, Clock clock) {
        this.initialApplicationId = applicationId == null ? "" : applicationId.trim();
        this.initialPrivateKeyPath = privateKeyPath == null ? "" : privateKeyPath.trim();
        this.initialAccountsRaw = accountsRaw;
        this.apiBaseUrl = apiBaseUrl.endsWith("/") ? apiBaseUrl.substring(0, apiBaseUrl.length() - 1) : apiBaseUrl;
        this.timeout = Duration.ofSeconds(Math.max(1, timeoutSeconds));
        this.clock = clock;
        this.state = new ConfigSnapshot(
                this.initialApplicationId,
                this.initialPrivateKeyPath,
                EnableBankingAccounts.parse(accountsRaw),
                false,
                "Synchronisation Enable Banking non initialisée.",
                null);
    }

    /** À appeler une fois au démarrage (méthode d'initialisation du bean déclaré par le composition root). */
    public void init() {
        reconfigure(initialApplicationId, initialPrivateKeyPath, initialAccountsRaw);
    }

    /**
     * Reconfigure à chaud l'accès Enable Banking en mémoire (EB-06). Thread-safe : les
     * synchronisations éventuellement en cours continuent sur l'instantané précédent.
     */
    public synchronized void reconfigure(String applicationId, String privateKeyPath, String accountsRaw) {
        String appId = applicationId == null ? "" : applicationId.trim();
        String keyPathStr = privateKeyPath == null ? "" : privateKeyPath.trim();
        List<EnableBankingAccounts.Account> parsedAccounts = EnableBankingAccounts.parse(accountsRaw);

        if (appId.isEmpty()) {
            this.state = disabled(appId, keyPathStr, parsedAccounts,
                    "MYFAMILYBUDGET_ENABLE_BANKING_APPLICATION_ID n'est pas renseignée.");
            return;
        }
        if (keyPathStr.isEmpty()) {
            this.state = disabled(appId, keyPathStr, parsedAccounts,
                    "MYFAMILYBUDGET_ENABLE_BANKING_PRIVATE_KEY_PATH n'est pas renseignée.");
            return;
        }
        if (parsedAccounts.isEmpty()) {
            this.state = disabled(appId, keyPathStr, parsedAccounts,
                    "MYFAMILYBUDGET_ENABLE_BANKING_ACCOUNTS n'est pas renseignée ou vide.");
            return;
        }

        Path keyPath = Path.of(keyPathStr);
        if (!Files.isReadable(keyPath) || Files.isDirectory(keyPath)) {
            this.state = disabled(appId, keyPathStr, parsedAccounts,
                    "le certificat attendu à \"" + keyPathStr + "\" est introuvable ou illisible.");
            return;
        }

        try {
            String pemContent = Files.readString(keyPath, StandardCharsets.UTF_8);
            EnableBankingJwtSigner newSigner = new EnableBankingJwtSigner(pemContent, appId, clock);
            this.state = new ConfigSnapshot(appId, keyPathStr, parsedAccounts, true, null, newSigner);
            log.info("Synchronisation Enable Banking activée pour {} compte(s).", parsedAccounts.size());
        } catch (IOException | EnableBankingException e) {
            this.state = disabled(appId, keyPathStr, parsedAccounts,
                    "le certificat à \"" + keyPathStr + "\" n'a pas pu être lu : " + e.getMessage());
        }
    }

    private static ConfigSnapshot disabled(
            String appId, String keyPathStr, List<EnableBankingAccounts.Account> accounts, String reason) {
        String message = "Synchronisation Enable Banking désactivée : " + reason
                + " Voir les réglages de connexion bancaire.";
        log.info(message);
        return new ConfigSnapshot(appId, keyPathStr, accounts, false, message, null);
    }

    public boolean isConfigured() {
        return state.configured();
    }

    /** Message explicatif à afficher/journaliser quand {@link #isConfigured()} est faux. */
    public String unavailableReason() {
        return state.unavailableReason();
    }

    public List<EnableBankingAccounts.Account> accounts() {
        return state.accounts();
    }

    public String apiBaseUrl() {
        return apiBaseUrl;
    }

    public Duration timeout() {
        return timeout;
    }

    /** @throws EnableBankingException si {@link #isConfigured()} est faux */
    String issueToken() {
        ConfigSnapshot current = state;
        if (!current.configured()) {
            throw new EnableBankingException(current.unavailableReason());
        }
        return current.signer().issueToken();
    }
}
