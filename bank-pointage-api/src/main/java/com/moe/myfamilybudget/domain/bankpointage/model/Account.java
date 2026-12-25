package com.moe.myfamilybudget.domain.bankpointage.model;

/**
 * Compte courant (CPT-01) : un import bancaire, ses transactions et ses opérations en attente sont
 * rattachés à un compte (voir back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt
 * MyFamilyBudget). Un compte n'est jamais supprimé, seulement clôturé puis, le cas échéant, rouvert
 * (section 3.2 du document 35) : {@link #STATUS_CLOS} bloque l'import (manuel et automatique) sans
 * restreindre la catégorisation, la ventilation, la suppression ou le commentaire des transactions
 * déjà présentes.
 */
public record Account(String id, String label, String status) {

    public static final String STATUS_ACTIF = "ACTIF";
    public static final String STATUS_CLOS = "CLOS";

    public Account {
        if (id == null || id.isBlank()) id = java.util.UUID.randomUUID().toString().substring(0, 8);
        if (status == null || status.isBlank()) status = STATUS_ACTIF;
    }

    /** Nouveau compte actif, avec un identifiant généré. */
    public static Account create(String label) {
        return new Account(null, label, STATUS_ACTIF);
    }

    public boolean isActif() {
        return STATUS_ACTIF.equals(status);
    }
}
