# Release Notes — Silo Banque/Pointage (domain-bank-pointage)

Toutes les versions publiées de ce dépôt respectent la spécification [SemVer 2.0.0](https://semver.org/lang/fr/).

---

## [2.1.0-SNAPSHOT] - En cours

### Type de release
**Mineure** (nouvelles fonctionnalités rétro-compatibles — confirmé par le rapport japicmp, `suggestion: minor`)

### Résumé
Gestion de plusieurs comptes courants : création/renommage/clôture/réouverture d'un compte, rattachement des transactions importées et des opérations en attente à un compte, filtre par compte sur l'écran de transactions, déplacement d'une transaction vers un autre compte, réglages de solde par compte et restauration d'un compte à partir d'une sauvegarde.

### Changements par composant
- **`bank-pointage-api`** :
  - `AccountStore` : nouveau port (`create`/`rename`/`close`/`reopen`) et `AccountStore#restore(Account)` pour recréer un compte d'une sauvegarde avec son identifiant (CPT-03, CPT-21B, méthode par défaut).
  - Lecture et écriture ciblée des opérations en attente par compte (CPT-11A, CPT-11B).
- **`bank-pointage-core`** :
  - Ajout de la colonne `account_id` sur les transactions et les opérations en attente, avec backfill des données existantes (CPT-02).
  - Rattachement des transactions importées à un compte et association explicite d'un compte Enable Banking à un compte interne (CPT-07).
  - Filtre par compte sur la page de transactions (CPT-04B) et déplacement d'une transaction vers un autre compte (CPT-10).
  - Synchronisation Enable Banking scopée au compte : détection de doublon par compte (CPT-12D) et compte clos ignoré lors de la synchronisation (CPT-06).
  - Commentaire optionnel sur une transaction (CPT-09) et fondations des réglages de solde par compte (CPT-20B).

### Rétro-compatibilité & Compatibilité binaire
Aucune rupture : les ajouts ci-dessus sont additifs sur `bank-pointage-api`. Conformément à SemVer 2.0.0, le silo passe en version mineure `2.1.0`.

---

## [2.0.0] - 2026-12-13

### Type de release
**Majeure** (rupture d'API assumée sur `bank-pointage-api`)

### Résumé
Évolution du contrat de lecture paginée `BankTransactionPageReader` pour porter les filtres et le tri côté serveur, accompagnée de l'intégration complète Enable Banking (reconfiguration à chaud, réglages de synchronisation automatique et détection de l'expiration du consentement DSP2 à 90 jours).

### Changements par composant
- **`bank-pointage-api`** :
  - `BankTransactionPageReader.findTransactions(...)` accepte désormais les paramètres de filtrage/tri (`search`, `dateFilter`, `amountFilter`, `categoryFilter`, `sortBy`, `sortDir`).
  - Ajout de `EnableBankingSyncSettingsService`, `EnableBankingSyncSettings`, `EnableBankingSyncSettingsStore` et `EnableBankingConsentExpiredException` (EB-07, EB-08).
- **`bank-pointage-core`** :
  - `EnableBankingConfig.reconfigure(...)` thread-safe pour la reconfiguration à chaud sans redémarrage (EB-06).
  - Persistance JPA `enable_banking_sync_settings` (+ changelog Liquibase `eb-07-enable-banking-sync-settings`) et `DefaultEnableBankingSyncSettingsService` (EB-07).
  - Détection explicite des réponses d'expiration/révocation de consentement dans `EnableBankingClient` (EB-08).

### Rétro-compatibilité & Compatibilité binaire
**Rupture de compatibilité binaire (`major`)** : la méthode `BankTransactionPageReader.findTransactions(Boolean, int, int)` a été remplacée par `findTransactions(Boolean, String, String, String, String, String, String, int, int)`. Conformément à SemVer 2.0.0, le silo passe en version majeure `2.0.0`.

---

## [1.0.0] - 2026-12-07

### Type de release
Amélioration de fiabilité

### Résumé
La recherche, le tri et les filtres (date, montant, catégorie) de l'écran d'import bancaire
portent désormais sur l'ensemble des transactions, et non plus seulement sur la page déjà
affichée. Les opérations en attente indiquent aussi si elles ont été saisies à la main ou
importées automatiquement depuis une charge périodique.

### Compatibilité
Disponible dans MyFamilyBudget à partir de la version 0.2.0.

---

## [0.1.0] - 2026-11-22

### Type de release
**MINEURE** (nouvelles capacités rétro-compatibles : persistance relationnelle de l'import
bancaire, pagination serveur des transactions, import CSV multi-colonnes)

### Résumé
Documentation d'exigences (SRS/IRS) déjà publiée en `0.0.2-SNAPSHOT`, suivie de la bascule
complète du stockage de l'import bancaire d'un document JSON unique (`bank_import_document`)
vers un schéma relationnel (étapes 1 à 4 du plan de migration), de corrections de compatibilité
H2/PostgreSQL découvertes lors de cette bascule, et d'un assouplissement de l'import CSV
(libellé et montant répartis sur plusieurs colonnes). Aucun changement de contrat observable
pour les appelants existants (`BankReader`/`BankWriter`/`BankSnapshotWriter` inchangés) ; le
nouveau port `BankTransactionPageReader` est une addition pure.

### Changements par composant
- **`doc/srs.adoc`, `doc/irs.adoc`, `README.md`** : documentation d'exigences du silo (46 RF,
  14 NRF, 27 exigences d'interface), déjà livrée en `0.0.2-SNAPSHOT`, sans changement de code.
- **Import CSV (`bank-pointage-api`/`bank-pointage-core`)** : `BankImportModel.BankColumnMappingModel`
  gagne `extraLabelCols`, `creditCols`, `debitCols` (additif, constructeur de compatibilité
  conservé) ; `DefaultBankImportCalculationService.importTransactions()` concatène désormais
  toutes les colonnes de rôle `label` et agrège Montant et/ou Crédit/Débit, au lieu de ne
  retenir que la première colonne de chaque rôle. Validation assouplie : accepte Montant OU
  Crédit/Débit. Message d'erreur de validation inchangé (rétro-compatibilité du test existant).
- **Schéma relationnel de l'import bancaire (`bank-pointage-core`)** :
  - Étape 1 : nouvelles tables Liquibase vides (`bank_column_mapping`, `bank_category`,
    `bank_rule`, `bank_transaction`/`bank_transaction_split`, `bank_pending_operation`/`_split`,
    `bank_matching`/`_link`/`_link_tx`), sans impact sur le code applicatif.
  - Étape 2 : changeSet `bank-reloc-core-11` déclenchant la copie unique des données existantes
    de `bank_import_document` vers les nouvelles tables (implémentation `CustomTaskChange` côté
    dépôt `MyFamilyBudget`, seul module dépendant à la fois de `liquibase-core` et de ce silo).
  - Étape 3 : `JpaBankStore` lit et écrit désormais directement les tables relationnelles (10
    entités JPA + repositories, `BankRelationalMapper`) au lieu du document JSON unique, à
    contrat `BankReader`/`BankWriter`/`BankSnapshotWriter` strictement inchangé ;
    `bank_import_document` n'est plus lue ni écrite depuis ce silo (conservée en base comme
    copie de secours).
  - Étape 4 : nouveau port `BankTransactionPageReader` (addition) pour la lecture paginée et
    filtrée (catégorisé/non catégorisé) des transactions, sans charger la table entière.
  - Corrections découvertes en cours de bascule : nom de colonne SQL `month` renommé en
    `matching_month` (mot réservé provoquant une erreur de démarrage sous H2), ajout d'une clé
    primaire auto-incrémentée sur `bank_matching_link_tx` (oubli de l'étape 1), et flush/clear
    de l'`EntityManager` dans `JpaBankStore` entre la purge et la réinsertion des tables pour
    éviter des collisions de session Hibernate.
- **`pom.xml`, `bank-pointage-api/pom.xml`, `bank-pointage-core/pom.xml`** : version stable
  `0.1.0` (plus de suffixe `-SNAPSHOT`).

### Rétro-compatibilité & Compatibilité binaire
- Aucun changement de contrat observable : `BankReader`, `BankWriter`, `BankSnapshotWriter`
  inchangés ; `BankTransactionPageReader` est une addition pure.
- `bank_import_document` reste intacte en base (copie de secours) jusqu'à l'étape 5 (suppression),
  non incluse dans cette version.
- Rétro-compatibilité binaire garantie dans la plage `[0.1.0, 0.2.0)`.

---

## [0.0.1] - 2026-11-07

### Type de release
**Version initiale** (mise en place et validation de la structure autonome multi-dépôts)

### Résumé
Première version stable du silo Banque/Pointage (`domain-bank-pointage`), regroupant `bank-pointage-api` et `bank-pointage-core` avec import du BOM centralisé, cycle de build autonome et configuration de déploiement GitHub Packages.

### Changements par composant
- **`bank-pointage-api`** : contrats, ports, interfaces de service (import bancaire, pointage) (aucun changement métier).
- **`bank-pointage-core`** : moteurs de calcul purs, intégration Enable Banking sans Spring, et persistance JPA du document d'import bancaire.

### Rétro-compatibilité & Compatibilité binaire
Non applicable : version initiale, aucune version antérieure publiée.
