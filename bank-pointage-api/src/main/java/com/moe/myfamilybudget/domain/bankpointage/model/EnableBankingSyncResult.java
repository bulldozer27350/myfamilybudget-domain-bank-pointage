package com.moe.myfamilybudget.domain.bankpointage.model;

import java.util.List;

public record EnableBankingSyncResult(List<AccountResult> accounts) {

    public record AccountResult(
            String label,
            int imported,
            int duplicates,
            int autoCategorized,
            /** {@code null} si la synchronisation de ce compte a réussi. */
            String error,
            /** CPT-06 : {@code true} si ce compte est clos côté MyFamilyBudget — sauté volontairement,
             * ce n'est pas un échec ({@link #error()} reste {@code null} dans ce cas). */
            boolean skipped
    ) {
        /** @deprecated utiliser le constructeur à 6 arguments (CPT-06) ; {@code skipped} vaut alors {@code false}. */
        @Deprecated
        public AccountResult(String label, int imported, int duplicates, int autoCategorized, String error) {
            this(label, imported, duplicates, autoCategorized, error, false);
        }
    }
}
