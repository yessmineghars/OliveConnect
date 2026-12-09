# Tests de l'étape 4 — services métier, API REST, sécurité (JUnit 5)

Lancer tous les tests : dans `backend/`, taper `./mvnw test`.
Résultat attendu : `Tests run: 89, Failures: 0, Errors: 0` puis `BUILD SUCCESS` (33 tests de l'étape 3 + 56 nouveaux).

Lancer une seule classe : `./mvnw test -Dtest=ApiTest`.

Deux sortes de tests :
- **tests de services** (sans Spring) : la classe `Montage` assemble les dépôts en mémoire et les Gestionnaires à la main, avec une **horloge figée au 09/12/2026 à 10 h** (les résultats ne dépendent pas du jour où l'on lance les tests) ;
- **tests d'API** (`@SpringBootTest` + MockMvc) : de vraies requêtes HTTP simulées, de la requête jusqu'à la réponse JSON, avec les données de démonstration.

| Classe de test | Cas d'utilisation / règles vérifiés | Nb |
|---|---|---|
| `commun.DepotsTest` | Données de démonstration chargées (mêmes nombres que le front) ; recherches des dépôts ; identifiant suivant et suppression | 3 |
| `collectes.service.GestionnairesRecoltesTest` | Vergers (verger d'un autre, suppression refusée) ; déclarer une récolte (notification, date passée, urgente = aujourd'hui, doublon E2, verger d'un autre) ; demandes (urgentes d'abord, déjà traitée) ; demandes d'annulation et de modification (sortie de tournée, refus automatique si la tournée a démarré) | 11 |
| `collectes.service.PlanificationEtSuiviTest` | Planifier (statuts, notifications), ressources insuffisantes, pressoir saturé → autre pressoir proposé, ressource déjà prise, A1 météo (date proposée), maturité insuffisante ; modifier, annuler ; suivi complet du chef d'équipe, capacité des bennes, droits, départ vers le pressoir | 12 |
| `ressources.service.RessourcesServicesTest` | Ouvrier (téléphone), matériel (identifiant unique, capacité), suppression seulement « Hors service » (fig. 3.15), stock et seuil « stock faible », E2 impact d'une panne sur les tournées, refus si tournée en cours, indisponibilité puis levée | 7 |
| `pressoirs.service.ReceptionsEtAlertesTest` | Réception complète (capacité diminuée, tournée terminée automatiquement), erreurs de réception, réception non conforme ; alerte hors du verger (3 km), alerte déjà ouverte, décision « récolte urgente », demande de précisions | 7 |
| `comptes.service.ComptesServicesTest` | Créer un compte (unicité, mot de passe fort, journal), changer de profil, dernier administrateur protégé, inscription avec le mot de passe choisi (stocké chiffré), login sans accents, référentiels (pressoirs, paramètres, variétés) | 6 |
| `commun.ApiTest` | Connexion / session / déconnexion ; connexion refusée (même message) ; mots de passe chiffrés BCrypt ; carte publique ; 401 et 403 ; mot de passe absent du JSON ; 404 ; déclarer 400 → 201 → 409 ; JSON illisible ; planifier sous la pluie (409 puis 201) | 10 |
| **Total étape 4** | | **56** |

## Vérifications à la main
1. Après `./mvnw test`, ouvrir `backend/target/surefire-reports/` : un rapport par classe.
2. **Casser volontairement un test** : dans `GestionnaireSignalements.java`, remplacer `RAYON_VERGER_KM = 3` par `RAYON_VERGER_KM = 300`, relancer : `ReceptionsEtAlertesTest.positionHorsVerger` doit échouer (rouge). Remettre 3.
3. Tests de l'API avec Postman : voir `tests/postman/etape-04.md`.
