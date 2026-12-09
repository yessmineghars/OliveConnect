# Fiche 03 — Back-end Java : projet Spring Boot et modèle métier

## 1. Objectif de l'étape
Créer la partie **serveur** d'OliveConnect, écrite en Java, et y traduire le **diagramme de classes détaillé (fig. 3.16)** en classes Java.

Les **diagrammes d'états-transitions** (fig. 3.11 à 3.15, plus celui des alertes) deviennent des règles que le code fait respecter. Toute transition absente d'un diagramme est refusée.

Cette étape ne contient encore ni API ni base de données. On construit seulement la couche **modèle** : les objets métier et leurs règles. L'étape 4 ajoutera par-dessus les services (classes de contrôle), l'API REST et la sécurité.

## 2. Ce que nous avons construit
| Élément | Rôle |
|---|---|
| `backend/pom.xml` | Fiche d'identité du projet Maven : Java 17, Spring Boot 4.2.0, dépendances (web, validation, tests). |
| `backend/mvnw`, `mvnw.cmd`, `.mvn/` | **Maven Wrapper** : télécharge la bonne version de Maven tout seul (pas besoin de l'installer). |
| `OliveConnectApplication.java` | Point de départ du serveur (`@SpringBootApplication`). |
| `application.properties` | Réglages : nom de l'application, port 8080. |
| `commun/` | `CycleDeVie` (interface des statuts), `StatutDemande`, `RegleMetierException`, `TransitionInterditeException`. |
| `vergers/modele/` | `Verger`, `NiveauMat`, `StatutVerger`. |
| `collectes/modele/` | `Recolte`, `Tournee`, `SuiviTournee`, `DemandeModification`, `TypeRecolte`, `StatutRecolte`, `StatutTournee`, `TypeDemandeModification`. |
| `ressources/modele/` | `Ressource` (abstraite) → `Ouvrier`, `Materiel` → `Tracteur`, `Benne` ; `Affectation`, `Disponibilite`, `StatutRessource`, `StatutAffectation`. |
| `pressoirs/modele/` | `Pressoir`, `ReceptionOlives`. |
| `signalements/modele/` | `Signalement`, `SuiviSignalement`, `StatutSignalement`. |
| `notifications/modele/` | `Notification`. |
| `comptes/modele/` | `Utilisateur` (abstraite) → `Agriculteur`, `ResponsableCollecte`, `ChefEquipe`, `ResponsableLogistique`, `ResponsablePressoir`, `Administrateur` ; `DemandeInscription`, `JournalComptes`. |
| `performances/modele/` | `Parametres` (seuils de maturité et de pluie, variétés). |
| `backend/src/test/java/…` | 7 classes de tests JUnit, 33 tests (liste : `tests/junit/etape-03.md`). |

Au total : 41 classes Java dans `backend/src/main/java/tn/isims/oliveconnect/`.

## 3. Définitions
| Terme | Définition | Analogie | Exemple OliveConnect |
|---|---|---|---|
| **Spring Boot** | Cadre (framework) Java qui fournit un serveur web prêt à l'emploi et beaucoup d'outils. | Une cuisine équipée : on ne fabrique pas le four, on cuisine. | Le serveur OliveConnect démarre avec `OliveConnectApplication`. |
| **Maven** | Outil qui compile le projet, télécharge les bibliothèques et lance les tests. | Un chef de chantier qui commande les matériaux et organise le travail. | `./mvnw test` compile et lance les 33 tests. |
| **Dépendance** | Bibliothèque externe utilisée par le projet, déclarée dans `pom.xml`. | Un ingrédient acheté tout prêt. | `spring-boot-starter-webmvc`. |
| **Paquetage (package)** | Dossier qui regroupe des classes liées. | Les rayons d'un supermarché. | `tn.isims.oliveconnect.collectes.modele`. |
| **Classe abstraite** | Classe qu'on ne peut pas créer directement ; elle sert de modèle commun à ses sous-classes. | « Véhicule » : on achète une voiture ou un vélo, jamais un « véhicule » tout court. | `Ressource`, `Utilisateur`. |
| **Héritage** | Une sous-classe reprend les attributs et méthodes de sa classe mère. | Un enfant hérite des traits de ses parents. | `Benne extends Materiel extends Ressource`. |
| **Polymorphisme** | La même méthode se comporte différemment selon la classe réelle de l'objet. | « Déplace-toi » : l'oiseau vole, le poisson nage. | `suivants()` donne le diagramme de l'Ouvrier ou celui du Matériel. |
| **Énumération (enum)** | Type qui n'accepte qu'une liste fermée de valeurs. | Les feux tricolores : rouge, orange, vert, rien d'autre. | `StatutTournee { PLANIFIEE, EN_COURS, TERMINEE, ANNULEE }`. |
| **Interface** | Contrat : liste de méthodes qu'une classe promet de fournir. | Une prise électrique standard : tout appareil compatible s'y branche. | `CycleDeVie` : tout statut fournit `suivants()`. |
| **Encapsulation** | Attributs `private`, accessibles seulement par des méthodes qui contrôlent. | Un guichet de banque : on ne se sert pas dans le coffre. | Pas de `setStatut` libre : il vérifie le diagramme. |
| **Exception** | Signal d'erreur qui interrompt l'opération. | Un arbitre qui siffle une faute. | `TransitionInterditeException` : « EN_ATTENTE → EN_COURS ». |
| **Test unitaire (JUnit)** | Petit programme qui vérifie automatiquement un comportement. | Un contrôle technique de voiture, point par point. | « Une récolte refusée ne peut plus être validée ». |

## 4. Comment ça marche
Le statut d'un objet ne change que si son diagramme d'états l'autorise :

```mermaid
sequenceDiagram
    participant Appelant as Service (étape 4) / test
    participant R as Recolte
    participant S as StatutRecolte (enum)
    Appelant->>R: demarrer()
    R->>S: statut.peutPasserA(EN_COURS) ?
    alt transition dans le diagramme 3.11
        S-->>R: oui
        R->>R: statut = EN_COURS
    else transition absente
        S-->>R: non
        R-->>Appelant: TransitionInterditeException
    end
```

Chaque énumération recopie les flèches de son diagramme :
```java
case EN_ATTENTE -> Set.of(VALIDEE, REFUSEE, ANNULEE);
case REFUSEE    -> Set.of();          // aucune flèche sortante = état final
```

Pour les ressources, `Ressource.setStatut()` demande à la **sous-classe** quelles transitions sont permises (polymorphisme) :
```
Ressource (abstraite) : setStatut() ──▶ suivants(depuis)  (abstraite)
   ├── Ouvrier  : DISPONIBLE ⇄ AFFECTE, DISPONIBLE ⇄ INDISPONIBLE, AFFECTE → INDISPONIBLE   (fig. 3.14)
   └── Materiel : DISPONIBLE ⇄ AFFECTE, DISPONIBLE ⇄ EN_MAINTENANCE, AFFECTE → EN_MAINTENANCE,
                  EN_MAINTENANCE → HORS_SERVICE (final, puis suppression)              (fig. 3.15)
```

Les **associations** sont stockées par identifiant : une `Recolte` contient `vergerId`, pas l'objet `Verger`. C'est comme une fiche de bibliothèque qui note la cote du livre. Ce choix simplifie le XML et BaseX (étapes 6 à 8).

L'**architecture en couches** se remplit étape par étape :
```
Contrôleurs REST (étape 4)  →  Services = classes de contrôle (étape 4)  →  Dépôts / DAO (étape 8, BaseX)
                                         ↓ utilisent
                                Modèle métier  ← ÉTAPE 3
```

## 5. Lien avec la conception UML
- **Diagramme de classes (fig. 3.16)** → une classe Java par classe UML. Mêmes noms, mêmes attributs, mêmes héritages.
- **Diagramme de paquetages** → un paquetage Java par paquetage UML, avec un sous-paquetage `modele`.
- **Diagrammes d'états-transitions** → la méthode `suivants()` de chaque énumération de statut. La mapping est la suivante :

| Figure du rapport | Code Java |
|---|---|
| 3.11 Récolte | `StatutRecolte` |
| 3.12 Tournée | `StatutTournee` |
| 3.13 Affectation | `StatutAffectation` |
| 3.14 Ouvrier | `Ouvrier.suivants` |
| 3.15 Matériel | `Materiel.suivants` |

- **Opérations UML** → méthodes métier :
  - `setStatut` (contrôlé),
  - `marquerPrioritaire`,
  - `modifier(date, creneau)`,
  - `liberer`,
  - `mettreAJourCapacite`,
  - `traiter(decision)`,
  - `enregistrer` (constructeurs de `SuiviTournee` / `SuiviSignalement`).

  Les opérations de recherche (`rechercherParStatut`, `consulterHistorique`…) iront dans les **dépôts** à l'étape 8 : elles parcourent la base, pas un seul objet.

### ⚠ Écarts à reporter dans les diagrammes
Ces écarts s'ajoutent à ceux de la fiche 02, qui sont tous présents dans le code.

**Dans le diagramme de classes**

| Classe | Écart |
|---|---|
| `Utilisateur` | ajout de `prenom`, `email`, `telephone`, `actif` |
| `Pressoir` | ajout de `localisation` |
| `Signalement` | `statut` devient l'énumération **StatutSignalement** au lieu d'un texte |
| `SuiviSignalement` | ajout de `photo` (complément de l'agriculteur) |
| **StatutDemande** | nouvelle énumération {EN_ATTENTE, ACCEPTEE, REFUSEE}, utilisée par DemandeInscription et DemandeModification |
| **TypeDemandeModification** | nouvelle énumération {MODIFICATION, ANNULATION} |
| `Materiel` | l'attribut `type` s'appelle `typeMateriel` en Java, pour ne pas être confondu avec `getType()` (le nom de la sous-classe) |
| Identifiants | type `Long` en Java (`int` dans le UML) |
| Associations | représentées par des attributs `…Id`, par exemple `Recolte.agriculteurId`, `Tournee.responsableCollecteId`, `ReceptionOlives.responsablePressoirId`, `Ressource.responsableLogistiqueId`, `Notification.signalementId` |

**Dans les diagrammes d'états**
- `StatutRecolte` : ajout de l'état ANNULEE et de la transition EN_COURS → VALIDEE.
- Nouveau diagramme pour **StatutSignalement** : NOUVELLE → EN_COURS → TRAITEE ; NOUVELLE ou EN_COURS → REJETEE.

**À aligner dans le front à l'étape 5** (le Java suit la fig. 3.15)
- Le front de l'étape 2 permet de supprimer n'importe quel matériel ; le diagramme exige qu'il soit d'abord « Hors service ».
- Le front permet DISPONIBLE → HORS_SERVICE ; le diagramme impose de passer par « En maintenance ».

## 6. Commandes utilisées
| Commande | Rôle |
|---|---|
| start.spring.io (site web) | Génère le squelette du projet : Maven, Java 17, Spring Boot 4.2.0, groupe `tn.isims`, dépendances Spring Web et Validation. |
| `cd backend` | Se placer dans le dossier du serveur. |
| `./mvnw compile` | Compiler le code (vérifier qu'il n'a pas d'erreur). |
| `./mvnw test` | Compiler puis lancer tous les tests JUnit. |
| `./mvnw test -Dtest=RecolteTest` | Lancer une seule classe de tests. |
| `./mvnw spring-boot:run` | Démarrer le serveur sur http://localhost:8080. Il n'a encore aucune page : la réponse « Whitelabel Error Page » est normale à cette étape. `Ctrl+C` pour l'arrêter. |

## 7. Erreurs rencontrées et solutions
| Erreur | Cause | Solution |
|---|---|---|
| `cannot find symbol: class Benne` dans `ReceptionOlives.java` | `Benne` est dans un autre paquetage (`ressources.modele`) : Java ne la trouve pas sans `import`. | Ajout de `import tn.isims.oliveconnect.ressources.modele.Benne;`. |
| `mvn` : commande introuvable | Maven n'est pas installé globalement sur le PC. | Utiliser le **wrapper** `./mvnw`, fourni avec le projet. |
| (prévue) un test échoue après une modification | Le code ne respecte plus le diagramme. | Lire le nom du test (`@DisplayName`) et la ligne `expected … but was …`, puis corriger le code, pas le test. |

## 8. Questions de compréhension
1. **Pourquoi `Recolte` n'a-t-elle pas de `setStatut` libre ?**
   Parce qu'un statut ne peut changer qu'en suivant les flèches de la fig. 3.11. Le `setStatut` vérifie `peutPasserA` et lève `TransitionInterditeException` sinon.
2. **Pourquoi `Ressource` est-elle abstraite ?**
   Il n'existe pas de « ressource » tout court, seulement des ouvriers et des matériels. En plus, elle ne sait pas quel diagramme appliquer : c'est chaque sous-classe qui le fournit avec `suivants()`.
3. **Que se passerait-il si on appelait `declarerIndisponibilite()` sur un ouvrier déjà « Indisponible » ?**
   INDISPONIBLE → INDISPONIBLE n'est pas une flèche du diagramme 3.14. Le code lève donc `TransitionInterditeException` et le statut ne change pas.
4. **Que se passerait-il si un matériel « Disponible » était déclaré directement « Hors service » ?**
   C'est refusé. Il faut d'abord `signalerPanne()` (passage en maintenance), puis `declarerIrreparable()`.
5. **Pourquoi stocker `vergerId` plutôt que l'objet `Verger` dans `Recolte` ?**
   L'identifiant suffit pour retrouver le verger dans la base. Il est simple à écrire en XML (`<vergerId>3</vergerId>`) et évite de dupliquer le verger dans chaque récolte.

**Exercice** : dans `Recolte.java`, méthode `enregistrerAvancement`, l'avancement est plafonné à 99 % tant que la récolte n'est pas terminée.
- Ajoute un test dans `RecolteTest` : avec 1 200 kg récoltés sur 1 000 kg estimés, l'avancement vaut 99.
- Lance `./mvnw test` : tu dois obtenir 34 tests réussis.

## 9. Pour le rapport et la soutenance
**Texte proposé** :
> « La couche modèle du serveur traduit le diagramme de classes détaillé en 41 classes Java, réparties dans les paquetages du diagramme de paquetages. Les diagrammes d'états-transitions sont exécutables : chaque énumération de statut connaît les états suivants autorisés, et toute transition absente du diagramme lève une exception. Pour les ressources, le polymorphisme permet à l'Ouvrier et au Matériel d'appliquer chacun son propre cycle de vie avec la même méthode setStatut. 33 tests unitaires JUnit vérifient ces règles. »

**Captures à prendre** :
1. L'arborescence des paquetages dans l'explorateur de VS Code (`backend/src/main/java/tn/isims/oliveconnect/`).
2. `StatutRecolte.java` à côté de la figure 3.11.
3. `Ouvrier.suivants()` et `Materiel.suivants()` côte à côte, pour montrer le polymorphisme.
4. Le terminal après `./mvnw test` : `Tests run: 33, Failures: 0` et `BUILD SUCCESS`.
5. Un test volontairement cassé (en rouge), puis corrigé.
