# JOURNAL-IA

Ce journal concerne la branche `clean` (version du prof réorganisée). Les exercices naïfs C1 à C3 restent documentés sur `main`.

## TD — Application des principes de conception sur Kilasy

> **Demande du client :** appliquer les principes de conception du cours à la version clean de Kilasy, par petits pas, sans changer le comportement observable, avec des commits conventionnels, un test vert après chaque étape et un push à chaque étape. Commencer par une lecture complète et un diagnostic avant toute modification.

### En résumé

| | |
|---|---|
| **Branche de travail** | `clean`, créée depuis `upstream/clean` ; `main` laissée intacte |
| **Point de départ** | `634a3ce C3 (clean)`, 13 tests verts |
| **Fichiers créés** | 29 (20 dans `src/main`, 8 fichiers de test, `JOURNAL-IA.md`) |
| **Fichiers supprimés** | `src/main/java/hei/school/Exercise.java` (remplacé par `domain/Exercise.java`) |
| **Fichiers modifiés** | 13 (dont `README.md` et un test existant) |
| **Tests** | 46 à la fin, contre 13 au départ |
| **Limite repérée (non corrigée)** | `schema.sql` n'impose pas « échéance ou durée » ; la règle vit dans `SubmissionWindow` et la création d'exercice |

---

### Échange 1 · Choisir la branche de travail

**Proposition :** récupérer la version clean sans écraser le travail existant : créer une branche locale `clean` depuis `upstream/clean`, puis la pousser sur `origin`, plutôt qu'un `reset --hard` sur `main`.

**Décision :** gardé, avec « oui, créer la branche clean. »

**Pourquoi :** `main` contient les versions naïves C1–C3, leur journal et son historique déjà poussé. La branche `clean` permet de travailler sur le code du prof sans rien détruire.

---

### Échange 2 · Diagnostic avant de coder

**Proposition :** lire les 16 classes et les 3 tests, lancer `mvn test` (13 verts), puis passer la grille de conception et la grille clean code sur chaque classe. Résultat : 8 problèmes classés du plus coûteux au moins coûteux — absence de filet de sécurité, SQL et `row.get()` hors infrastructure, cas d'usage dans les contrôleurs, recherche d'étudiant dupliquée trois fois, `null` comme signal d'absence, `Exercise` mutable, `catch (Exception)`, booléen `isCritical()` dans le port de notification.

**Décision :** gardé, puis consigne de tout appliquer : « fais juste tout en t'assurant de bien appliquer toutes les pratiques permettant de rendre le projet plus clean ». J'ai donc enchaîné sans redemander validation avant chaque modification, tout en gardant un commit et un push par pas.

**Refusé (hors sujet) :** une interface par classe, Factory/Registry, export PDF ou JSON « au cas où », authentification, changement des formats HTTP/CSV, ordre email puis SMS, modification de `GradeRules` ou `SubmissionWindow`, héritage. Raison : aucun besoin constaté, ou risque de casser le contrat observable.

---

### Échange 3 · Filet de sécurité

**Ce que l'IA a fait :** écrit six fichiers de tests de caractérisation avant de toucher au code : endpoints HTTP, relevé, CSV, corps de l'email. Les tests passent de 13 à 29. Pour vérifier qu'ils protègent vraiment une règle, j'ai temporairement changé le barème 20 en 21 : 13 tests sont devenus rouges, puis j'ai restauré le fichier et rejoué la suite (29 verts). J'ai ajouté ensuite les tests de création, de `/start` et des étudiants (44 tests).

**Ma vérification :** les valeurs figées viennent du code existant, pas d'une supposition : 16,0 / 14,4 / 13,8 pour les notes, virgule décimale dans le CSV, point dans l'email, `feedback` absent du JSON quand la soumission n'est pas corrigée. Le second appel à `/start` ne renvoie pas de champ `message` dans la version clean : c'est mon assertion qui était fausse, je l'ai corrigée pour figer le comportement réel.

---

### Échange 4 · Les refactorings, un commit par pas

**Ce que l'IA a fait :** pour chaque pas, modifier le code, lancer `mvn test`, corriger jusqu'au vert, committer avec un message conventionnel, puis pousser sur `origin/clean`.

