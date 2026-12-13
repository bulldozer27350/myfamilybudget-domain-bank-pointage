# Changelog — Banque/Pointage

Toutes les évolutions notables de ce dépôt sont documentées dans ce fichier,
régénéré automatiquement par [git-cliff](https://git-cliff.org/) à partir des
messages de commit ([Conventional Commits](https://www.conventionalcommits.org/fr/),
voir `CONTRIBUTING.md`). Pour le résumé rédigé à la main par version
(type de release, rétro-compatibilité), voir `release-note.md`.

## [2.0.0] - 2026-12-13

### Ajouté

- Add hot reconfiguration, sync settings and consent expiration detection (EB-06 to EB-08) (3d39ca7)


### Autres

- Reprise du developpement : 1.0.1-SNAPSHOT (2bd9b25)

- Release 2.0.0 (4ca766c)


### Build

- **[Changement non rétrocompatible]** Bump major version to 2.0.0-SNAPSHOT for BankTransactionPageReader API break (1bae2fc)


### Corrigé

- Stub Mockito manquant dans JpaBankStoreMatchingReplaceTest (1007ee5)

- Flusher la ligne bank_matching avant d'inserer ses liens (fece24f)

- Flusher la suppression des bank_matching_link_tx avant celle de leurs liens (7222e79)


### Divers

- Met a jour version-suggestion.json (REL-050) [skip ci] (c11e147)

- Met a jour version-suggestion.json (REL-050) [skip ci] (b6053a3)

- Met a jour version-suggestion.json (REL-050) [skip ci] (9a95c7d)

- Met a jour version-suggestion.json (REL-050) [skip ci] (042e74f)

- Met a jour version-suggestion.json (REL-050) [skip ci] (d2b9f6c)

- Met a jour version-suggestion.json (REL-050) [skip ci] (1acc354)

- Met a jour version-suggestion.json (REL-050) [skip ci] (5346012)


### Documentation

- Met a jour CHANGELOG.md (v1.0.0) [skip ci] (7ac65ae)


### Performance

- Ecrire uniquement le mois modifie lors d'un pointage (c33dba5)


## [1.0.0] - 2026-12-07

### Ajouté

- Support dueMonths, provision statuses and persistence (PROV-03, PROV-04) (c339af7)

- Ajouter l'origine d'une operation en attente (PROV-15) (80a865d)

- Filtrer les transactions par date, montant et catégorie avant pagination (4f1791a)


### Autres

- Reprise du developpement en continu : 0.1.1-SNAPSHOT (66fcce2)

- Factoriser le numéro de version du dépôt (89787f2)

- Release 1.0.0 (412c967)


### Build

- Ajoute la configuration git-cliff (REL-040) (0d13480)

- Ajoute le script de suggestion de version (REL-050) (ccdd6ae)

- Active le rapport XML japicmp necessaire a la suggestion (REL-050) (bcc23d1)


### Corrigé

- Set updatePomFile=true for proper CI-friendly POM installation in m2 (17678c3)

- **[Changement non rétrocompatible]** Appliquer la recherche de libellé avant la pagination des transactions (697088b)

- **[Changement non rétrocompatible]** Trier les transactions côté serveur, avant la pagination (96f9511)

- Corriger l'erreur `function lower(bytea) does not exist` sur base PgSQL (f0351ae)

- Committer CHANGELOG.md et version-suggestion.json des leur premiere generation (a07d6f1)

- Accorder les droits d'ecriture au job build pour le push sur main (efd854d)


### Divers

- Met a jour version-suggestion.json (REL-050) [skip ci] (abf0730)

- Met a jour version-suggestion.json (REL-050) [skip ci] (2d2e6fd)


### Documentation

- Documente la convention Conventional Commits (REL-020) (f87793b)

- Consolider les sections en une seule 1.0.0 (837f92e)


### Intégration continue

- Valide les messages de commit sur les pull requests (REL-020) (cea7b2d)

- Active japicmp (comparaison API binaire a la derniere version publiee, REL-030) (42b9e42)

- Genere et publie CHANGELOG.md a chaque release (REL-040) (fa2cc25)

- Calcule et publie la suggestion de version a chaque merge sur main (REL-050) (370eac8)


## [0.1.0] - 2026-11-22

### Autres

- Ajout SRS/IRS avec methode de verification (I/A/D/T) et reprise en 0.0.2-SNAPSHOT (6315221)

- Import CSV : libellé et montant répartis sur plusieurs colonnes (crédit/débit) (b71fae8)

- Banque/Pointage : nouveau schéma relationnel pour l'import bancaire (étape 1/5) (ececb35)

- Banque/Pointage : implémentation de la migration JSON -> relationnel (étape 2/5) (20b43a7)

- Revert "Banque/Pointage : implémentation de la migration JSON -> relationnel (étape 2/5)" (5d0772c)

- Banque/Pointage : changeSet de migration des données existantes (étape 2/5) (2205f12)

- Banque/Pointage : bascule de JpaBankStore sur le schema relationnel (etape 3/5) (bb2256c)

- Banque/Pointage : lecture paginee/filtree des transactions (etape 4/5) (1746314)

- Banque/Pointage : corrections persistance et compatibilite H2 (etapes 1 a 3) (f1c1e48)

- Fixing E2E tests (fffd739)

- Banque/Pointage : renommage colonne SQL 'month' en 'matching_month' (e1bc1d8)

- Release 0.1.0 (0948cc7)


## [0.0.1] - 2026-11-07

### Autres

- Apply patch: 0005-silos-7-domaines-restants.patch via AutoPatcher (bbeb4b5)

- Apply patch: myfamilybudget-domain-bank-pointage-0001-ci-release-workflow.patch via AutoPatcher (0b53071)

- Ajout d'une section sur le processus de release dans le readme (6abc125)

- Release 0.0.1 (845ce97)


<!-- genere automatiquement par git-cliff, ne pas editer a la main -->
