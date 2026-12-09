# Fiche 05 — Relier le front-end et le back-end

## 1. Objectif de l'étape
À l'étape 2, les six espaces fonctionnaient déjà, mais avec un **faux serveur** caché dans le navigateur : `magasin.js` (les données dans le localStorage), `donnees-factices.js` (les données de départ) et `regles-metier.js` (les règles en JavaScript).

À l'étape 4, nous avons construit le **vrai serveur** Java (règles, API REST, sécurité), testé seulement avec Postman.

L'étape 5 **branche les écrans sur le vrai serveur** : chaque écran demande ses données à l'API et lui envoie chaque action. Le serveur décide (règles, droits, notifications) et l'écran affiche sa réponse. À la fin de l'étape, les trois fichiers du faux serveur sont **supprimés**.

> Analogie : un **décor de cinéma**. À l'étape 2, la boulangerie avait une belle façade, mais derrière la porte il n'y avait que des planches. Aux étapes 3-4, on a construit la vraie boulangerie derrière. À l'étape 5, on a ouvert la porte. Les écrans restent les mêmes ; ce qui change, c'est **d'où viennent les données et qui décide**.

## 2. Ce que nous avons construit
| Élément | Rôle |
|---|---|
| `application.properties` | `spring.web.resources.static-locations=file:../frontend/` : Spring Boot **sert aussi les pages** du front, donc tout passe par http://localhost:8081 (plus Live Server). |
| `frontend/js/api.js` (nouveau) | **Seul** endroit qui parle au serveur : `Api.lire / envoyer / modifier / supprimer`, erreurs `ErreurApi` (code, message, idExistant, avertissements), `Api.avecConfirmation` pour les 409 CONFIRMATION_REQUISE. |
| `session.js`, `connexion.js` | Connexion par `POST /api/connexion` (cookie de session) ; « qui suis-je ? » par `GET /api/moi`. Plus rien dans le sessionStorage. |
| `espace.js` | Vues `async` (on attend la réponse du serveur) ; notifications lues sur le serveur toutes les 30 s ; `chargerNoms()` lit l'annuaire et les vergers pour afficher des noms au lieu de numéros ; `tenter()` affiche le message du serveur quand il refuse une action. |
| `agriculteur.js` (5b) | Vergers, déclarations, alertes, demandes de modification, mes tournées : API `/api/vergers/mes`, `/api/recoltes`, `/api/alertes`, `/api/tournees/mes`. |
| `collecte.js` | Demandes, modifications, alertes, **planification** (vérifications faites par le serveur : `POST /api/tournees/verification`), tournées, carte. |
| `chef-equipe.js`, `pressoir.js`, `logistique.js`, `admin.js` | Mêmes écrans, branchés sur `/api/suivi`, `/api/receptions`, `/api/ouvriers`, `/api/materiels`, `/api/ressources`, `/api/comptes`, `/api/inscriptions`, `/api/parametres`. |
| `indicateurs.js` | Le tableau de bord dessine les chiffres **calculés par le serveur** (`GET /api/indicateurs`). |
| ⚠ 3 nouvelles adresses | `GET /api/annuaire` (noms du personnel), `GET /api/ressources/calendrier` (calendrier de la logistique en une requête), `GET /api/indicateurs` (nouvelle classe `GestionnaireIndicateurs`). |
| ⚠ Faille corrigée (5b) | `exigerPersonnel()` : tournées, réceptions, ressources sont interdites à l'agriculteur (403). Nouvelle adresse `GET /api/tournees/mes` : il ne voit que **ses** récoltes. |
| Inscription (A1/E2) | Demande déjà en attente → 409 avec sa date ; e-mail ou CIN déjà liés à un compte → 409. |
| Supprimés | `magasin.js`, `donnees-factices.js`, `regles-metier.js` (ils restent visibles dans l'historique Git, commit de l'étape 2). |
| Tests | 92 tests JUnit ; collection Postman de 70 requêtes (140 vérifications) ; liste de tests navigateur `tests/navigateur/etape-05.md`. |

