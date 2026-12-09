# Tests Postman de l'étape 4 — l'API REST en vrai

Fichier : `tests/postman/OliveConnect.postman_collection.json` (62 requêtes, 122 vérifications automatiques).

## Préparation
1. Installer Postman (gratuit) : https://www.postman.com/downloads/
2. Démarrer le serveur : dans `backend/`, taper `.\mvnw spring-boot:run` et attendre `Started OliveConnectApplication`.
   L'API est sur **http://localhost:8081** (8080 est occupé par Oracle sur ce PC).
3. Postman → **Import** → choisir le fichier de la collection.
4. Clic droit sur la collection → **Run collection** → garder l'ordre → **Run**.
   Résultat attendu : **122 tests réussis, 0 échec**.
5. ⚠ Les données sont en mémoire : **redémarrer le serveur avant de relancer toute la collection**
   (sinon la récolte devient un doublon, les bennes sont déjà reçues…).

Postman garde tout seul le cookie de session `JSESSIONID` entre les requêtes : après « Connexion », les requêtes suivantes sont faites au nom de cet utilisateur, jusqu'à « Déconnexion ».

Mot de passe de démonstration de tous les comptes : `olive2026`
(logins : `agri1`, `agri2`, `collecte`, `chef`, `logistique`, `pressoir`, `admin`).

## Contenu (dans l'ordre)
| Dossier | Requêtes | Codes attendus |
|---|---|---|
| 00 Public | carte (14 vergers), pressoirs (3), `/api/moi` sans connexion, inscription avec mot de passe faible puis correct, connexion avec mauvais mot de passe | 200, 200, **401**, **400**, 201, **401** |
| 01 Agriculteur | connexion, mes vergers, mes récoltes (3), verger 10, déclarer (date passée / correct / doublon), récolte d'un autre, alerte (correcte / déjà ouverte / depuis Tunis), comptes, notifications, déconnexion, `/api/moi` | 200…, **400**, 201, **409**, **403**, 201, **409**, **400**, **403**, 200, 204, **401** |
| 02 Responsable de collecte | demandes (urgente d'abord), refus sans motif, accepter, accepter encore, vérifier la planification, planifier, détail, alertes, prise en charge, décision « intervention » | 200, **400**, 200, **400**, 200, 201, 200, 200, 200, 200 |
| 03 Chef d'équipe | mes tournées, avancement récolte 3, récolte 4 trop lourde pour les bennes, récolte 4 correcte, départ vers le pressoir | 200, 200, **400**, 200, 200 |
| 04 Pressoir | tournées attendues, bennes (2), réception benne 9, benne 9 encore, benne 10, tournée 1 « Terminée », capacité Pressoir Nord = 5 300 kg | 200, 200, 201, **409**, 201, 200, 200 |
| 05 Logistique | ressources (14), ouvrier avec téléphone invalide, ouvrier correct, approvisionnements | 200, **400**, 201, 200 |
| 06 Administrateur | demandes d'inscription, valider (login + e-mail simulé), journal ; **le nouvel agriculteur se connecte avec le mot de passe qu'il a choisi** | 200, 200, 200, 200 |

## Essais à faire à la main (onglet d'une requête)
1. « Connexion (agri1) » : remplacer `olive2026` par `olive` → 401 `CONNEXION_REFUSEE`.
2. Après une connexion, onglet **Cookies** (sous le bouton Send) : repérer `JSESSIONID`, `HttpOnly`, `SameSite=Strict`.
3. « Déclarer une récolte » : mettre `"type": "PRESSEE"` → 400 `DONNEES_ILLISIBLES`.
4. Se connecter en `admin`, puis envoyer `GET {{base}}/api/journal` → la validation de l'inscription y apparaît.
