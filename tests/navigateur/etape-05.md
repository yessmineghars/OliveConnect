# Tests — Étape 5 (front-end relié au back-end)

## Avant de commencer
1. Arrêter l'ancien serveur s'il tourne (`Ctrl+C` dans son terminal).
2. Dans `backend/` : `.\mvnw spring-boot:run`, puis attendre `Started OliveConnectApplication`.
3. Ouvrir **http://localhost:8081** (plus Live Server). Mot de passe de tous les comptes : `olive2026`.
4. Ouvrir les outils du navigateur (F12) → onglet **Réseau** (Network), et cocher « Fetch/XHR ».

Les données sont en mémoire : pour repartir de zéro, il suffit de **redémarrer le serveur**. Cocher chaque ligne réussie.

## Socle (connexion, session, notifications)
- [ ] Sans connexion, taper `http://localhost:8081/agriculteur.html` → renvoi vers la connexion.
- [ ] Mauvais mot de passe → « Identifiant ou mot de passe incorrect, ou compte désactivé. »
- [ ] Connexion agri1 → espace agriculteur. Onglet Réseau : `POST connexion` 200, puis `GET moi` 200.
- [ ] Cloche : ouvrir « Notifications » → le nombre disparaît (`POST notifications/lues`).
- [ ] Déconnexion → page de connexion ; le bouton « Précédent » ne rouvre pas l'espace.
- [ ] F12 → Application → Local Storage : **aucune** donnée métier, seulement `oliveconnect-visite-…`.

## Agriculteur (agri1) — morceau 5b
- [ ] Ajouter, modifier puis supprimer un verger. Supprimer « Verger Agareb 1 » → refusé (récolte en cours).
- [ ] Déclarer une récolte, puis la même une deuxième fois → « Demande déjà existante » et « Voir la demande ».
- [ ] Signaler une alerte deux fois sur le même verger → proposition de compléter l'alerte ouverte.
- [ ] Mes récoltes → demande de modification → badge « Demande en examen ».
- [ ] Mes tournées : la tournée n°1 ne montre **que** le verger d'agri1.
- [ ] Taper dans la barre d'adresse `http://localhost:8081/api/tournees/1` → `403 ACCES_REFUSE`.

## Responsable de collecte (collecte)
- [ ] Demandes : les noms des agriculteurs s'affichent (« Mohamed Trabelsi »). Accepter la demande urgente.
- [ ] Refuser une demande sans motif → erreur ; avec motif → elle disparaît de la liste.
- [ ] **Deux navigateurs** (Chrome en agri1, Edge en collecte) : agri1 déclare une récolte → collecte appuie sur F5 → la demande apparaît.
- [ ] Même chose pour une demande de modification : onglet « Modifications / annulations », accepter → l'agriculteur reçoit une notification.
- [ ] Alertes : « Détails » → « Prendre en charge » → « Saisir la décision » (Intervention) → historique mis à jour.
- [ ] Planifier : cocher une récolte, choisir une date → les vérifications viennent du serveur (`POST tournees/verification` dans l'onglet Réseau).
- [ ] Rim Zouari et Tracteur T3 sont grisés avec la raison (indisponible / en maintenance).
- [ ] Une date pluvieuse → bouton « Utiliser le … (temps sec) » ; confirmer quand même → fenêtre « Conditions défavorables ».
- [ ] Confirmer → la tournée apparaît dans « Tournées » avec son détail. La modifier, puis l'annuler.
- [ ] Tableau de bord : 4 tuiles et 3 graphiques (`GET indicateurs`). Carte : 14 vergers.

## Chef d'équipe (chef)
- [ ] Mes tournées : la n°1 (en cours). Saisir l'avancement d'un verger (Récolté, 5000 kg).
- [ ] Saisir 99999 kg → refusé (capacité des bennes).
- [ ] « Départ vers le pressoir » → l'étape s'affiche. Démarrer une tournée d'un autre jour → demande de confirmation.

## Responsable du pressoir (pressoir)
- [ ] Réceptions : la tournée n°1 est attendue avec ses bennes ; l'historique affiche « Benne B1 ».
- [ ] Réceptionner une benne → le bon de réception s'ouvre (chef d'équipe, vergers, poids).
- [ ] Recherche « B2 » → la tournée n°1. Quand les deux bennes sont reçues, la tournée passe « Terminée ».

## Responsable logistique (logistique)
- [ ] Ajouter un ouvrier, lui déclarer une indisponibilité, la lever (fiche « Consulter »), le supprimer.
- [ ] Matériels : Tracteur T3 → « Réparé » → « Panne » → « Irréparable » → la corbeille apparaît → suppression.
- [ ] Approvisionnements : sortie de -3 filets → 37 en stock ; sortie de -100 → refusée.
- [ ] Calendrier : les affectations (T1…) et les indisponibilités s'affichent.

## Administrateur (admin)
- [ ] Créer un compte Chef d'équipe → il apparaît ; le journal des opérations l'indique.
- [ ] Désactiver Amel Gharbi (dernier administrateur) → « Opération refusée ».
- [ ] Inscriptions : valider la demande de Youssef Hammami → fenêtre « Compte créé » avec l'identifiant.
- [ ] Référentiels : ajouter puis retirer une variété ; enregistrer les seuils ; supprimer « Pressoir Nord » → refusé (utilisé).
- [ ] Tableau de bord : mêmes chiffres que chez le responsable de collecte.

## Postman et JUnit
- [ ] Postman : redémarrer le serveur, importer `tests/postman/OliveConnect.postman_collection.json`, puis « Run collection » → 70 requêtes, **140 vérifications** vertes.
- [ ] Dans `backend/` : `.\mvnw test` → `Tests run: 92, Failures: 0, Errors: 0` et `BUILD SUCCESS`.

Nouveaux tests de l'étape 5 :
- JUnit : `ApiTest.adressesDeLEtape5` (annuaire, calendrier, indicateurs, et les refus 403).
- Postman : 5 nouvelles requêtes (annuaire, indicateurs, calendrier, et les refus 403 pour l'agriculteur et la logistique).