## 3. Définitions
| Terme | Définition | Analogie | Exemple OliveConnect |
|---|---|---|---|
| **Front-end / back-end** | Ce que l'utilisateur voit (pages, boutons) / ce qui travaille derrière (données, règles, sécurité). | La salle du restaurant / la cuisine. | `collecte.js` / `GestionnaireDemandes`. |
| **Intégration** | Brancher deux parties construites séparément pour qu'elles fonctionnent ensemble. | Brancher la façade sur la vraie boulangerie. | Chaque bouton appelle une adresse de l'API. |
| **`fetch`** | Fonction du navigateur qui envoie une requête HTTP et reçoit la réponse. | Envoyer un coursier au guichet. | `Api.lire("/api/demandes")` utilise `fetch`. |
| **Asynchrone, `async` / `await`** | La réponse du serveur n'arrive pas tout de suite ; `await` attend sans bloquer la page. | Commander au restaurant puis attendre son plat sans geler la salle. | `const demandes = await Api.lire("/api/demandes")`. |
| **Promesse, `Promise.all`** | Une promesse = « la réponse arrivera plus tard ». `Promise.all` lance plusieurs requêtes **en même temps**. | Envoyer trois coursiers à la fois plutôt qu'un par un. | L'accueil du responsable lit demandes, alertes et tournées en parallèle. |
| **Serveur de fichiers statiques** | Le serveur renvoie aussi les fichiers HTML, CSS et JS tels quels. | La boulangerie a aussi une vitrine. | http://localhost:8081/collecte.html. |
| **Même origine** | Les pages et l'API viennent de la même adresse (http://localhost:8081) ; le navigateur envoie alors le cookie de session sans configuration spéciale. | Un seul guichet pour tout. | Plus besoin de Live Server (port 5500). |
| **Validation à deux niveaux** | Le formulaire vérifie pour **aider** l'utilisateur ; le serveur vérifie pour **protéger** les données. | Le vendeur conseille ; la caisse contrôle quand même. | 99999 kg : refusé par le formulaire ET par `GestionnaireSuivi`. |
| **Annuaire** | Liste réduite des personnes : id, prénom, nom, profil (sans e-mail ni mot de passe). | L'organigramme affiché dans le hall. | « Chef d'équipe : Hedi Jemli ». |
| **204 No Content** | Réponse « réussi, rien à renvoyer » (suppression). | Le guichetier fait oui de la tête. | `DELETE /api/indisponibilites/3`. |
| **Onglet Réseau (F12)** | Montre chaque requête envoyée par la page, son code et sa réponse. | La caméra du couloir entre la salle et la cuisine. | `POST tournees/verification → 200`. |

## 4. Comment ça marche
**Exemple : le responsable de collecte accepte une demande.**

```mermaid
sequenceDiagram
    participant E as Écran (collecte.js)
    participant A as api.js
    participant C as ControleurDemandes
    participant G as GestionnaireDemandes
    participant N as GestionnaireNotifications
    E->>A: clic « Accepter » → Api.envoyer("/api/demandes/2/acceptation")
    A->>C: POST /api/demandes/2/acceptation (cookie JSESSIONID)
    C->>C: courant.exiger(ResponsableCollecte) sinon 403
    C->>G: accepter(2)
    G->>G: la récolte est-elle encore EN_ATTENTE ? EN_ATTENTE → VALIDEE (diagramme 3.11)
    G->>N: notifier l'agriculteur
    G-->>C: Recolte (statut VALIDEE)
    C-->>A: 200 + JSON
    A-->>E: objet JavaScript
    E->>E: message « Demande acceptée » puis Espace.rafraichir() (relit la liste)
```

Si le serveur refuse, par exemple parce que l'agriculteur a annulé la demande entre-temps :
`400 REGLE_METIER` (« Demande déjà traitée… ») → `api.js` lève une `ErreurApi` → `tenter()` affiche le **message du serveur** dans une bulle rouge.

**Avant / après :**
```
Étape 2 :  écran ──► magasin.js (localStorage du navigateur) + regles-metier.js
Étape 5 :  écran ──► api.js ──HTTP/JSON──► Spring Boot ──► Gestionnaires ──► dépôts (mémoire ; BaseX à l'étape 8)
```

**Planification d'une tournée (la plus riche) :**
1. À chaque case cochée, l'écran envoie ce qui est coché à `POST /api/tournees/verification`. Le serveur répond avec : le total, la maturité, la météo, la date proposée, les ressources, la capacité du pressoir, les erreurs et les avertissements.
2. Les ressources libres à la date viennent de `GET /api/tournees/ressources?date=…`. Chaque ressource non libre est grisée avec **sa raison**.
3. « Confirmer » envoie `POST /api/tournees` :
   - erreur bloquante → 400 avec la liste ;
   - avertissement (pluie, maturité) → 409 CONFIRMATION_REQUISE, la fenêtre « Conditions défavorables » s'ouvre, puis la requête est renvoyée avec `confirmer: true`.

## 5. Lien avec la conception UML
**Classes frontière du rapport → écrans → API**

