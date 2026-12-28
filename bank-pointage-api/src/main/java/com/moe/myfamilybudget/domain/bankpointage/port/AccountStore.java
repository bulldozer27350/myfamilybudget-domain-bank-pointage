package com.moe.myfamilybudget.domain.bankpointage.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.moe.myfamilybudget.domain.bankpointage.model.Account;

/**
 * Port de persistance des comptes courants (CPT-01 à CPT-03,
 * back/doc/architecture/35-backlog-comptes-courants-multiples.md, dépôt MyFamilyBudget).
 *
 * <p>Verbes explicites plutôt qu'un {@code save} générique : un compte ne se supprime jamais
 * (section 3.2 du document 35), seuls son libellé et son statut (actif/clos) peuvent changer.
 */
public interface AccountStore {

    List<Account> findAll();

    /**
     * Recherche un compte par son identifiant.
     *
     * <p>Méthode par défaut (rétrocompatibilité binaire japicmp, même raison que
     * {@link BankWriter#replaceMatchingForMonth}) : implémentée ici au-dessus de {@link #findAll()}
     * pour que tout adaptateur existant continue de compiler sans modification ;
     * {@code JpaAccountStore} la surcharge pour éviter de charger tous les comptes (CPT-07,
     * back/doc/architecture/35-backlog-comptes-courants-multiples.md).
     */
    default Optional<Account> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return findAll().stream().filter(a -> id.equals(a.id())).findFirst();
    }

    /** Crée un nouveau compte actif et retourne son identifiant généré. */
    Account create(String label);

    /**
     * CPT-21B (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.8, dépôt
     * MyFamilyBudget) : recrée un compte issu d'une sauvegarde, en conservant son identifiant, son
     * libellé, son statut et ses réglages de solde. N'écrase jamais un compte existant.
     *
     * <p>Méthode par défaut (rétrocompatibilité binaire japicmp, même raison que {@link #findById}).
     *
     * @throws IllegalArgumentException si un compte porte déjà cet identifiant
     */
    default void restore(Account account) {
        throw new UnsupportedOperationException("restore non supporte par cet adaptateur AccountStore");
    }

    void rename(String id, String label);

    /** Bloque l'import (manuel et automatique) sans restreindre les autres opérations sur les transactions existantes. */
    void close(String id);

    /** Réactive l'import (manuel et automatique) d'un compte clos. */
    void reopen(String id);

    /**
     * CPT-20B (back/doc/architecture/35-backlog-comptes-courants-multiples.md, section 3.7) : renseigne
     * en une seule fois les quatre réglages de solde du compte (voir la javadoc de {@link Account}) —
     * jamais de mise à jour partielle, pour ne jamais laisser une valeur orpheline d'un appel
     * interrompu (ex. {@code balanceAtPivotDate} renseigné sans {@code pivotDate}). Chaque argument
     * {@code null} efface la valeur existante (remplacement complet, pas une fusion) ; la cohérence
     * entre {@code pivotMode} et les champs qu'il active reste à valider par l'appelant (CPT-20C),
     * pas ici.
     *
     * <p>Méthode par défaut (rétrocompatibilité binaire japicmp, même raison que {@link #findById}) :
     * tout adaptateur existant continue de compiler, mais lève si elle est appelée sans être
     * surchargée.
     *
     * @throws IllegalArgumentException si le compte est inconnu
     */
    default void updateBalanceSettings(String id, BigDecimal initialBalance, String pivotDate,
            String pivotMode, BigDecimal balanceAtPivotDate) {
        throw new UnsupportedOperationException(
                "updateBalanceSettings non supporte par cet adaptateur AccountStore");
    }
}
