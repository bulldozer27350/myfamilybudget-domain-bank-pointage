package com.moe.myfamilybudget.domain.bankpointage.calculation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Ligne budgétaire active pour un mois, sous une forme neutre (RF-500, voir
 * doc/architecture/07-domaine-banque-pointage.md et 08-domaine-analyse.md).
 *
 * <p>Type partagé par Pointage (RF-501) et Analyse (RF-600) : un consommateur ne doit pas savoir
 * si la ligne provient d'un {@code ChargeModel}, d'un {@code IncomeModel} ou d'un
 * {@code PlacementModel}. Sa construction est une étape de composition en amont, hors des moteurs
 * de calcul.
 *
 * @param id         identifiant de la ligne source, référencé par les rapprochements bancaires
 * @param label      libellé affichable
 * @param kind       nature de la ligne : {@code "charge"}, {@code "revenu"} ou {@code "placement"}
 * @param monthly    montant prévu pour le mois (2 décimales)
 * @param categoryId catégorie associée, chaîne vide si aucune
 * @param dueMonths  liste des mois d'échéance (1 à 12), vide si échéance tous les mois
 */
public record BudgetLineProjection(
        String id,
        String label,
        String kind,
        BigDecimal monthly,
        String categoryId,
        List<Integer> dueMonths) {

    public BudgetLineProjection {
        if (id == null) id = "";
        if (label == null) label = "";
        if (kind == null) kind = "charge";
        monthly = monthly == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : monthly.setScale(2, RoundingMode.HALF_UP);
        if (categoryId == null) categoryId = "";
        dueMonths = dueMonths == null ? List.of() : List.copyOf(dueMonths);
    }

    public BudgetLineProjection(String id, String label, String kind, BigDecimal monthly, String categoryId) {
        this(id, label, kind, monthly, categoryId, List.of());
    }

    public boolean isPeriodic() {
        return dueMonths != null && !dueMonths.isEmpty() && dueMonths.size() < 12;
    }

    public boolean isDueInMonth(int month1To12) {
        return dueMonths == null || dueMonths.isEmpty() || dueMonths.contains(month1To12);
    }

    public BigDecimal amountPerOccurrence() {
        BigDecimal effective = monthly != null ? monthly : BigDecimal.ZERO;
        int count = (dueMonths == null || dueMonths.isEmpty()) ? 12 : dueMonths.size();
        return effective.multiply(BigDecimal.valueOf(12))
                .divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }
}