| Commit | Changement | Principe appliqué |
|---|---|---|
| `168fe5e` | Tests de caractérisation | filet de sécurité avant tout refactoring |
| `86096ef` | `StudentRepository` + `Student` | règle de trois, inversion des dépendances |
| `d5b7895` | `Exercise` devient un record dans `domain` | immuabilité, dérivation de `window()` |
| `eae855e` | `SubmissionRepository` + `SubmissionRecord` | SQL uniquement dans `infrastructure` |
| `8da3f0c` | `TranscriptRow`, `ExportRow`, suppression de `windowOf(Map)` | plus de `Map<String,Object>` ni de noms de colonnes hors adapter |
| `68014bc` | `Optional` au lieu de `null` pour le relevé | erreurs explicites |
| `e6d4496` | `DateTimeParseException` au lieu de `catch (Exception)` | erreurs précises, garde du 400 sur champ non-chaîne |
| `0eacbdc` | `TolerantGradeNotifier`, plus de `isCritical()` | composition à la place d'un booléen de comportement |
| `69f2a27` | `SubmitExercise`, `GradeSubmission`, `ApplicationException` | responsabilité unique, cas d'usage testables |
| `a2e258b` | `StartExercise`, `ApplicationExceptionHandler` | même découpage pour `/start`, erreurs HTTP centralisées |
| `2d76107` | Test de câblage Spring | vérifier l'injection sans base de données |
| `73fa0ad` | `Design notes` du README + ce journal | documenter les choix et les limites |
| `48f573b` | `st.phone` ajouté à la requête du CSV | correction d'un 500 trouvé en test réel |
| `2bfdf45` | virgules finales dans les groupes de colonnes SQL | éviter une couture de chaîne fragile |

**Ma vérification :** `mvn test` a été lancé après chaque modification ; la suite est restée verte (44, puis 45, puis 46 tests). Aucun test n'a été laissé rouge, aucun `git add .` ni push groupé en fin de travail.

### Échange 4bis · Test HTTP sur la vraie base

**Contexte :** au moment où j'ai écrit le journal, Docker n'était pas démarré ; j'avais donc vérifié le câblage des beans avec `SpringWiringTest` et j'ai écrit que je n'avais pas fait de test HTTP. L'utilisateur a ensuite démarré Docker, ce qui m'a permis de combler ce vide.

**Ce que l'IA a fait :** remis la base à zéro, lancé l'application, exécuté un script Python de 24 contrôles sur les endpoints réels, puis arrêté l'application que j'avais lancée.

| Contrôle | Résultat |
|---|---|
| Notes 16,0 / 14,4 / 11,2 / 8,0 / 13,8 | conformes, y compris Emma à 13,8 |
| Relevé avant notation : moyenne 14,40 ; après notation de Bob 10/10 : 16,20 | conformes |
| Noter la soumission 7 | 18,0, email avec `18.0/20`, log `[SMS] … 18,0/20.` |
| Exercice minuté : 201 puis 200 sur `/start`, 422 sans démarrage, 201 dans le délai, 422 après dépassement simulé | conformes |
| `/exports/grades.csv` | **500** au premier passage |

**Décision :** corrigé en deux commits (`48f573b`, `2bfdf45`). Le mapper `Student` lisait `phone` alors que la requête d'export ne le sélectionnait pas ; en ajoutant la colonne j'ai d'abord oublié une virgule entre les groupes, d'où le second correctif. Un test de garde vérifie maintenant que la requête contient toutes les colonnes lues par les mappers et que les groupes sont séparés.

**Deux faux positifs de mon script, pas des bugs de l'appli :** le log est écrit en UTF-16 par la redirection PowerShell et je le lisais en UTF-8 ; le second `/start` renvoie un `startedAt` tronqué aux microsecondes par PostgreSQL (comportement déjà présent dans le code `upstream/clean`, vérifié avec `git show 634a3ce`), alors que le premier appel utilise `LocalDateTime.now()`. J'ai ajusté le script, sans modifier ce comportement.

**Ce que je n'ai pas pu vérifier :** après le tout dernier correctif (`2bfdf45`), Docker a été arrêté avant que je puisse rejouer les 24 contrôles. Le correctif est couvert par les 46 tests unitaires verts, mais je ne prétends pas avoir rejoué le scénario HTTP complet après ce commit.

---

### Échange 5 · Notes d'architecture

**Proposition :** ajouter une section « Design notes » en anglais dans le README : les trois couches et le sens des dépendances, l'ajout d'un canal de notification (un `@Component` qui implémente `GradeNotifier`, éventuellement enveloppé dans `TolerantGradeNotifier`) et l'ajout d'une règle de fenêtre dans `domain`, sans toucher aux contrôleurs ni aux adapters.

**Décision :** gardé. J'ai aussi noté la limite non corrigée du schéma SQL pour ne pas laisser croire qu'elle a été réglée.

**Refusé (hors sujet) :** transformer `SubmissionWindow` en hiérarchie de stratégies pour un cas hypothétique de troisième type de fenêtre. Raison : aucun besoin constaté, et `SubmissionWindow` est déjà testé et partagé par tous les consommateurs.

---

### Ce que je retiens

Le coût d'un changement se juge au nombre de fichiers qu'il faut ouvrir. Au départ, changer une règle de temps imposait de toucher au contrôleur, au relevé, à l'export et au mapper SQL. Maintenant, la règle est dans `domain`, les cas d'usage dans `application`, et le SQL dans `infrastructure`. J'ai aussi appris à ne pas confondre « propre » et « abstrait » : les trois ports ajoutés ont chacun plusieurs appelants réels, alors que les interfaces « au cas où » ont été écartées. Enfin, les tests de caractérisation ont été plus utiles que prévu : ils ont piégé une de mes propres suppositions sur le second `/start`.
