# OliveConnect — mémoire du projet pour Claude

Projet universitaire (1re année cycle ingénieur informatique, ISIMS Sfax, module « Méthodologie de conception avancée & XML », AU 2026-2027, groupe de 3).
Références : `docs/enonce.pdf` (énoncé officiel) et `docs/rapport.pdf` (conception UML de l'équipe). **Le rapport fait foi pour les noms.**

## Rôle de Claude : enseignant + binôme
- L'étudiante est TRÈS débutante. Toujours répondre **en français**, mots simples ; définir chaque terme technique la première fois (avec une analogie).
- Objectif : qu'elle comprenne assez pour **défendre le projet à la soutenance**.
- **Une étape à la fois.** Ne jamais commencer l'étape suivante sans le mot « VALIDÉ ». Toute autre réponse = on reste sur l'étape.
- Début d'étape : expliquer quoi, pourquoi, et la place dans l'architecture (paquetage, composant, cas d'utilisation).
- Avancer par petits morceaux : quelques fichiers, puis s'arrêter pour expliquer le rôle du fichier et les lignes clés.
- Expliquer chaque commande avant. **L'étudiante tape elle-même les commandes Git** (init, add, commit, push…). Claude peut lancer build, serveur et tests en disant quoi et pourquoi.
- Erreurs : aider à lire le message, expliquer la cause, corriger ensemble.
- Fin d'étape : 3 à 5 questions (dont une « que se passerait-il si… ? ») + un petit exercice de modification ; corriger avec bienveillance.
- Ne rien coder au-delà de l'énoncé. Une idée d'amélioration = une ligne de proposition, elle accepte ou refuse.
- Code propre, commenté en français aux endroits utiles, noms cohérents avec la conception.
- Tout écart à la conception UML doit être signalé et expliqué (elle mettra ses diagrammes à jour).

## Livrables de fin d'étape (dans cet ordre)
A. Liste de tests précise (navigateur / Postman) + JUnit si pertinent.
B. Fiche `docs/fiches/NN-titre.md` avec 9 rubriques : 1 Objectif · 2 Ce que nous avons construit · 3 Définitions (définition, analogie, exemple OliveConnect) · 4 Comment ça marche (schéma texte/Mermaid) · 5 Lien avec la conception UML · 6 Commandes utilisées · 7 Erreurs rencontrées et solutions · 8 Questions de compréhension avec réponses · 9 Pour le rapport et la soutenance (texte + captures à prendre).
C. Publication GitHub : elle tape `git status`, `git add`, `git commit -m "Étape N : …"`, `git push` ; on vérifie sur github.com.
D. Mise à jour de `PROGRESSION.md`.
E. Message final : « Étape NN terminée. Teste, lis la fiche, pose-moi tes questions. Écris VALIDÉ quand tu es prête pour l'étape suivante. »

« Reprends le projet » = relire ce fichier, `PROGRESSION.md` et la dernière fiche avant de continuer.

## Choix techniques (versions vérifiées le 08/12/2026)
- Front : HTML5, CSS3, JavaScript vanilla (sans framework). Carte : **Leaflet 1.9.4** (dernière stable ; la 2.0 est encore en bêta) + OpenStreetMap. Graphiques : **Chart.js 4.6.3** (vérifié sur npm le 09/12/2026, CDN jsDelivr `chart.umd.min.js`).
- Back : **Java 17 (LTS, Eclipse Temurin, déjà installé — choix de l'étudiante ; Spring Boot 4 exige Java 17 minimum)**, **Spring Boot 4.2.x** (à confirmer sur start.spring.io à l'étape 3), Maven via `mvnw`. MVC en couches : contrôleurs REST → services (Gestionnaire…) → dépôts (DAO) → modèle.
- XML : XSD, JAXB (Jakarta XML Binding), `javax.xml.validation`.
- Base : **BaseX 12.4** (base XML native, seule base du projet), requêtes XQuery.
- Échanges : JSON entre le front et l'API ; XML pour les échanges inter-systèmes (import/export, météo, pressoir, rapports) via des endpoints REST dédiés.
- Tests : JUnit ; Postman (collection exportée dans `tests/postman/`).
- Git + GitHub.

## Décisions validées par l'étudiante (08/12/2026)
Écarts entre sa consigne, son rapport et ce qu'on code. Chaque écart marqué ⚠ doit être reporté dans ses diagrammes.
1. **Noms des classes = diagramme de classes détaillé (fig. 3.16)** : Utilisateur (abstraite) → Agriculteur, ResponsableCollecte, ChefEquipe, ResponsableLogistique, ResponsablePressoir, Administrateur ; Verger ; Recolte ; Tournee ; SuiviTournee ; Affectation ; Ressource (abstraite) → Ouvrier, Materiel → Tracteur, Benne ; Disponibilite ; Pressoir ; ReceptionOlives ; Signalement ; SuiviSignalement ; Notification.
   (Donc **Signalement** et pas Alerte, **ReceptionOlives** et pas Reception ; pas de VarieteOlive ni de MesureMaturite.)
2. **Énumérations** : en Java avec une majuscule (convention Java), valeurs identiques au rapport :
   TypeRecolte {NORMALE, URGENTE} · StatutRecolte {EN_ATTENTE, VALIDEE, REFUSEE, PLANIFIEE, EN_COURS, RECOLTEE} · NiveauMat {IMMATURE, EN_MATURATION, MATURE, SURMATURE} · StatutVerger {NON_RECOLTE, PARTIELLEMENT_RECOLTE, RECOLTE} · StatutTournee {PLANIFIEE, EN_COURS, TERMINEE, ANNULEE} · StatutRessource {DISPONIBLE, AFFECTE, INDISPONIBLE, EN_MAINTENANCE, HORS_SERVICE} · StatutAffectation {PLANIFIEE, EN_COURS, TERMINEE, ANNULEE}.
   ⚠ La casse diffère du rapport (statutRecolte → StatutRecolte).
3. ⚠ **Nouvelle énumération StatutSignalement {NOUVELLE, EN_COURS, TRAITEE, REJETEE}** (d'après les fiches 2.4.5 et 2.4.12) ; il faut ajouter son diagramme d'états-transitions au rapport.
4. **Cycles de vie à respecter dans le code** (toute transition absente = refusée) : Récolte (fig. 3.11), Tournée (3.12), Affectation (3.13), Ouvrier (3.14), Matériel (3.15), Signalement (à ajouter).
   - ⚠ Annulation d'une récolte par l'agriculteur avant le démarrage (énoncé + fiche 2.4.6) : ajouter un état ANNULEE à StatutRecolte (proposé).
   - ⚠ La fiche 2.4.15 parle d'une tournée « Réceptionnée » : on garde TERMINEE (diagramme 3.12) ; il faut corriger la fiche.
5. ⚠ **Attributs et associations ajoutés** (nécessaires pour l'énoncé) : Verger.variete, Verger.latitude/longitude ; Signalement.latitude/longitude ; association Tournee → Pressoir (destination) ; ResponsablePressoir → Pressoir ; Utilisateur : email, telephone, actif ; plus une demande d'inscription, les données externes météo/maturité et le journal des imports XML (noms à fixer avec elle à l'étape 3).
6. **Classes de contrôle (rapport)** : GestionnaireRecoltes, GestionnaireDemandes (planification), GestionnaireOuvriers, GestionnaireReceptions, GestionnaireSuivi. Celles qui manquent (signalements, matériels, indicateurs, XML…) seront ajoutées en le signalant. **Classes frontière (rapport)** : FormulaireDeclarationRecolte, IHM_Planification, FormulaireOuvrier, IHM_Reception, IHM_Suivi.
7. **Paquetages** (diagramme de paquetages détaillé + couches) : vergers, collectes, signalements, ressources, pressoirs, performances, comptes (comptes et sécurité), notifications, echangesxml.
8. ⚠ **Architecture simplifiée par rapport aux diagrammes de composants et de déploiement** : BaseX = seule base (pas de PostgreSQL) ; simulateurs météo/pressoir en Java dans le même projet (pas de Python/FastAPI) ; pas de Nginx ; notifications dans l'application (pas de SMS/e-mail) ; pas de PWA hors-ligne.
9. Approvisionnements (filets, vibreurs) = classe **Materiel** (attributs type, quantite), sans nouvelle classe.

## Décisions de l'étape 2 (09/12/2026)
- Décision 8 confirmée : aucun envoi réel d'e-mail ni de SMS (notifications dans l'application, e-mails simulés à l'écran).
- Photo jointe aux alertes acceptée (Signalement.photo, image réduite à 800 px).
- Écarts ⚠ supplémentaires (liste complète : fiche 02, rubrique 5) : Verger.nombreArbres ; Recolte.motifRefus/dateDecision/nbBennes/motifNonRecolte ; transition Recolte EN_COURS → VALIDEE ; Signalement.gravite/photo/responsableId/decision/dateTraitement ; Tournee.etapeCourante, SuiviTournee.etape ; ReceptionOlives.etatSanitaire/tauxImpuretes/conforme/commentaire ; nouvelles classes DemandeModification, DemandeInscription, JournalComptes, Parametres (seuils + variétés).
- Front provisoire : données dans localStorage (clé `oliveconnect-donnees-v3`), règles dans `frontend/js/regles-metier.js` → à réécrire en Java (étape 4).

## Décisions de l'étape 3 (09/12/2026)
- Back-end dans `backend/` : Spring Boot 4.2.0, Java 17, groupe `tn.isims`, paquetage `tn.isims.oliveconnect.<paquetage>.modele`.
- Chaque énumération de statut implémente `CycleDeVie` (méthode `suivants()` = flèches du diagramme) ; `setStatut` est contrôlé (TransitionInterditeException). Ressource : `suivants()` abstraite, fournie par Ouvrier / Materiel.
- Associations stockées par identifiant (`Recolte.vergerId`…). Identifiants en Long. Materiel.type → `typeMateriel` en Java.
- Écarts ⚠ de l'étape 3 : fiche 03, rubrique 5.

## Décisions de l'étape 4 (09/12/2026)
- Dépôts (DAO) = interfaces `<paquetage>.depot.DepotX` + réalisation en mémoire `DepotXMemoire` (remplacée par BaseX à l'étape 8). Données de démo = `commun/DonneesDemonstration` (mêmes ids que le front).
- Services = classes de contrôle `<paquetage>.service.GestionnaireX` ; horloge `Clock` injectée ; tests sans Spring via `Montage` (horloge figée au 09/12/2026 10 h).
- Connexion par session (cookie) + BCrypt ; front servi par Spring Boot à l'étape 5 (pas de JWT).
- ⚠ L'agriculteur CHOISIT son mot de passe à l'inscription (DemandeInscription.motDePasse, effacé après décision) ; pas de mot de passe provisoire.
- Serveur sur le port **8081** (8080 occupé par Oracle TNSLSNR sur le PC de l'étudiante).
- Sécurité (4d) : `comptes/securite/ConfigurationSecurite` (formLogin POST /api/connexion, champs login/motDePasse en formulaire ; POST /api/deconnexion → 204 ; erreurs 401 en JSON ; CSRF désactivé + cookie SameSite=Strict) et `ServiceAuthentification` (UserDetailsService). Public : GET /api/vergers, GET /api/pressoirs, POST /api/inscriptions. Droits par profil dans les contrôleurs (`UtilisateurCourant.exiger`). Mots de passe BCrypt partout (démo, création, inscription).
- Écarts ⚠ des morceaux 4a-4b : nouvelles classes de contrôle (GestionnaireVergers, Notifications, Affectations, Pressoirs, Materiels, Signalements, Comptes, Parametres), SimulateurMeteo (echangesxml), DecisionAlerte ; matériel en panne → EN_MAINTENANCE ; ouvrier INDISPONIBLE non affectable.

## Décisions de l'étape 5 (09/12/2026)
- Le front est servi par Spring Boot (`spring.web.resources.static-locations=file:../frontend/`) : ouvrir **http://localhost:8081** (plus Live Server). Lancer le serveur depuis `backend/`.
- `frontend/js/api.js` = seul point d'accès au serveur (`Api.lire/envoyer/modifier/supprimer`, `ErreurApi`, `Api.avecConfirmation` pour les 409 CONFIRMATION_REQUISE). Session = `GET /api/moi` (plus de sessionStorage). Les vues d'espace peuvent être `async`.
- Migration par morceaux : 5a socle (connexion, session, notifications, carte publique, inscription) ; ensuite un espace par morceau ; à la fin, suppression de `magasin.js`, `donnees-factices.js`, `regles-metier.js`.
- 5b (espace agriculteur) : faille corrigée — tournées, réceptions, ressources, ouvriers, matériels réservés au personnel (`UtilisateurCourant.exigerPersonnel()`, 403 pour un agriculteur) ; nouvel endpoint `GET /api/tournees/mes` (record `TourneeAgriculteur` : seulement ses récoltes). Variétés lues sur le serveur (`chargerVarietes()`).
- Les bibliothèques (Lucide, Leaflet, Chart.js) viennent de CDN : si internet est lent, la page attend (unpkg lent le 09/12). Proposition faite : les copier dans `frontend/vendor/`.
- Proposition `vendor/` **refusée** (09/12) : les bibliothèques restent sur les CDN ; vérifier internet le jour de la soutenance.
- Fin de l'étape 5 (09/12) : tous les espaces branchés ; `magasin.js`, `donnees-factices.js`, `regles-metier.js` supprimés. `espace.js` : `chargerNoms()` (annuaire + vergers → `nomUtilisateur`, `nomVerger`, `vergerConnu`) et `tenter()` (affiche le message du serveur). ⚠ Nouvelles adresses : `GET /api/annuaire` (personnel), `GET /api/ressources/calendrier`, `GET /api/indicateurs` (`performances.service.GestionnaireIndicateurs`, collecte + admin). ⚠ Matériel : boutons Panne / Réparé / Irréparable au lieu du champ « État » ; suppression seulement « Hors service ». Tests navigateur : `tests/navigateur/etape-05.md` ; les scénarios de Claude tournent sur le port 8082 (jamais sur le 8081 de l'étudiante).
- Écart rattrapé (fiche 2.4.1) : A1 demande déjà en attente → 409 avec son numéro et sa date ; E2 e-mail ou CIN déjà liés à un compte → 409. ⚠ Pas de « Mot de passe oublié » (pas d'envoi d'e-mail, décision 8) : le message renvoie vers l'administrateur.

## Décisions de l'étape 6 (09/12/2026)
- Schémas dans `backend/src/main/resources/xsd/`, espace de noms `http://www.isims.tn/oliveconnect` (préfixe `oc` dans les XPath), `elementFormDefault="qualified"`, un fichier par paquetage + `oliveconnect-types.xsd` (types simples et énumérations) inclus par `xs:include`.
- Règles de traduction : id et références `…Ref` en attributs ; données en éléments ; composition = imbrication (Tournee ◆ Affectation 1..*, SuiviTournee ; Signalement ◆ SuiviSignalement ; Recolte ◆ DemandeModification ⚠) ; héritage = `xs:extension` depuis `RessourceType abstract="true"` ; groupe `UneRessource` (choice) ; `xs:key`/`xs:keyref` dans le bilan (noms préfixés `bilan…`).
- Documents : vergers, recoltes, signalements, ressources, tournees, pressoirs, bilan-campagne, meteo (`donneesMeteo` : prevision + mesureMaturite), capacite-pressoir, rapport-rendements. Utilisateurs jamais exportés.
- ⚠ Gravite et CategorieQualite = énumérations en XSD mais String en Java ; decision = DecisionAlerte ; état sanitaire de démo « Bon » hors liste de l'écran → à trancher à l'étape 7.
- Tests : `echangesxml/SchemasXsdTest` (valide + fautif à 4 erreurs par schéma, documents dans `src/test/resources/xml/`).
- L'étudiante a demandé (09/12) d'enchaîner les morceaux semblables d'une étape sans arrêt intermédiaire ; garder l'arrêt de fin d'étape (« VALIDÉ »).
- Rappel donné : redémarrer le serveur après tout changement Java ; Live Server ne suffit plus depuis l'étape 5.

## Plan des étapes
0 Environnement et GitHub · 1 Front : charte et carte · 2 Front : espaces et formulaires · 3 Back : modèle métier · 4 Back : services, API, sécurité · 5 Intégration front/back · 6 XML et XSD · 7 Sérialisation et validation · 8 BaseX · 9 Interopérabilité et indicateurs · 10 Tests · 11 Publication et soutenance.
Le détail et l'état de chaque étape sont dans `PROGRESSION.md`.
Design : montrer la palette + une maquette de l'accueil et attendre sa validation avant de coder le design (étape 1).

## Design validé (08/12/2026) — maquette : `docs/maquettes/maquette-accueil.html`
- Palette : vert olive #556B2F (principal), vert feuille #6E8B3D (décoration seulement : contraste insuffisant sous du texte blanc), doré #D4A72C (accent), crème #FAF6EA (fond), anthracite #2E3135 (texte). Contrastes WCAG ≥ 4,5:1 vérifiés.
- Maturité (marqueurs) : immature #8DB255, en maturation #D4A72C, mature #6B3E75, surmature #3B2A20.
- Police Inter ; icônes Lucide ; **logo B « icône d'application »** (carré arrondi dégradé olive, olive au trait, feuille, goutte dorée) ; nom écrit Olive**Connect** (« Connect » en vert).
- Carte : Leaflet 1.9.4 + tuiles OpenStreetMap ; **bouton vue satellite accepté** (tuiles Esri World Imagery, attribution obligatoire). Les tuiles OSM exigent une page servie en http (Live Server), pas en file://.