| Classe frontière | Écran (fichier) | Contrôleur REST |
|---|---|---|
| FormulaireDeclarationRecolte | agriculteur.js, vue « Déclarer » | `ControleurRecoltes` |
| IHM_Planification | collecte.js, vues « Demandes », « Planifier », « Tournées » | `ControleurDemandes`, `ControleurTournees` |
| IHM_Suivi | chef-equipe.js | `ControleurSuivi` |
| IHM_Reception | pressoir.js | `ControleurReceptions` |
| FormulaireOuvrier | logistique.js, vue « Ouvriers » | `ControleurOuvriers` |

Le chemin « classe frontière → classe de contrôle → entité » des diagrammes de séquence est maintenant **réel** : écran → API → Gestionnaire → dépôt.

### ⚠ Écarts à reporter dans les diagrammes
**Diagramme de classes / paquetages**
- Paquetage performances : nouvelle classe de contrôle `GestionnaireIndicateurs`, la donnée `Indicateurs` et le contrôleur `ControleurIndicateurs`. Le tableau de bord est calculé sur le serveur.
- Paquetage comptes : `GET /api/annuaire` (record `Personne` : id, prénom, nom, profil, actif), réservé au personnel.
- Paquetage ressources : `GET /api/ressources/calendrier` (record `Calendrier`) et `GestionnaireAffectations.toutesLesAffectations()` / `toutesLesIndisponibilites()`.
- Paquetage collectes : `GET /api/tournees/mes` (record `TourneeAgriculteur`).

**Règles et sécurité**
- Un agriculteur ne peut lire ni les tournées, ni les réceptions, ni les ressources (`exigerPersonnel`, 403).
- Inscription (fiche 2.4.1) : A1 « demande déjà en attente » et E2 « e-mail ou CIN déjà liés à un compte » sont réalisés. Il n'y a **pas** de « Mot de passe oublié », puisqu'aucun e-mail n'est envoyé (décision 8) ; le message renvoie vers l'administrateur.
- Validation d'une inscription : pas de mot de passe provisoire (l'agriculteur a choisi le sien).

**Matériel (fig. 3.15)**
- Le champ « État » du formulaire est remplacé par les boutons des transitions : Panne → En maintenance → Réparé (Disponible) ou Irréparable (Hors service).
- Le bouton de suppression n'apparaît qu'en « Hors service ».
- La suppression d'un approvisionnement n'est plus proposée : elle suivrait la même règle.

**Architecture (composants, déploiement)**
- Le front est servi par Spring Boot (un seul serveur, un seul port : 8081).
- `api.js` est le composant client de l'API.
- Le localStorage ne sert plus qu'à retenir que la visite guidée a été vue.

## 6. Commandes utilisées
| Commande | Rôle |
|---|---|
| `.\mvnw spring-boot:run` (dans `backend/`) | Démarrer le serveur : API **et** pages sur http://localhost:8081. |
| `Ctrl+C` dans le terminal du serveur | L'arrêter. Il faut le redémarrer pour voir un changement **Java** ; un changement HTML/JS/CSS se voit avec F5. |
| `.\mvnw test` | Lancer les 92 tests JUnit. |
| F12 → Réseau → Fetch/XHR | Voir les requêtes envoyées par l'écran. |
| F12 → Application → Local Storage | Vérifier que plus aucune donnée métier n'est gardée dans le navigateur. |
| Postman → Import → Run collection | Jouer les 70 requêtes (redémarrer le serveur avant). |
| `git status` / `git add` / `git commit` / `git push` | Publier l'étape (tu les tapes toi-même). Les 3 fichiers supprimés apparaissent comme `deleted:`. |

## 7. Erreurs rencontrées et solutions
| Erreur | Cause | Solution |
|---|---|---|
| `ERR_CONNECTION_REFUSED` sur http://localhost:8081 | Le serveur n'était pas démarré. | `.\mvnw spring-boot:run` dans `backend/`, puis attendre `Started…`. |
| Les nouveautés n'apparaissent pas | L'ancien serveur tournait encore avec l'ancien code Java. | `Ctrl+C`, puis relancer. |
| La pastille de la cloche affichait « 0 » | La règle CSS `display: grid` était plus forte que l'attribut `hidden`. | Ajout de la règle `.pastille-compteur[hidden] { display: none; }`. |
| Le mot de passe pouvait apparaître dans l'adresse | Un clic très rapide envoyait le formulaire « à l'ancienne » (GET) avant que le JavaScript soit prêt. | `method="post"` sur le formulaire, et le gestionnaire branché en premier. |
| Un agriculteur pouvait lire `/api/tournees/1` (données des autres) | L'étape 4 vérifiait seulement « connecté ». | `exigerPersonnel()` (403) et une adresse dédiée `GET /api/tournees/mes`. |
| Page lente à s'afficher | Les bibliothèques (Leaflet, Lucide, Chart.js) viennent d'internet (unpkg était lent). | Proposition de les copier dans `frontend/vendor/` **refusée**. Il faudra vérifier la connexion le jour de la soutenance. |
| Une suppression réussie était annoncée comme un échec | `DELETE` répond 204 **sans contenu**, donc `null`, que le code prenait pour « échec ». | `.then(() => true)` après la suppression. |
| Le nom du chef d'équipe s'affichait « — » | Le serveur envoie des **numéros** (`chefEquipeId: 4`), et l'écran ne pouvait plus chercher dans le magasin. | Nouvelle adresse `GET /api/annuaire` et fonction `chargerNoms()`. |

