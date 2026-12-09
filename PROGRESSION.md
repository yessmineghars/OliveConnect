# Progression du projet OliveConnect

| N° | Étape | État | Date de validation | Fiche |
|----|-------|------|--------------------|-------|
| 0 | Environnement et dépôt GitHub | validée | 08/12/2026 | `docs/fiches/00-environnement-et-github.md` |
| 1 | Front-end : charte graphique, pages publiques, carte | validée | 08/12/2026 | `docs/fiches/01-front-charte-et-carte.md` |
| 2 | Front-end : espaces des profils et formulaires | validée | 09/12/2026 | `docs/fiches/02-front-espaces-et-formulaires.md` |
| 3 | Back-end Java : projet Spring Boot et modèle métier | validée | 09/12/2026 | `docs/fiches/03-back-modele-metier.md` |
| 4 | Back-end Java : services métier, API REST, sécurité | validée | 09/12/2026 | `docs/fiches/04-back-services-api-securite.md` |
| 5 | Relier le front-end et le back-end | validée | 09/12/2026 | `docs/fiches/05-integration-front-back.md` |
| 6 | XML et XSD dérivés du diagramme de classes | terminée, en attente de « VALIDÉ » | | `docs/fiches/06-xml-et-xsd.md` |
| 7 | Sérialisation, désérialisation, validation automatique | à faire | | |
| 8 | Base de données XML native BaseX | à faire | | |
| 9 | Interopérabilité simulée et tableau de bord | à faire | | |
| 10 | Tests complets | à faire | | |
| 11 | Finitions, publication v1.0, préparation de la soutenance | à faire | | |

## Écarts à reporter dans le rapport (diagrammes à mettre à jour)
Voir la section « Décisions validées » de `CLAUDE.md` (points marqués ⚠).

## Ce qui est fait
- Étape 0 : outils vérifiés (Java 17, Git, Maven, VS Code + extensions), dépôt https://github.com/yessmineghars/OliveConnect (privé) relié au PC, fusion avec le modèle Enterprise Architect `OliveConnect.eap`, équipe ajoutée au README.

- Étape 1 : maquette validée (logo B, carte OSM + satellite), charte CSS, composants, page d'accueil avec carte interactive (filtres, satellite, liste), page « Demander une inscription » avec validation. Site dans `frontend/` (Live Server).

- Étape 2 : connexion et session, cadre commun des espaces (menu par profil, aide, visite guidée, notifications), six espaces complets (agriculteur, collecte, chef d'équipe, logistique, pressoir, administrateur), règles métier et transitions des diagrammes d'états, tableau de bord (Chart.js 4.6.3), photo jointe aux alertes. Tests : `tests/navigateur/etape-02.md`. Tableau écran ↔ classe frontière dans la fiche 02.

- Étape 3 : projet Spring Boot 4.2.0 (Java 17, Maven Wrapper) dans `backend/`, modèle métier de 41 classes Java (diagramme de classes 3.16, paquetages du rapport), diagrammes d'états exécutables (transitions interdites refusées), 33 tests JUnit réussis. Tests : `tests/junit/etape-03.md`.

- Étape 4 : dépôts (DAO) en mémoire + données de démonstration, 13 Gestionnaires (classes de contrôle) avec toutes les règles de l'énoncé, 15 contrôleurs REST (erreurs en JSON), sécurité Spring Security (connexion par session, BCrypt, droits par profil), serveur sur le port 8081. 89 tests JUnit réussis ; collection Postman de 62 requêtes (122 vérifications). Tests : `tests/junit/etape-04.md` et `tests/postman/etape-04.md`.

- Étape 5 : les six espaces branchés sur l'API (`api.js`, front servi par Spring Boot sur http://localhost:8081), faux serveur supprimé (`magasin.js`, `donnees-factices.js`, `regles-metier.js`), faille corrigée (agriculteur limité à ses données), inscription A1/E2, 3 adresses ajoutées (annuaire, calendrier des ressources, indicateurs calculés par le serveur). 92 tests JUnit ; Postman 70 requêtes (140 vérifications). Tests : `tests/navigateur/etape-05.md`.

- Étape 6 : 11 schémas XSD dans `backend/src/main/resources/xsd/` (types communs, vergers, récoltes, signalements, ressources avec héritage `xs:extension`, tournées avec affectations imbriquées 1..*, pressoirs, bilan de campagne avec `xs:key`/`xs:keyref`, météo et maturité, capacité d'un pressoir, rapport de rendements), 20 documents d'exemple (un valide et un fautif à 4 erreurs par schéma), 20 tests JUnit → 112 tests au total. Tableau de correspondance UML → XML dans la fiche 06. Tests : `tests/junit/etape-06.md`.

## Reste à faire
- Exercice étape 1 (facultatif) : règle « lettres uniquement » pour nom et prénom dans `inscription.js`.
- Inviter les coéquipiers sur GitHub (Settings → Collaborators).
- Exercice étape 2 (facultatif) : seuil « Stock faible » à 10 dans `logistique.js`.
- Mettre à jour les diagrammes du rapport avec les écarts de la fiche 02 (rubrique 5).
- Exercice étape 3 (facultatif) : test « avancement plafonné à 99 % » dans `RecolteTest`.
- Reporter les écarts ⚠ de la fiche 03 (rubrique 5) dans les diagrammes.
- Exercice étape 4 (facultatif) : rayon d'alerte à 2 km + test (fiche 04, rubrique 8).
- Reporter les écarts ⚠ de la fiche 04 (rubrique 5) dans les diagrammes.
- Importer et lancer la collection Postman (capture « Run results »).
- Exercice étape 5 (facultatif) : tuile « Tournées en cours » dans l'accueil du responsable de collecte (fiche 05, rubrique 8).
- Reporter les écarts ⚠ de la fiche 05 (rubrique 5) dans les diagrammes.
- Jour de la soutenance : vérifier la connexion internet (Leaflet, Lucide, Chart.js et les tuiles de carte viennent d'internet).
- Exercice étape 6 (facultatif) : élément facultatif `temperatureMax` dans `meteo.xsd` (fiche 06, rubrique 8).
- Reporter les écarts ⚠ de la fiche 06 (rubrique 5) dans les diagrammes ; recopier le tableau UML → XML dans le rapport.
- Étape 7 : décider si Gravite et CategorieQualite deviennent des énumérations Java ; aligner l'état sanitaire « Bon » de la réception de démonstration.
- Proposition en attente de réponse : fichier `lancer-oliveconnect.bat` (double-clic → serveur + navigateur) à l'étape 11.
- Étape 11 (décidé le 09/12/2026) : profil Spring « demo » pour les données de démonstration, et retrait de la liste des comptes de démo + du mot de passe affiché sur la page de connexion.
