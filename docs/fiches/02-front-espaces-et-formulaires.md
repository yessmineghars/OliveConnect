# Fiche 02 — Front-end : espaces des profils et formulaires

## 1. Objectif de l'étape
Construire la partie **privée** d'OliveConnect : une page de connexion et un **espace par profil** (Agriculteur, Responsable de collecte, Chef d'équipe, Responsable logistique, Responsable du pressoir, Administrateur). Chaque espace propose les écrans de ses cas d'utilisation, avec des formulaires validés, une aide contextuelle et une visite guidée. Les espaces de la coopérative forment l'**intranet** ; l'accueil public et l'inscription forment la partie Internet.

Les données sont encore **fictives**, rangées dans le navigateur (le « magasin »). À l'étape 4, les règles seront réécrites en Java sur le serveur ; à l'étape 5, le magasin sera remplacé par des appels à l'API REST.

## 2. Ce que nous avons construit
| Fichier | Rôle |
|---|---|
| `frontend/connexion.html` + `js/connexion.js` | Page de connexion (classe frontière `FormulaireConnexion`), comptes de démonstration, bouton de remise à zéro des données. |
| `frontend/js/session.js` | Session : connexion, déconnexion, et « vigile » `exigerProfil()` qui renvoie chacun vers son espace. |
| `frontend/js/donnees-factices.js` | Données de démonstration de toutes les classes (utilisateurs, vergers, récoltes, tournées, ressources…). |
| `frontend/js/magasin.js` | Le « magasin » : lire, trouver, ajouter, modifier, supprimer dans le `localStorage` ; envoyer une notification. |
| `frontend/js/referentiels.js` | Toutes les énumérations (libellés et badges), les profils, les **transitions autorisées** des diagrammes d'états, variétés, créneaux. |
| `frontend/js/regles-metier.js` | Règles métier partagées (futures **classes de contrôle**) : changements de statut contrôlés, disponibilité des ressources, capacité du pressoir, météo simulée, démarrage et fin de tournée. |
| `frontend/js/espace.js` | Cadre commun des espaces : menu par profil, routage `#vue`, cloche des notifications, aide « ? », visite guidée, fenêtres (confirmation, formulaire, information). |
| `frontend/js/visite.js` | Visite guidée au premier accès (relançable depuis l'aide). |
| `frontend/js/carte.js` | Carte Leaflet réutilisable + sélecteur de position (GPS ou clic) + calcul de distance. |
| `frontend/js/agriculteur.js` | Espace Agriculteur : vergers, déclarer une récolte, signaler une alerte (avec photo), mes récoltes (demandes de modification / annulation), mes alertes, mes tournées. |
| `frontend/js/collecte.js` | Espace Responsable de collecte : demandes, alertes, planification, tournées, carte. |
| `frontend/js/indicateurs.js` | Tableau de bord (collecte et administrateur) : rendement, délai, remplissage des bennes, 3 graphiques Chart.js 4.6.3. |
| `frontend/js/chef-equipe.js` | Espace Chef d'équipe : démarrer, avancement par verger, départ vers le pressoir, fin de tournée. |
| `frontend/js/logistique.js` | Espace Responsable logistique : ouvriers, matériels, indisponibilités, approvisionnements, calendrier. |
| `frontend/js/pressoir.js` | Espace Responsable du pressoir : réceptions des bennes, capacité, bon de réception. |
| `frontend/js/admin.js` | Espace Administrateur : comptes, inscriptions, journal, référentiels (pressoirs, variétés, seuils). |
| `frontend/agriculteur.html`, `collecte.html`, `chef-equipe.html`, `logistique.html`, `pressoir.html`, `admin.html` | Pages des espaces, presque vides : `espace.js` construit tout. |
| `frontend/css/espace.css` | Mise en page des espaces : menu latéral, barre du haut, tuiles, tableaux, onglets, fenêtres, visite guidée, impression. |

### Tableau écran ↔ classe frontière (à mettre dans le rapport)
| Écran (fichier `#vue`) | Profil | Cas d'utilisation (fiche) | Classe frontière |
|---|---|---|---|
| `index.html` | Visiteur | Consulter les informations publiques (2.4.2) | PageAccueilPublique ⚠ |
| `inscription.html` | Visiteur | Demander une inscription (2.4.1) | FormulaireInscription ⚠ |
| `connexion.html` | Tous | S'authentifier (DS1) | FormulaireConnexion ⚠ |
| `agriculteur.html#vergers` | Agriculteur | Gérer ses vergers (2.4.3) | FormulaireVerger ⚠ |
| `agriculteur.html#declarer` | Agriculteur | Déclarer une récolte (2.4.4) | **FormulaireDeclarationRecolte** |
| `agriculteur.html#signaler` / `#alertes` | Agriculteur | Signaler une alerte (2.4.5) | FormulaireSignalement ⚠ |
| `agriculteur.html#recoltes` | Agriculteur | Consulter les informations d'une récolte (2.4.6) | IHM_Recoltes ⚠ |
| `agriculteur.html#tournees` | Agriculteur | Suivre une tournée (2.4.7) | **IHM_Suivi** |
| `collecte.html#demandes` | Responsable de collecte | Gérer les demandes de récolte (2.4.8) | IHM_Demandes ⚠ |
| `collecte.html#planifier` | Responsable de collecte | Planifier une tournée (2.4.10, 2.4.11) | **IHM_Planification** |
| `collecte.html#tournees` | Responsable de collecte | Gérer les récoltes (2.4.9) | **IHM_Planification** |
| `collecte.html#alertes` | Responsable de collecte | Traiter une alerte (2.4.12) | IHM_Alertes ⚠ |
| `collecte.html#indicateurs`, `admin.html#indicateurs` | Collecte, Administrateur | Suivre les performances (énoncé) | IHM_TableauDeBord ⚠ |
| `chef-equipe.html#tournees` | Chef d'équipe | Mettre à jour l'avancement (2.4.13) | **IHM_Suivi** |
| `logistique.html#ouvriers` | Responsable logistique | Gérer les ressources — ouvriers (2.4.14) | **FormulaireOuvrier** |
| `logistique.html#materiels`, `#approvisionnements`, `#calendrier` | Responsable logistique | Gérer les ressources — matériels, calendrier (2.4.14) | FormulaireMateriel ⚠, IHM_Calendrier ⚠ |
| `pressoir.html#receptions` | Responsable du pressoir | Enregistrer une réception d'olives (2.4.15) | **IHM_Reception** |
| `admin.html#utilisateurs`, `#inscriptions` | Administrateur | Gérer les utilisateurs (2.4.16) | IHM_Utilisateurs ⚠ |
| `admin.html#referentiels` | Administrateur | (référentiels : pressoirs, variétés, seuils) | IHM_Referentiels ⚠ |
| `#notifications` (tous) | Tous | Recevoir les notifications | IHM_Notifications ⚠ |

En **gras** : les classes frontière déjà présentes dans le rapport. ⚠ : à ajouter (les noms sont des propositions ; tu peux les changer, du moment que le rapport et le tableau concordent).

## 3. Définitions
| Notion | Définition simple | Analogie | Exemple OliveConnect |
|---|---|---|---|
| **Authentification** | Vérifier qui est l'utilisateur (identifiant + mot de passe). | Montrer sa carte d'identité à l'entrée. | `Session.connecter("agri1", "olive2026")` |
| **Autorisation (droits par profil)** | Vérifier ce que l'utilisateur a le droit de faire. | Le badge qui n'ouvre que certaines portes. | Un agriculteur qui tape `admin.html` est renvoyé vers son espace (`exigerProfil`). |
| **localStorage / sessionStorage** | Petites mémoires du navigateur. La première reste après fermeture ; la seconde s'efface quand on ferme l'onglet. | Un tiroir (garde tout) et un post-it (jeté le soir). | Données dans `localStorage` (« magasin »), session dans `sessionStorage`. |
| **JSON** | Format texte pour écrire des objets : `{ "nom": "Verger Agareb 1" }`. | Une fiche de renseignements normalisée. | Le magasin range les données en JSON. |
| **Routage par hash** | La partie de l'adresse après `#` choisit l'écran à afficher, sans recharger la page. | Changer de chaîne sans changer de télévision. | `agriculteur.html#vergers` |
| **Diagramme d'états-transitions (dans le code)** | Pour chaque statut, la liste des statuts suivants autorisés ; tout le reste est refusé. | Un plan de métro : on ne passe que d'une station à une station voisine. | `TRANSITIONS_RECOLTE.EN_ATTENTE = ["VALIDEE", "REFUSEE", "ANNULEE"]` |
| **Classe de contrôle** | La partie qui applique les règles métier, entre l'écran et les données. | Le chef de cuisine : il reçoit la commande de la salle et décide comment la préparer. | `regles-metier.js` (futur `GestionnaireSuivi` en Java). |
| **Promesse / async-await** | Une promesse est une réponse « à venir » ; `await` attend cette réponse avant de continuer. | Un ticket de pressing : on revient chercher le vêtement quand il est prêt. | `const ok = await demanderConfirmation(…)` |
| **Géolocalisation** | Le navigateur demande au téléphone sa position GPS (avec l'accord de l'utilisateur). | Demander « où es-tu ? » à son téléphone. | Bouton « Utiliser ma position » de l'alerte. |
| **Canvas** | Une zone de dessin en JavaScript. | Une feuille de papier sur laquelle on redessine. | `reduireImage()` redessine la photo en 800 px. |
| **Data URL (base64)** | Une image écrite sous forme de texte, rangeable comme du texte. | Une photo décrite pixel par pixel dans une lettre. | `signalement.photo = "data:image/jpeg;base64,…"` |
| **Indicateur (KPI)** | Un chiffre clé qui mesure la performance. | Le compteur de vitesse d'une voiture. | Rendement en kg/ha, délai, taux de remplissage. |
| **Notification** | Un message enregistré pour un utilisateur, affiché par la cloche. | Un mot dans le casier de quelqu'un. | « Votre demande de récolte a été acceptée. » |

## 4. Comment ça marche
**Le parcours d'une récolte, d'un espace à l'autre :**

```mermaid
sequenceDiagram
    actor A as Agriculteur
    actor C as Resp. collecte
    actor E as Chef d'équipe
    actor P as Resp. pressoir
    participant M as Magasin (données)
    A->>M: déclare une récolte (EN_ATTENTE) + notification
    C->>M: accepte (VALIDEE) + notification à l'agriculteur
    C->>M: planifie une tournée (PLANIFIEE), réserve les ressources
    E->>M: démarre (tournée et récolte EN_COURS)
    E->>M: saisit l'avancement (quantités, verger récolté)
    E->>M: départ vers le pressoir (étape) + notification au pressoir
    P->>M: réceptionne les bennes (poids, qualité)
    M-->>M: toutes les bennes reçues → tournée TERMINEE, récolte RECOLTEE, ressources libérées
    M-->>A: notifications à chaque étape (« Mes tournées » se met à jour seul)
```

**Ce qui se passe quand on ouvre `collecte.html#planifier` :**
1. `Espace.demarrer("ResponsableCollecte")` appelle `Session.exigerProfil` : pas connecté → connexion ; mauvais profil → son propre espace.
2. Le menu est construit à partir de `MENUS.ResponsableCollecte`.
3. `afficherVue()` lit `#planifier` et appelle `vues.planifier.afficher(…)`.
4. À chaque changement (récoltes cochées, date, pressoir), l'écran relance `verifierPlanification()` : maturité, météo, capacité.
5. À la confirmation, `enregistrerTournee()` utilise `changerStatutRecolte()`, qui **refuse toute transition absente du diagramme**.

## 5. Lien avec la conception UML
- **Cas d'utilisation couverts** : 2.4.1 à 2.4.16 (tous les cas de l'analyse), avec leurs scénarios alternatifs et d'exception (voir les commentaires `A1`, `E1`… dans le code).
- **Diagrammes d'états-transitions** appliqués : Récolte (3.11), Tournée (3.12), Affectation (3.13), Ressource (3.14, 3.15), Signalement (à ajouter) — dans `referentiels.js` et `regles-metier.js`.
- **Classes de contrôle** : `regles-metier.js` préfigure GestionnaireRecoltes, GestionnaireDemandes, GestionnaireSuivi, GestionnaireReceptions, GestionnaireOuvriers.
- **⚠ Écarts à reporter dans le rapport** :
  1. Classes frontière à ajouter (tableau de la rubrique 2).
  2. `Verger` : `nombreArbres`, `dateMiseAJour`.
  3. `Recolte` : `motifRefus`, `dateDecision`, `nbBennes`, `motifNonRecolte`, `dateMiseAJour` ; valeur `ANNULEE` ; transitions **EN_COURS → VALIDEE** (verger non récolté, à replanifier).
  4. `Signalement` : `gravite`, `photo`, `responsableId` (association avec ResponsableCollecte), `decision`, `dateTraitement` ; énumération `StatutSignalement` et son diagramme d'états.
  5. `Tournee` : `etapeCourante` ; `SuiviTournee` : `etape`. « Supprimer une tournée » = passage au statut `ANNULEE` (fiche 2.4.9 à corriger) ; « Réceptionnée » = `TERMINEE` (fiche 2.4.15 à corriger).
  6. `ReceptionOlives` : `etatSanitaire`, `tauxImpuretes`, `conforme`, `commentaire`.
  7. `Ressource` : `dateMiseAJour`.
  8. Nouvelles classes : `DemandeModification` (type MODIFICATION / ANNULATION, motif, nouvelles valeurs, statut), `DemandeInscription`, `JournalComptes`, `Parametres` (seuils, variétés).
  9. Notifications : dans l'application uniquement (pas d'e-mail ni de SMS réel) — décision 8 confirmée le 09/12/2026.

