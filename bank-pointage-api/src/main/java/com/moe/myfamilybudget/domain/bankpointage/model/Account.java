package com.moe.myfamilybudget.domain.bankpointage.model;

import java.math.BigDecimal;

/**
 * Compte courant (CPT-01) : un import bancaire, ses transactions et ses opérations en attente sont
 * rattachés à un compte (voir back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt
 * MyFamilyBudget). Un compte n'est jamais supprimé, seulement clôturé puis, le cas échéant, rouvert
 * (section 3.2 du document 35) : {@link #STATUS_CLOS} bloque l'import (manuel et automatique) sans
 * restreindre la catégorisation, la ventilation, la suppression ou le commentaire des transactions
 * déjà présentes.
 *
 * <p>CPT-20B (section 3.7 du document 35) : réglages de solde par compte, saisis dans la vue Import
 * (3.1), remplaçant à terme (CPT-20C/D) les réglages globaux équivalents aujourd'hui portés par
 * {@code TresorerieSettingsModel} (dépôt {@code myfamilybudget-domain-treasury}, lui-même inchangé par
 * ce chantier) :
 * <ul>
 *   <li>{@code initialBalance} : solde du compte avant sa toute première transaction importée, utilisé
 *       en mode pivot {@link #PIVOT_MODE_AUTO} ;</li>
 *   <li>{@code pivotDate} : date pivot (format {@code AAAA-MM-DD}, même convention que
 *       {@code TresorerieSettingsModel.pivotDate}) ;</li>
 *   <li>{@code pivotMode} : {@link #PIVOT_MODE_AUTO} ou {@link #PIVOT_MODE_MANUAL} — mêmes valeurs
 *       littérales que {@code pivotMode} côté Trésorerie ({@code view/js/views/settings-view.js},
 *       dépôt {@code MyFamilyBudget}), reprises telles quelles pour ne pas introduire une seconde
 *       convention qu'il faudrait faire correspondre lors de la migration (CPT-20C) ;</li>
 *   <li>{@code balanceAtPivotDate} : solde du compte à sa date pivot, utilisé uniquement en mode
 *       {@link #PIVOT_MODE_MANUAL}.</li>
 * </ul>
 * Les quatre valeurs sont nullables (compte pas encore renseigné) et ne sont interprétées par aucun
 * calcul à ce stade (CPT-20B ne porte que le modèle, la persistance et le port d'écriture) — la
 * cohérence entre {@code pivotMode} et les deux champs qu'il active (section 3.7 : {@code manual}
 * sans {@code pivotDate}/{@code balanceAtPivotDate} renseignés, ou l'inverse) reste à valider par
 * l'écran de saisie (CPT-20C), pas ici.
 */
public record Account(String id, String label, String status,
        BigDecimal initialBalance, String pivotDate, String pivotMode, BigDecimal balanceAtPivotDate) {

    public static final String STATUS_ACTIF = "ACTIF";
    public static final String STATUS_CLOS = "CLOS";

    public static final String PIVOT_MODE_AUTO = "auto";
    public static final String PIVOT_MODE_MANUAL = "manual";

    public Account {
        if (id == null || id.isBlank()) id = java.util.UUID.randomUUID().toString().substring(0, 8);
        if (status == null || status.isBlank()) status = STATUS_ACTIF;
    }

    /**
     * @deprecated utiliser le constructeur à 7 arguments (CPT-20B, back/doc/architecture/
     * 35-backlog-comptes-courants-multiples.md) ; les quatre réglages de solde valent alors
     * {@code null} (compte pas encore renseigné, comportement inchangé pour tout appelant antérieur à
     * CPT-20B).
     */
    @Deprecated
    public Account(String id, String label, String status) {
        this(id, label, status, null, null, null, null);
    }

    /** Nouveau compte actif, avec un identifiant généré, sans réglage de solde (CPT-20C les reprendra une
     * seule fois sur le « Compte principal », voir la javadoc de classe). */
    public static Account create(String label) {
        return new Account(null, label, STATUS_ACTIF, null, null, null, null);
    }

    public boolean isActif() {
        return STATUS_ACTIF.equals(status);
    }

    /** CPT-20B : mode pivot manuel explicitement choisi (jamais déduit de l'absence des autres champs). */
    public boolean isPivotManuel() {
        return PIVOT_MODE_MANUAL.equals(pivotMode);
    }
}
