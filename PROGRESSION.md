# Progression du projet OliveConnect

| N° | Étape | État | Date de validation | Fiche |
|----|-------|------|--------------------|-------|
| 0 | Environnement et dépôt GitHub | validée | 08/12/2026 | `docs/fiches/00-environnement-et-github.md` |
| 1 | Front-end : charte graphique, pages publiques, carte | validée | 08/12/2026 | `docs/fiches/01-front-charte-et-carte.md` |
| 2 | Front-end : espaces des profils et formulaires | validée | 09/12/2026 | `docs/fiches/02-front-espaces-et-formulaires.md` |
| 3 | Back-end Java : projet Spring Boot et modèle métier | terminée, en attente de validation | | `docs/fiches/03-back-modele-metier.md` |
| 4 | Back-end Java : services métier, API REST, sécurité | à faire | | |
| 5 | Relier le front-end et le back-end | à faire | | |
| 6 | XML et XSD dérivés du diagramme de classes | à faire | | |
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

## Reste à faire
- Exercice étape 1 (facultatif) : règle « lettres uniquement » pour nom et prénom dans `inscription.js`.
- Inviter les coéquipiers sur GitHub (Settings → Collaborators).
- Exercice étape 2 (facultatif) : seuil « Stock faible » à 10 dans `logistique.js`.
- Mettre à jour les diagrammes du rapport avec les écarts de la fiche 02 (rubrique 5).
- Exercice étape 3 (facultatif) : test « avancement plafonné à 99 % » dans `RecolteTest`.
- Reporter les écarts ⚠ de la fiche 03 (rubrique 5) dans les diagrammes.
- Étape 4 : services métier (classes de contrôle), API REST, sécurité.