## 6. Commandes utilisées
| Commande / action | À quoi elle sert |
|---|---|
| Live Server sur `frontend/connexion.html` | Ouvrir l'application en http (`http://127.0.0.1:5500/frontend/connexion.html`). |
| `node --check frontend/js/*.js` | Vérifier la syntaxe de chaque fichier JavaScript. |
| `npm view chart.js version` | Connaître la dernière version publiée de Chart.js (4.6.3). |
| F12 → onglet **Application** → Local Storage | Voir les données du magasin (`oliveconnect-donnees-v3`) et la session. |
| F12 → onglet **Console** | Lire les erreurs JavaScript éventuelles. |
| Bouton « Réinitialiser les données de démonstration » (page de connexion) | Revenir aux données de départ. |
| Navigateur sans fenêtre (`msedge --headless --dump-dom`) | Tests automatiques des scénarios de chaque profil (lancés par Claude). |

## 7. Erreurs rencontrées et solutions
| Problème | Cause | Solution |
|---|---|---|
| Visite guidée bloquée à l'étape 5/6 (bulle invisible). | La visite donnait `position: relative` au bouton « ? », qui est `position: fixed` : il sortait de l'écran. | `position: relative` seulement pour les éléments non positionnés (classe `visite-statique`). |
| La fenêtre « Confirmer / Annuler » ne répondait jamais (test automatique). | Elle attendait l'événement `close`, qui n'arrivait pas. | Elle répond directement au clic ; Échap = Annuler. |
| Un formulaire qui demande une confirmation se fermait mal. | `ouvrirFormulaire` ne savait pas attendre une promesse. | `await siValide(…)` dans `ouvrirFormulaire`. |
| Le résumé de l'accueil de chaque espace était effacé. | Les vues communes écrasaient ce que l'espace avait enregistré. | Fusion : les vues communes gardent les ajouts de l'espace. |
| Graphique « Récoltes par statut » avec des décimales (1,5 récolte). | Axe automatique de Chart.js. | `ticks: { precision: 0 }` et barres horizontales. |
| Deux couleurs (olive + doré) refusées pour un graphique à deux séries. | Validateur de palette : olive trop « gris », doré peu contrasté sur blanc. | Graphiques à une seule série + tableau « Voir les données ». |
| Anciennes données incompatibles après l'ajout de champs. | Le magasin gardait l'ancienne version. | Clé versionnée : `oliveconnect-donnees-v3`. |

