package com.moe.myfamilybudget.domain.bankpointage.model;

/**
 * Exception levée lorsque Enable Banking signale que le consentement DSP2
 * (durée maximale 90 jours) a expiré ou a été révoqué.
 */
public class EnableBankingConsentExpiredException extends EnableBankingException {

    public EnableBankingConsentExpiredException(String message) {
        super(message);
    }

    public EnableBankingConsentExpiredException(String message, Throwable cause) {
        super(message, cause);
    }
}
