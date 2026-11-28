package com.moe.myfamilybudget.domain.bankpointage.port;

import java.util.List;
import java.util.Set;

/**
 * Port de persistance et lecture des provisions de lignes périodiques (PROV-04).
 */
public interface BankProvisionStore {

    /** Retourne l'ensemble des identifiants de lignes budgétaires provisionnées ("mises de côté") pour un mois. */
    Set<String> getProvisionedLineIds(String monthISO);

    /** Indique si une ligne budgétaire est marquée comme provisionnée pour un mois donné. */
    boolean isProvisioned(String monthISO, String budgetLineId);

    /** Bascule l'état coché / non coché de la provision d'une ligne sur un mois. Retourne le nouvel état. */
    boolean toggleProvision(String monthISO, String budgetLineId);

    /** Définit l'état de provision d'une ligne sur un mois. */
    void setProvision(String monthISO, String budgetLineId, boolean provisioned);

    /** Retourne toutes les provisions enregistrées. */
    List<BankProvisionItem> getAllProvisions();

    record BankProvisionItem(String monthISO, String budgetLineId, boolean provisioned) {}
}
