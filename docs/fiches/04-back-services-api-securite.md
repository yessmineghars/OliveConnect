# Fiche 04 — Back-end Java : services métier, API REST, sécurité

## 1. Objectif de l'étape
À l'étape 3, le serveur connaissait les **objets** métier (Verger, Récolte, Tournée…) et leurs cycles de vie. Mais personne ne pouvait encore s'en servir.

L'étape 4 ajoute trois couches par-dessus le modèle :
1. **les dépôts (DAO)** : ils rangent et retrouvent les objets (en mémoire pour l'instant, dans BaseX à l'étape 8) ;
2. **les services**, appelés « Gestionnaires » : ce sont les **classes de contrôle** du rapport. Ils appliquent toutes les règles de l'énoncé et des fiches de cas d'utilisation (erreurs E1/E2, alternatives A1/A2, notifications) ;
3. **l'API REST** : les adresses web que le front appellera, protégées par une **connexion** (session et mots de passe chiffrés).

Toutes les règles écrites en JavaScript à l'étape 2 (`regles-metier.js`) existent maintenant en Java, et elles sont testées. Le front sera branché sur cette API à l'étape 5.

## 2. Ce que nous avons construit
| Élément | Rôle |
|---|---|
| `commun/Identifiable`, `Depot`, `DepotMemoire` | Contrat commun des dépôts (enregistrer, trouver, lister, supprimer) et sa réalisation en mémoire (un `TreeMap` + un compteur d'identifiants). |
| `<paquetage>/depot/` (17 interfaces + 17 réalisations) | Un dépôt par classe stockée, par exemple `DepotRecoltes` / `DepotRecoltesMemoire`, avec ses recherches (`rechercherParStatut`, `trouverParLogin`…). |
| `commun/DonneesDemonstration` | Charge au démarrage les mêmes données que le front (7 comptes, 14 vergers, 7 récoltes, 2 tournées, 14 ressources…), avec les mêmes numéros. |
| `<paquetage>/service/` (13 Gestionnaires) | Classes de contrôle : `GestionnaireRecoltes`, `GestionnaireDemandes`, `GestionnaireSuivi`, `GestionnaireReceptions`, `GestionnaireOuvriers` (rapport) ; plus `GestionnaireVergers`, `Notifications`, `Affectations`, `Materiels`, `Pressoirs`, `Signalements`, `Comptes`, `Parametres` ⚠. |
| `Donnees…` (records) | Les données reçues d'un formulaire, par exemple `DonneesDeclaration(vergerId, type, variete, quantiteEstimee, dateSouhaitee, motifUrgence)`. |
| `echangesxml/meteo/SimulateurMeteo` | Prévisions de pluie simulées (toujours les mêmes pour une même date). |
| `commun/…Exception` | `ObjetIntrouvable`, `AccesRefuse`, `NonConnecte`, `Conflit` (avec `idExistant`), `ConfirmationRequise` (avec les avertissements). |
| `<paquetage>/api/` (15 contrôleurs REST) | `ControleurRecoltes`, `ControleurTournees`, `ControleurAlertes`… Une adresse par action. |
| `commun/api/GestionnaireErreurs` | Transforme chaque exception en réponse JSON `{statut, code, message, idExistant, avertissements}`. |
| `commun/api/UtilisateurCourant` | Répond à « qui fait la requête ? » à partir de la session, et vérifie le profil. |
| `comptes/securite/ConfigurationSecurite` | Règles de Spring Security : adresses publiques, connexion, déconnexion, erreurs 401 en JSON. |
| `comptes/securite/ServiceAuthentification` | Retrouve un compte par son login pour que Spring vérifie le mot de passe. |
| `application.properties` | Port **8081** ; cookie de session `SameSite=Strict` ; session de 30 minutes. |
| Tests | 56 nouveaux tests JUnit, donc 89 en tout (`tests/junit/etape-04.md`) ; collection Postman de 62 requêtes (`tests/postman/`). |

## 3. Définitions
| Terme | Définition | Analogie | Exemple OliveConnect |
|---|---|---|---|
| **Architecture en couches** | Le code est rangé en étages ; chaque étage ne parle qu'à celui du dessous. | Un restaurant : serveur → cuisinier → réserve. | Contrôleur → Gestionnaire → Dépôt → modèle. |
| **Dépôt (DAO)** | Objet qui range et retrouve les objets métier, en cachant *où* ils sont stockés. | Le magasinier : on lui demande une pièce, peu importe l'étagère. | `DepotRecoltes.rechercherParStatut(EN_ATTENTE)`. |
| **Interface / réalisation** | L'interface dit *quoi* ; la réalisation dit *comment*. On peut changer la réalisation sans toucher au reste. | Une prise électrique : on change d'appareil sans refaire le mur. | `DepotRecoltesMemoire` aujourd'hui, une version BaseX à l'étape 8. |
| **Service (classe de contrôle)** | Classe qui enchaîne les étapes d'un cas d'utilisation et applique les règles. | Le chef de cuisine qui suit la recette. | `GestionnaireDemandes.planifier(...)`. |
| **Injection de dépendances** | Spring crée les objets et donne à chacun ce dont il a besoin, par son constructeur. | On ne fabrique pas ses outils : l'atelier les fournit. | `GestionnaireRecoltes` reçoit `DepotRecoltes` sans faire `new`. |
| **Bean / `@Service`, `@Repository`, `@Component`** | Objet créé et géré par Spring. | Un employé inscrit au registre du personnel. | Les 13 Gestionnaires sont des beans. |
| **API REST** | Ensemble d'adresses web (URL + verbe HTTP) pour agir sur les données. | Le menu d'un restaurant. | `POST /api/recoltes` = déclarer une récolte. |
| **Verbe HTTP** | GET lire, POST créer ou agir, PUT modifier, DELETE supprimer. | Regarder, commander, changer, annuler. | `DELETE /api/vergers/14`. |
| **JSON** | Format texte des données échangées entre le front et l'API. | Un bon de commande rempli. | `{"vergerId": 10, "type": "NORMALE"}`. |
| **Code de statut HTTP** | Nombre qui résume le résultat : 2xx réussi, 4xx erreur du client. | Le feu vert ou rouge du guichet. | 201 créé, 409 doublon. |
| **`@RestController`, `@PathVariable`, `@RequestBody`** | Classe qui répond en JSON ; valeur lue dans l'adresse ; JSON lu dans le corps de la requête. | Le guichet ; le numéro de table ; le contenu de la commande. | `GET /api/recoltes/{id}`. |
| **`@RestControllerAdvice`** | Classe unique qui transforme toutes les erreurs en réponses propres. | Le service réclamations. | `GestionnaireErreurs`. |
| **Authentification / autorisation** | Prouver qui on est / vérifier ce qu'on a le droit de faire. | La carte d'identité / le badge qui ouvre certaines portes. | Connexion `agri1` / 403 sur `/api/comptes`. |
| **Session + cookie** | Après la connexion, le serveur se souvient de l'utilisateur ; le navigateur présente un cookie `JSESSIONID` à chaque requête. | Le ticket de vestiaire. | Valable 30 minutes sans activité. |
| **BCrypt** | Chiffrement à sens unique : le mot de passe devient une empreinte impossible à inverser, avec un « sel » aléatoire. | Une empreinte digitale. | `olive2026` → `$2a$10$…` (60 caractères). |
| **MockMvc** | Outil de test qui simule des requêtes HTTP sans démarrer de vrai serveur. | Un simulateur de vol. | `ApiTest`. |
| **Postman** | Application pour envoyer des requêtes à une API et vérifier les réponses. | Une télécommande universelle. | Collection de 62 requêtes. |

## 4. Comment ça marche
**Chemin d'une requête** : « l'agriculteur déclare une récolte ».

```mermaid
sequenceDiagram
    participant F as Front (navigateur)
    participant S as Spring Security
    participant C as ControleurRecoltes
    participant U as UtilisateurCourant
    participant G as GestionnaireRecoltes
    participant D as DepotRecoltes
    participant N as GestionnaireNotifications
    F->>S: POST /api/recoltes + cookie JSESSIONID + JSON
    S-->>F: 401 NON_CONNECTE (si pas de session)
    S->>C: requête autorisée
    C->>U: exiger(Agriculteur.class)
    U-->>C: agri1 (sinon 403 ACCES_REFUSE)
    C->>G: declarer(1, DonneesDeclaration)
    G->>G: règles : date non passée, verger à lui, doublon (E2)
    G->>D: enregistrer(recolte)  → statut EN_ATTENTE
    G->>N: notifierProfil(ResponsableCollecte)
    G-->>C: Recolte n°8
    C-->>F: 201 Created + JSON de la récolte
```

**Deux barrières de sécurité**
1. **Spring Security** (le vigile à l'entrée) vérifie qu'on est connecté. Seules trois adresses sont publiques : `GET /api/vergers`, `GET /api/pressoirs` et `POST /api/inscriptions`.
2. **Le contrôleur** (le badge) vérifie le profil : `UtilisateurCourant.exiger(ResponsableCollecte.class)`. Le service vérifie ensuite la propriété, par exemple « cette récolte est-elle à toi ? ».

**Les erreurs deviennent du JSON** (`GestionnaireErreurs`)

| Exception | Code HTTP | `code` | Exemple |
|---|---|---|---|
| `RegleMetierException` | 400 | REGLE_METIER | « Le motif du refus est obligatoire. » |
| JSON incompréhensible | 400 | DONNEES_ILLISIBLES | `"type": "PRESSEE"` |
| `NonConnecteException` | 401 | NON_CONNECTE | pas de session |
| (connexion) | 401 | CONNEXION_REFUSEE | mauvais mot de passe |
| `AccesRefuseException` | 403 | ACCES_REFUSE | agriculteur sur `/api/comptes` |
| `ObjetIntrouvableException` | 404 | INTROUVABLE | « Récolte n°999 introuvable. » |
| `ConflitException` | 409 | CONFLIT (+ `idExistant`) | doublon de récolte, benne déjà reçue |
| `TransitionInterditeException` | 409 | TRANSITION_INTERDITE | démarrer une tournée terminée |
| `ConfirmationRequiseException` | 409 | CONFIRMATION_REQUISE (+ `avertissements`) | pluie annoncée : renvoyer avec `confirmer=true` |

**Erreur ou avertissement ?** Une *erreur* bloque (pas de tracteur, bennes trop petites). Un *avertissement* demande seulement une confirmation : pluie annoncée, maturité insuffisante (A1), ou une panne qui retire une ressource d'une tournée (E2). Le front affichera « Confirmer quand même ? » puis renverra la requête avec `confirmer: true`.

**Connexion** : `POST /api/connexion` (champs `login`, `motDePasse`) → 200 + fiche de l'utilisateur + cookie. `POST /api/deconnexion` → 204.

## 5. Lien avec la conception UML
**Classes de contrôle du rapport → services Java**

| Rapport | Java | Cas d'utilisation |
|---|---|---|
| GestionnaireRecoltes | `collectes.service.GestionnaireRecoltes` | Déclarer une récolte, demander une modification ou une annulation |
| GestionnaireDemandes (planification) | `collectes.service.GestionnaireDemandes` | Traiter les demandes, planifier / modifier / annuler une tournée |
| GestionnaireSuivi | `collectes.service.GestionnaireSuivi` | Suivre la tournée (démarrer, avancement, départ, fin) |
| GestionnaireReceptions | `pressoirs.service.GestionnaireReceptions` | Réceptionner les olives |
| GestionnaireOuvriers | `ressources.service.GestionnaireOuvriers` | Gérer les ouvriers |

**Classes frontière du rapport → contrôleurs REST** (le front de l'étape 5 affichera les écrans)

| Rapport | Contrôleur(s) |
|---|---|
| FormulaireDeclarationRecolte | `ControleurRecoltes` (`POST /api/recoltes`) |
| IHM_Planification | `ControleurDemandes`, `ControleurTournees` |
| FormulaireOuvrier | `ControleurOuvriers` |
| IHM_Reception | `ControleurReceptions` |
| IHM_Suivi | `ControleurSuivi` |

**Paquetages** : chaque paquetage du diagramme (vergers, collectes, signalements, ressources, pressoirs, performances, comptes, notifications, echangesxml) contient maintenant les sous-paquetages `modele`, `depot`, `service` et `api`.

### ⚠ Écarts à reporter dans les diagrammes
**Diagramme de classes / paquetages**
- Nouvelles classes de contrôle : `GestionnaireVergers`, `GestionnaireNotifications`, `GestionnaireAffectations`, `GestionnaireMateriels`, `GestionnairePressoirs`, `GestionnaireSignalements`, `GestionnaireComptes`, `GestionnaireParametres`.
- Nouvelles classes : `SimulateurMeteo` et `PrevisionMeteo` (paquetage echangesxml) ; énumération `DecisionAlerte` {RECOLTE_URGENTE, INTERVENTION, PRECISION, REJET} (signalements).
- Sous-paquetages techniques `depot` (DAO : interface + réalisation en mémoire), `service`, `api`, et `comptes.securite` (`ConfigurationSecurite`, `ServiceAuthentification`), qui réalisent le cas d'utilisation « S'authentifier ».
- `DemandeInscription` : ajout de `motDePasse`, **choisi par l'agriculteur** à l'inscription, stocké chiffré, effacé de la demande après la décision. Pas de mot de passe provisoire.

**Diagrammes d'états / règles**
- Matériel déclaré indisponible pour une période → « En maintenance » (fig. 3.15 : il n'existe pas d'état « Indisponible » pour le matériel).
- Un ouvrier « Indisponible » ne peut pas être affecté à une tournée.
- Suppression d'un matériel seulement depuis « Hors service » (déjà noté en fiche 03).

**Architecture (diagrammes de composants et de déploiement)**
- Port 8081 ; connexion par session et cookie (pas de jeton JWT) ; le front sera servi par Spring Boot à l'étape 5.

**À aligner dans le front à l'étape 5** : suppression de matériel, DISPONIBLE → HORS_SERVICE interdit, ouvrier indisponible non affectable, panne → « En maintenance ». Le formulaire d'inscription garde son champ mot de passe.

## 6. Commandes utilisées
| Commande | Rôle |
|---|---|
| `./mvnw test` | Compiler et lancer les 89 tests. |
| `./mvnw test -Dtest=ApiTest` | Lancer une seule classe de tests. |
| `./mvnw spring-boot:run` (PowerShell : `.\mvnw spring-boot:run`) | Démarrer le serveur sur http://localhost:8081 ; `Ctrl+C` pour l'arrêter. |
| `curl -s http://localhost:8081/api/vergers` | Appeler l'API depuis le terminal. |
| `curl -c cookies.txt -d "login=collecte&motDePasse=olive2026" http://localhost:8081/api/connexion` | Se connecter et garder le cookie dans un fichier. |
| `curl -b cookies.txt http://localhost:8081/api/moi` | Requête avec la session ouverte. |
| `netstat -ano \| findstr :8080` puis `Get-Process -Id <n°>` | Trouver quel programme occupe un port. |
| Postman → Import → Run collection | Jouer les 62 requêtes de `tests/postman/`. |

## 7. Erreurs rencontrées et solutions
| Erreur | Cause | Solution |
|---|---|---|
| `Web server failed to start. Port 8080 was already in use.` | Le programme `TNSLSNR` d'**Oracle Database** écoute déjà sur la porte 8080. Ses réponses étaient des pages HTML « 401 », pas notre JSON. | Notre serveur passe sur le port 8081 (`server.port=8081`). On ne touche pas à Oracle. |
| `Port 8081 was already in use` au redémarrage | L'ancien serveur Java tournait encore. | Arrêter l'ancien processus `java` (ou `Ctrl+C` dans son terminal) avant de relancer. |
| Un même chiffre deux fois dans le JSON (`capaciteDisponible` et `capaciteDisponibleKg`, `id` et `idSuivi`) | Jackson transforme **toute** méthode `get…()` en champ JSON, y compris les méthodes UML qui doublent un attribut. | `@JsonIgnore` sur la méthode en double : elle reste dans le code, mais pas dans le JSON. |
| Test d'inscription : `expected m.trabelsi2 but was m.trabelsi` | C'est le **test** qui était faux : aucun compte n'avait encore le login `m.trabelsi`. | Ajout de ce compte dans le test. Un test peut se tromper aussi : il faut le relire avant de modifier le code. |
| `constructor GestionnaireReceptions cannot be applied to given types` | Un remplacement automatique dans `Montage` avait modifié trois lignes au lieu d'une. | Ne garder le nouvel argument que pour `GestionnaireComptes`. |

## 8. Questions de compréhension
1. **Pourquoi séparer `DepotRecoltes` (interface) et `DepotRecoltesMemoire` ?**
   Les services ne connaissent que l'interface. À l'étape 8, on écrira une réalisation BaseX et aucun service ne changera.
2. **Pourquoi les règles sont-elles dans les Gestionnaires et pas dans les contrôleurs ?**
   Le contrôleur ne fait que traduire HTTP ↔ Java. Les règles sont ainsi au même endroit, testables sans serveur (classe `Montage`) et réutilisables par l'import XML de l'étape 9.
3. **Que se passerait-il si on stockait les mots de passe en clair ?**
   Toute personne qui lit la base, ou une copie de la base, connaîtrait tous les mots de passe, souvent réutilisés ailleurs. Avec BCrypt, elle ne voit que des empreintes impossibles à inverser.
4. **Que se passerait-il si un agriculteur appelait `POST /api/demandes/2/acceptation` ?**
   Spring Security le laisse passer (il est connecté), mais `UtilisateurCourant.exiger(ResponsableCollecte.class)` lève `AccesRefuseException`. `GestionnaireErreurs` renvoie alors 403 ACCES_REFUSE.
5. **Pourquoi un 409 CONFIRMATION_REQUISE plutôt qu'un 400 quand il pleut ?**
   Ce n'est pas interdit, c'est risqué. Le responsable peut maintenir la tournée en renvoyant la même requête avec `confirmer: true` (alternative A1 de la fiche « Planifier une tournée »).

**Exercice** : la distance maximale entre l'agriculteur et son verger pour signaler une alerte est de 3 km (`RAYON_VERGER_KM` dans `GestionnaireSignalements`).
- Passe-la à **2 km**.
- Ajoute un test dans `ReceptionsEtAlertesTest` : une position à environ 2,5 km du verger est refusée. Un indice : 0,0225° de latitude ≈ 2,5 km.
- Lance `./mvnw test` : 90 tests réussis.

## 9. Pour le rapport et la soutenance
**Texte proposé** :
> « Le serveur suit une architecture MVC en couches. Les contrôleurs REST (classes frontière) reçoivent les requêtes JSON et délèguent aux Gestionnaires (classes de contrôle), qui appliquent les règles des fiches de cas d'utilisation : erreurs E1/E2, alternatives A1/A2, notifications. Les Gestionnaires s'appuient sur des dépôts (DAO) définis par des interfaces, réalisés en mémoire puis dans BaseX. Toutes les erreurs sont renvoyées dans un format JSON unique avec un code HTTP adapté. La sécurité repose sur Spring Security : connexion par session (cookie HttpOnly, SameSite=Strict), mots de passe chiffrés avec BCrypt, et droits vérifiés par profil. 89 tests JUnit et une collection Postman de 62 requêtes (122 vérifications) valident le fonctionnement. »

**Captures à prendre** :
1. L'arborescence d'un paquetage dans VS Code (`collectes/` avec `modele`, `depot`, `service`, `api`).
2. `GestionnaireRecoltes.declarer` à côté de la fiche de cas d'utilisation « Déclarer une récolte ».
3. Le terminal après `./mvnw test` : `Tests run: 89, Failures: 0` et `BUILD SUCCESS`.
4. Postman : la réponse 409 CONFLIT avec `idExistant`, puis l'écran « Run results » tout en vert.
5. Postman, onglet Cookies : `JSESSIONID` avec `HttpOnly` et `SameSite=Strict`.
6. Le navigateur sur http://localhost:8081/api/vergers (le JSON de la carte).
