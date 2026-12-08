# Fiche 01 — Front-end : charte graphique, pages publiques et carte interactive

## 1. Objectif de l'étape
Construire la partie publique d'OliveConnect, visible par le **Visiteur** : une charte graphique « olive » réutilisable, la page d'accueil avec la **carte interactive des vergers** (fonctionnalité 4 de l'énoncé) et la page **« Demander une inscription »**. Les données sont fictives : elles viendront du serveur à l'étape 5.

## 2. Ce que nous avons construit
| Fichier | Rôle |
|---|---|
| `docs/maquettes/maquette-accueil.html` | Maquette validée : palette, 3 logos proposés (logo B retenu), page d'accueil. À mettre dans le rapport (maquette IHM). |
| `frontend/css/charte.css` | Variables CSS de la charte (couleurs, police, arrondis, ombres) et réglages communs (accessibilité clavier, animations réduites). |
| `frontend/css/composants.css` | Composants réutilisables : boutons, badges de statut, cartes, champs de formulaire, toasts, bouton et fenêtre d'aide. |
| `frontend/css/pages.css` | Mise en page « téléphone d'abord » : en-tête et menu ☰, présentation, sections, carte, formulaire, pied de page. |
| `frontend/img/logo.svg` | Logo B (icône d'application), aussi utilisé comme icône d'onglet. |
| `frontend/index.html` | Page d'accueil publique (classe frontière `PageAccueilPublique`). |
| `frontend/inscription.html` | Formulaire « Demander une inscription » (classe frontière `FormulaireInscription`). |
| `frontend/js/commun.js` | Fonctions communes : `afficherToast()`, `echapper()`, menu ☰, aide contextuelle, icônes. |
| `frontend/js/referentiels.js` | Libellés et couleurs des énumérations `NiveauMat` et `StatutVerger`. |
| `frontend/js/donnees-factices.js` | 14 vergers fictifs autour de Sfax (supprimé à l'étape 5). |
| `frontend/js/carte.js` | Carte Leaflet : marqueurs, fenêtres d'information, légende, vue satellite, filtres, vue liste. |
| `frontend/js/validation.js` | Règles de validation réutilisables (obligatoire, e-mail, mot de passe fort…). |
| `frontend/js/inscription.js` | Règles et comportement du formulaire d'inscription. |

## 3. Définitions
| Notion | Définition simple | Analogie | Exemple OliveConnect |
|---|---|---|---|
| **HTML** | Langage qui décrit le contenu et la structure d'une page. | Le squelette d'une maison. | `<section id="carte">` : la section de la carte. |
| **CSS** | Langage qui décrit l'apparence (couleurs, tailles, positions, animations). | La peinture et la décoration. | `.btn-principal { background: var(--olive); }` |
| **JavaScript** | Langage qui donne un comportement à la page (réagir, calculer, modifier). | L'électricité qui fait marcher la maison. | Filtrer les vergers quand on choisit une variété. |
| **DOM** | Représentation de la page sous forme d'arbre d'objets, que JavaScript peut lire et modifier. | Une maquette en Lego de la page : on peut ajouter, retirer ou repeindre des pièces. | `menu.classList.toggle("ouvert")` modifie le DOM. |
| **Variable CSS** | Une valeur nommée, définie une fois et réutilisée partout avec `var(--nom)`. | Une étiquette collée sur un pot de peinture. | `--olive: #556B2F;` |
| **Classe CSS** | Un nom posé sur un élément HTML pour lui appliquer un style. | Un uniforme : tous ceux qui le portent se ressemblent. | `class="badge badge-MATURE"` |
| **Responsive / téléphone d'abord** | Page qui s'adapte à la taille de l'écran ; on écrit d'abord pour le téléphone, puis on complète pour les grands écrans. | Un meuble modulable qui se replie dans un petit studio. | `@media (min-width: 1100px)` affiche le menu horizontal. |
| **Événement** | Une action détectée par le navigateur (clic, saisie, envoi…), à laquelle on « branche » une fonction. | Une sonnette : quand on appuie, quelque chose se passe. | `champZone.addEventListener("input", appliquerFiltres)` |
| **Bibliothèque** | Code écrit par d'autres, que l'on réutilise. | Acheter une perceuse plutôt que d'en fabriquer une. | Leaflet (cartes), Lucide (icônes). |
| **Tuiles (carte)** | Petites images carrées qui, assemblées, forment le fond de carte. | Un carrelage. | Tuiles OpenStreetMap (plan) et Esri (satellite). |
| **Expression régulière** | Modèle décrivant la forme d'un texte. | Un gabarit de découpe. | `/^\d{8}$/` : exactement 8 chiffres (CIN). |
| **Faille XSS** | Attaque où un texte saisi contient du code qui s'exécute chez les autres visiteurs. | Un faux colis piégé déposé dans la boîte aux lettres commune. | `echapper()` neutralise `<` et `>` avant l'affichage. |
| **Accessibilité** | Rendre le site utilisable par tous (clavier, lecteur d'écran, contrastes). | Une rampe à côté de l'escalier. | Contour doré au clavier, `aria-live`, contrastes ≥ 4,5:1. |
| **SVG** | Format d'image décrit par des formes (texte), net à toutes les tailles. | Une recette de dessin plutôt qu'une photo. | `logo.svg` |

## 4. Comment ça marche
Le visiteur choisit la variété « Chemlali » dans les filtres :

```mermaid
sequenceDiagram
    actor V as Visiteur
    participant F as Filtres (formulaire HTML)
    participant JS as carte.js
    participant D as VERGERS_FACTICES
    participant L as Leaflet (carte)
    V->>F: choisit « Chemlali »
    F->>JS: événement « change »
    JS->>D: filter(variete == "Chemlali")
    D-->>JS: vergers correspondants
    JS->>L: clearLayers() puis un marqueur par verger
    JS->>F: compteur « N verger(s) affiché(s) » ou « Aucun résultat » (E2)
    L-->>V: carte mise à jour
```
À l'étape 5, `VERGERS_FACTICES` sera remplacé par une requête au serveur (API REST).

## 5. Lien avec la conception UML
- **Cas d'utilisation** : « Consulter les informations publiques » (fiche 2.4.2 : étapes 2 à 6, A1, E1, E2) et « Demander une inscription » (fiche 2.4.1 : étapes 3 à 7, E1).
- **Classes entité** utilisées (données) : `Verger` (attributs `nom`, `localisation`, `surface`, `niveauMaturite`, `statut`) ; énumérations `NiveauMat` et `StatutVerger`, avec exactement les mêmes valeurs que le diagramme de classes.
- **Classes frontière** (couche Vue du MVC, composant « Client Web » du diagramme de composants) : `PageAccueilPublique`, `FormulaireInscription`.
- **⚠ Écarts à reporter dans le rapport** :
  - ajouter les classes frontière `PageAccueilPublique` et `FormulaireInscription` ;
  - ajouter les attributs `variete`, `latitude`, `longitude` à `Verger` (nécessaires pour la carte) ;
  - le « statut de récolte » affiché sur la carte est l'attribut `Verger.statut` (`StatutVerger`).

## 6. Commandes utilisées
| Commande / action | À quoi elle sert |
|---|---|
| Clic droit sur `index.html` → *Open with Live Server* | Servir le site sur `http://127.0.0.1:5500` avec rechargement automatique. Les tuiles OpenStreetMap exigent une page servie en http (et pas ouverte en `file://`). |
| `node --check fichier.js` | Vérifier qu'un fichier JavaScript ne contient pas d'erreur de syntaxe. |
| F12 puis Ctrl+Shift+M | Ouvrir les outils de développement et simuler un téléphone. |
| `code --install-extension …` | Installer les extensions XML et Live Server. |

## 7. Erreurs rencontrées et solutions
| Problème | Cause | Solution |
|---|---|---|
| Carte de la maquette « comme dans un jeu ». | C'était un dessin en CSS. | Vraie carte Leaflet + tuiles OpenStreetMap, et vue satellite Esri. |
| Fond de carte qui ne s'affiche pas en ouvrant le fichier directement. | Les serveurs OpenStreetMap refusent les pages ouvertes en `file://`. | Ouvrir les pages avec Live Server (http). |
| Bouton « Demander une inscription » sur deux lignes dans le menu. | Entre 900 et 1100 px, il manque de place dans la barre horizontale. | `white-space: nowrap` sur les boutons, et menu horizontal seulement à partir de 1100 px. |
| Extensions VS Code longues à installer. | Connexion lente. | Installation en arrière-plan, puis vérification avec `code --list-extensions`. |

*Précision :* l'ordre de chargement des CSS (charte → composants → pages) compte quand deux règles visent le même élément avec la même force : c'est la dernière qui gagne. Les variables CSS, elles, fonctionnent quel que soit l'ordre ; on garde quand même cet ordre pour la lisibilité.

## 8. Questions de compréhension
1. Sur notre page d'accueil, donne un exemple de ce que fait le HTML, le CSS et le JavaScript.
   <details><summary>Réponse</summary>Le HTML crée la structure (la section « Carte des vergers », les listes déroulantes de filtres) ; le CSS lui donne son apparence (couleurs olive, épingles colorées, mise en page sur deux colonnes sur grand écran) ; le JavaScript la rend vivante (filtrer les vergers, ouvrir la fenêtre d'information, basculer en liste).</details>
2. Pourquoi avoir défini les couleurs dans des **variables CSS** ?
   <details><summary>Réponse</summary>Pour les écrire une seule fois : si on change `--olive` dans `charte.css`, tout le site change. C'est cohérent, rapide à modifier, et ça évite les erreurs de recopie.</details>
3. Que se passerait-il si la bibliothèque **Leaflet** ne se chargeait pas (par exemple sans Internet) ?
   <details><summary>Réponse</summary>`carte.js` le détecte (`typeof L === "undefined"`), cache la carte, affiche les vergers sous forme de tableau et montre un toast « Carte indisponible ». C'est l'exception E1 de la fiche 2.4.2.</details>
4. Que se passerait-il si on n'utilisait pas `echapper()` et qu'un verger s'appelait `<img src=x onerror=alert(1)>` ?
   <details><summary>Réponse</summary>Le navigateur interpréterait ce nom comme du HTML : l'image ne se chargerait pas et le code `alert(1)` s'exécuterait chez chaque visiteur (faille XSS). Avec `echapper()`, le nom s'affiche simplement comme du texte.</details>
5. Le formulaire vérifie déjà les champs en JavaScript. Pourquoi le serveur devra-t-il **revérifier** ?
   <details><summary>Réponse</summary>Parce que la vérification dans le navigateur peut être contournée (désactiver JavaScript, envoyer une requête directement avec Postman). Elle sert au confort de l'utilisateur ; la sécurité, c'est le serveur (étape 4).</details>

**Exercice :** ajouter une règle de validation (voir le message de fin d'étape).

## 9. Pour le rapport et la soutenance
**À écrire (chapitre « Conception, implémentation et tests » — Interface utilisateur) :**
> L'interface est développée en HTML5, CSS3 et JavaScript sans framework, conformément aux technologies recommandées. Une charte graphique « olive » est définie une seule fois sous forme de variables CSS (vert olive, vert feuille, doré, crème, anthracite), et ses contrastes respectent la norme d'accessibilité WCAG (≥ 4,5:1). La mise en page est conçue « téléphone d'abord » pour un usage au verger. La carte interactive, réalisée avec la bibliothèque Leaflet et les données OpenStreetMap, affiche chaque verger avec une épingle dont la couleur traduit son niveau de maturité (énumération `NiveauMat`) ; elle propose des filtres par zone, variété et maturité, une vue satellite et une vue en liste de secours (exception E1 du cas « Consulter les informations publiques »). Chaque page dispose d'une aide contextuelle accessible par un bouton permanent.

**Captures d'écran à prendre :**
- La planche de la maquette (palette + 3 logos).
- La page d'accueil complète sur ordinateur.
- La carte avec une fenêtre d'information ouverte, puis en vue satellite.
- Le filtre « Agareb » appliqué (carte centrée), et le message « Aucun résultat ».
- La page d'accueil en mode téléphone, menu ☰ ouvert.
- Le formulaire d'inscription avec des messages d'erreur, puis le bloc de confirmation.
- La fenêtre d'aide « ? ».