## 8. Questions de compréhension
1. Un agriculteur connecté tape `admin.html` dans la barre d'adresse. Que se passe-t-il, et pourquoi n'est-ce pas suffisant pour la sécurité ?
   <details><summary>Réponse</summary>`Session.exigerProfil("Administrateur")` voit que son profil est « Agriculteur » et le renvoie vers `agriculteur.html`. Mais tout se passe dans le navigateur : quelqu'un d'habile peut modifier le `sessionStorage`. La vraie sécurité sera sur le serveur (Spring Security, étape 4), qui refusera les requêtes non autorisées.</details>
2. Que se passerait-il si on supprimait `"ANNULEE"` de `TRANSITIONS_RECOLTE.PLANIFIEE` ?
   <details><summary>Réponse</summary>`changerStatutRecolte(id, "ANNULEE")` lancerait l'erreur « Transition interdite » : le responsable de collecte ne pourrait plus accepter la demande d'annulation d'une récolte déjà planifiée. Le code applique exactement le diagramme d'états : changer le diagramme, c'est changer le comportement.</details>
3. Pourquoi le planificateur ne propose-t-il pas Tracteur T3, ni Rim Zouari le 10/12 ?
   <details><summary>Réponse</summary>`raisonIndisponibilite()` vérifie trois choses : le statut (T3 est « En maintenance »), les périodes d'indisponibilité (Rim est absente du 07 au 11/12) et les affectations déjà prises ce jour-là. La raison est affichée sous la case grisée.</details>