## 8. Questions de compréhension
1. **Pourquoi les écrans sont-ils presque identiques à ceux de l'étape 2 ?**
   Parce que l'étape 2 était une maquette **fonctionnelle**. L'étape 5 change ce qui est invisible : les données sont centralisées sur le serveur, les règles sont appliquées par Java, les mots de passe sont chiffrés, et deux personnes sur deux appareils voient les mêmes données.
2. **Pourquoi garder des contrôles dans les formulaires si le serveur contrôle tout ?**
   Pour le confort : l'erreur s'affiche tout de suite sous le champ, sans aller-retour. La sécurité, elle, vient seulement du serveur, car un utilisateur peut modifier le JavaScript de sa page (F12).
3. **Que se passerait-il si on supprimait `exigerPersonnel()` de `ControleurTournees` ?**
   Un agriculteur connecté pourrait taper `/api/tournees/1` et voir les récoltes, les quantités et les vergers des autres agriculteurs. Cela viole la règle de l'énoncé (« chacun ne voit que ses données »). Masquer le menu ne suffit pas : l'adresse reste joignable.
4. **Que se passerait-il si le serveur s'arrêtait pendant que tu utilises l'application ?**
   `fetch` échoue, `api.js` crée une erreur `SERVEUR_INJOIGNABLE`, et l'écran affiche « Le serveur ne répond pas. Vérifiez qu'il est démarré ». Aucune donnée n'est perdue. Les données faites avant l'arrêt, en revanche, disparaissent au redémarrage, tant qu'on n'a pas BaseX (étape 8).
5. **Pourquoi `Promise.all` dans l'accueil du responsable de collecte ?**
   Les quatre lectures (demandes, modifications, alertes, tournées) partent en même temps. L'attente totale est celle de la plus lente, pas la somme des quatre.

**Exercice** : dans `collecte.js`, l'accueil affiche 4 tuiles. Ajoute une 5ᵉ tuile « Tournées en cours ».
- Indice : la liste `tournees` (`GET /api/tournees?vue=avenir`) est déjà lue ; il suffit de compter `t.statut === "EN_COURS"`.
- Vérifie avec F5 : la tuile affiche 1 sur les données de démonstration.

## 9. Pour le rapport et la soutenance
**Texte proposé** :
> « L'intégration relie l'interface (HTML, CSS, JavaScript) au serveur Spring Boot par une API REST en JSON. Un module unique, api.js, centralise les appels et le traitement des erreurs. Chaque écran correspond à une classe frontière de la conception et appelle le contrôleur REST du même cas d'utilisation, qui délègue à la classe de contrôle. Les règles métier, les droits et les notifications sont appliqués uniquement par le serveur ; le navigateur ne conserve plus aucune donnée métier. Le front est servi par le même serveur (même origine), ce qui permet une session par cookie HttpOnly. Trois adresses ont été ajoutées pour l'affichage (annuaire, calendrier des ressources, indicateurs). Le fonctionnement est validé par 92 tests JUnit, 140 vérifications Postman et des tests navigateur sur les six profils. »

**Phrase pour le jury** : « L'interface ne change pas entre les étapes 2 et 5, et c'est voulu. La maquette simulait le serveur dans le navigateur ; maintenant, les données sont partagées par tous les acteurs, sécurisées et contrôlées par le serveur. »

**Captures à prendre** :
1. L'onglet **Réseau** pendant une planification : `POST tournees/verification`, puis `POST tournees` 201.
2. Deux navigateurs côte à côte : agri1 déclare, collecte voit la demande après F5.
3. `http://localhost:8081/api/tournees/1` en agri1 → `403 ACCES_REFUSE`.
4. F12 → Application → Local Storage presque vide, à comparer avec une capture de l'étape 2 si tu en as une.
5. La fenêtre « Conditions défavorables » (409 CONFIRMATION_REQUISE).
6. Le bon de réception, et le tableau de bord.
7. Le terminal : `Tests run: 92, Failures: 0`, et Postman « Run results » tout vert.
