# Tests de l'étape 3 — modèle métier (JUnit 5)

Lancer tous les tests : dans `backend/`, taper `./mvnw test`.
Résultat attendu : `Tests run: 33, Failures: 0, Errors: 0` puis `BUILD SUCCESS`.

Lancer une seule classe de tests : `./mvnw test -Dtest=RecolteTest`.

| Classe de test | Diagramme / règle vérifiés | Nb |
|---|---|---|
| `OliveConnectApplicationTests` | L'application Spring Boot démarre | 1 |
| `collectes.modele.RecolteTest` | Récolte, fig. 3.11 : parcours complet, refus avec motif, transition interdite, verger non récolté (⚠ EN_COURS → VALIDEE), annulation (⚠ ANNULEE), récolte urgente prioritaire, quantités positives | 9 |
| `collectes.modele.TourneeTest` | Tournée, fig. 3.12 : création « Planifiée », créneau 1 ou 2, historique SuiviTournee, étape intermédiaire, pas d'annulation ni de modification en cours, états finaux | 5 |
| `ressources.modele.RessourceTest` | Ouvrier (fig. 3.14), Matériel (fig. 3.15), Affectation (fig. 3.13), stock jamais négatif, capacité de benne, période d'indisponibilité | 8 |
| `signalements.modele.SignalementTest` | ⚠ StatutSignalement : création « Nouvelle », prise en charge, traitement, E1 (déjà pris en charge), E2 (décision et commentaire obligatoires), rejet final | 4 |
| `pressoirs.modele.ReceptionOlivesTest` | Fiche 2.4.15 : poids ≤ capacité de la benne, commentaire si non conforme, capacité du pressoir ≥ 0 | 3 |
| `comptes.modele.ComptesTest` | Héritage Utilisateur (profil), activation, CIN à 8 chiffres, décision unique sur une demande d'inscription | 3 |
| **Total** | | **33** |

## Vérifications à la main
1. Ouvrir `backend/target/surefire-reports/` après `./mvnw test` : un rapport texte par classe de tests.
2. Dans VS Code, ouvrir un fichier de test : cliquer sur le triangle vert à côté d'un test pour le lancer seul (extension « Test Runner for Java »).
3. **Casser volontairement un test** : dans `StatutRecolte.java`, ajouter `EN_COURS` aux suivants de `EN_ATTENTE`, relancer `./mvnw test` : `RecolteTest.transitionInterdite` doit échouer (rouge). Remettre le code comme avant.