4. Quelle différence entre `localStorage` et `sessionStorage` dans OliveConnect ?
   <details><summary>Réponse</summary>Les données (vergers, récoltes…) sont dans `localStorage` : elles restent après fermeture du navigateur, comme une petite base de données. La session est dans `sessionStorage` : fermer l'onglet déconnecte. Le mot de passe n'est jamais gardé dans la session.</details>
5. Comment l'écran « Mes tournées » de l'agriculteur se met-il à jour tout seul quand le chef d'équipe saisit l'avancement dans un autre onglet ?
   <details><summary>Réponse</summary>Quand un onglet modifie le `localStorage`, le navigateur envoie l'événement `storage` aux autres onglets. `espace.js` l'écoute et réaffiche l'écran (sauf si une fenêtre de saisie est ouverte). À l'étape 5, le serveur jouera ce rôle.</details>

**Exercice :** dans `logistique.js`, le seuil « Stock faible » vaut 5 (`SEUIL_STOCK`). Fais-le passer à 10 et vérifie que les vibreurs (6 en stock) sont maintenant signalés.

## 9. Pour le rapport et la soutenance
**À écrire (chapitre « Conception, implémentation et tests » — Interface utilisateur) :**
> L'application distingue une partie publique (accueil, carte, inscription) et un intranet composé d'un espace par profil. Après authentification, l'utilisateur est dirigé vers son espace, dont le menu ne présente que les actions autorisées par son profil (gestion des droits par profil). Chaque écran correspond à une classe frontière de la conception et met en œuvre les scénarios nominaux, alternatifs et d'exception des descriptions textuelles des cas d'utilisation. Les changements de statut (récolte, tournée, signalement) respectent strictement les diagrammes d'états-transitions : toute transition absente du diagramme est refusée. La planification d'une tournée vérifie la maturité des vergers, la météo (simulée), la capacité du pressoir et la disponibilité des ressources à la date choisie, en signalant explicitement les conflits. Un tableau de bord présente les indicateurs de performance demandés (rendement, délais, taux de remplissage des bennes). Chaque écran propose une aide contextuelle, et une visite guidée accueille les nouveaux utilisateurs. À ce stade, les données sont simulées dans le navigateur ; elles seront fournies par l'API REST du serveur à l'étape d'intégration.

**Captures d'écran à prendre :**
- Page de connexion (avec les comptes de démonstration).
- La visite guidée (une bulle) et la fenêtre d'aide « ? ».
- Agriculteur : « Mes vergers » (carte + tableau), formulaire de déclaration avec erreur de date passée, alerte avec cercle et photo, détail d'une récolte.
- Collecte : demandes (urgente en rouge), planification avec les vérifications (✓ / ⚠ / ✗) et les ressources grisées, détail d'une tournée, tableau de bord.
- Chef d'équipe sur téléphone (F12 → Ctrl+Shift+M) : saisie de l'avancement.
- Logistique : calendrier des ressources ; avertissement « ressource affectée à des tournées ».
- Pressoir : bon de réception.
- Administrateur : validation d'une inscription (identifiant + mot de passe provisoire), refus « dernier administrateur ».
