# Fiche 00 — Environnement de travail et dépôt GitHub

## 1. Objectif de l'étape
Préparer l'« atelier » avant de construire OliveConnect : vérifier les outils (Java, Git, VS Code et ses extensions) et créer un dépôt Git relié à GitHub. À partir de maintenant, chaque étape du projet est enregistrée et partagée avec l'équipe.

## 2. Ce que nous avons construit
| Fichier | Rôle |
|---|---|
| `CLAUDE.md` | Mémoire du projet : règles de travail, choix techniques, décisions de conception (noms du rapport, écarts à reporter dans les diagrammes), plan des étapes. |
| `PROGRESSION.md` | Tableau de bord des 12 étapes (à faire / en cours / validée). |
| `README.md` | Page de présentation du projet, affichée en premier sur GitHub. |
| `.gitignore` | Liste des fichiers que Git ne doit jamais enregistrer (fichiers compilés, journaux, secrets). |
| `docs/` | Énoncé, rapport et fiches de compréhension. |
| `docs/fiches/00-environnement-et-github.md` | Cette fiche. |

## 3. Définitions
| Notion | Définition simple | Analogie | Exemple OliveConnect |
|---|---|---|---|
| **JDK** (Java Development Kit) | Boîte à outils pour compiler et exécuter des programmes Java. | La cuisine équipée sans laquelle on ne peut pas cuisiner. | Le JDK 17 servira à lancer le serveur OliveConnect (étape 3). |
| **LTS** (Long Term Support) | Version maintenue (corrections de sécurité) pendant de longues années. | Une voiture dont le constructeur garantit les pièces pendant 8 ans. | Java 17 est LTS : un choix stable pour le projet. |
| **Extension VS Code** | Module ajouté à VS Code pour lui donner une nouvelle capacité. | Une application qu'on installe sur son téléphone. | « XML (Red Hat) » soulignera les erreurs XSD à l'étape 6. |
| **Git** | Logiciel qui enregistre l'historique des versions d'un projet. | Un appareil photo qui prend une photo du projet à chaque étape. | Chaque étape d'OliveConnect = au moins une photo. |
| **Dépôt** (repository) | Le dossier du projet + tout son historique (dossier caché `.git`). | Un classeur qui garde toutes les versions d'un document. | `OliveConnectF` sur ton PC ; `yessmineghars/OliveConnect` sur GitHub. |
| **Commit** | Une « photo » enregistrée du projet, avec un message, une date et un auteur. | Une page datée et signée dans un journal de bord. | « Étape 0 : environnement et dépôt GitHub ». |
| **Zone de préparation** (`git add`) | L'endroit où l'on choisit ce qui entrera dans le prochain commit. | Le panier avant de passer à la caisse. | `git add .` met tous les nouveaux fichiers dans le panier. |
| **Branche** | Une ligne d'historique. `main` est la ligne principale. | Le fil principal d'une histoire ; une autre branche serait une version alternative. | Tout notre travail est sur `main`. |
| **GitHub** | Site web qui héberge des dépôts Git en ligne. | Un « Google Drive » spécialisé pour le code, avec l'historique. | https://github.com/yessmineghars/OliveConnect |
| **Remote / origin** | L'adresse du dépôt distant. `origin` est son surnom habituel. | Le carnet d'adresses : « origin » = l'adresse de GitHub. | `git remote add origin https://github.com/yessmineghars/OliveConnect.git` |
| **Push** | Envoyer ses commits locaux vers GitHub. | Poster le classeur pour que l'équipe reçoive les nouvelles pages. | `git push` après chaque étape. |
| **Clone / Pull** | `clone` : copier un dépôt GitHub sur son PC (une fois). `pull` : récupérer les nouveautés. | Photocopier le classeur, puis recevoir les nouvelles pages. | Tes coéquipiers feront `git clone` puis `git pull`. |
| **.gitignore** | Liste des fichiers à ne jamais enregistrer. | La liste « à ne pas mettre dans la valise ». | Le dossier `target/` (Java compilé) est ignoré. |

## 4. Comment ça marche
Le chemin d'une modification, du PC jusqu'à GitHub :

```mermaid
flowchart LR
    A[Fichiers modifiés<br/>dans VS Code] -->|git add| B[Zone de préparation<br/>le panier]
    B -->|git commit -m| C[Historique local<br/>dossier .git]
    C -->|git push| D[GitHub<br/>yessmineghars/OliveConnect]
    D -->|git clone / git pull| E[PC des coéquipiers]
```

**Comment tes coéquipiers rejoignent le dépôt :**
1. Sur GitHub : *Settings → Collaborators → Add people*, puis saisir leur pseudo GitHub.
2. Ils acceptent l'invitation (reçue par e-mail).
3. Sur leur PC : `git clone https://github.com/yessmineghars/OliveConnect.git`.
4. Règle d'équipe : toujours faire `git pull` **avant** de commencer à travailler, et `git push` **après** un commit, pour éviter les conflits (deux personnes qui modifient la même ligne).

## 5. Lien avec la conception UML
- Aucune classe n'est codée à cette étape.
- Le dépôt suit la démarche du **Processus Unifié** du rapport (section 1.5) : un développement itératif et incrémental. Chaque étape = un incrément visible dans l'historique Git.
- `CLAUDE.md` liste les **écarts entre le rapport et le code** à corriger dans les diagrammes (points ⚠), en particulier : StatutSignalement, l'état ANNULEE de la récolte, les attributs ajoutés (latitude/longitude, variété du verger…), et l'architecture simplifiée (BaseX seule base, simulateurs en Java).

## 6. Commandes utilisées
| Commande | À quoi elle sert |
|---|---|
| `java -version` | Afficher la version de Java installée (ici 17). |
| `git --version` | Vérifier que Git est installé. |
| `git config --global user.name "…"` / `user.email "…"` | Indiquer à Git qui signe les commits (déjà fait sur ce PC). |
| `code --install-extension <id>` | Installer une extension VS Code en ligne de commande. |
| `git init -b main` | Transformer le dossier en dépôt Git, avec une branche principale `main`. |
| `git status` | Voir l'état : fichiers nouveaux, modifiés, prêts à être enregistrés. |
| `git add .` | Mettre tous les changements dans la zone de préparation. |
| `git commit -m "message"` | Enregistrer une photo du projet avec un message. |
| `git remote add origin <url>` | Relier le dépôt local au dépôt GitHub (une seule fois). |
| `git push -u origin main` | Envoyer les commits vers GitHub. `-u` mémorise la destination : ensuite, `git push` suffit. |

## 7. Erreurs rencontrées et solutions
| Problème | Cause | Solution |
|---|---|---|
| L'installation des extensions VS Code est très lente. | Connexion Internet lente. | Laisser l'installation tourner en arrière-plan, puis vérifier avec `code --list-extensions`. |
| `git push` refusé : `! [rejected] main -> main (fetch first)`. | Le dépôt GitHub n'était pas vide : il contenait déjà 2 commits (un `README.md` et le modèle Enterprise Architect `OliveConnect.eap`). Deux historiques séparés existaient, et Git refuse d'écraser celui de GitHub. | Récupérer et fusionner : `git pull --no-rebase --allow-unrelated-histories --no-edit origin main`. **Ne jamais forcer** (`git push --force`) : on aurait perdu le fichier `.eap`. |
| `CONFLICT (add/add): Merge conflict in README.md` | Les deux historiques avaient chacun créé un `README.md` différent ; Git ne sait pas lequel garder. | Ouvrir le fichier, choisir le contenu à garder entre `<<<<<<< HEAD`, `=======` et `>>>>>>>`, **supprimer les marqueurs**, puis `git add README.md` et `git commit`. |

## 8. Questions de compréhension
1. **Quelle est la différence entre un commit et un push ?**
   Un commit enregistre une « photo » du projet **sur ton PC seulement** (dans le dossier `.git`). Un push **envoie** ces commits vers GitHub, pour que l'équipe les reçoive. On peut faire plusieurs commits avant un seul push.
2. **À quoi sert le fichier `.gitignore` ?**
   Il liste les fichiers que Git ne doit jamais enregistrer. Exemple : un fichier `.env` contenant des mots de passe. Une fois publié sur GitHub, un secret peut être copié, même si on le supprime ensuite (il reste dans l'historique). Autre exemple : le dossier `target/`, inutile à publier car il se recrée à la compilation.
3. **Que se passerait-il si tu faisais `git commit` sans `git add` avant ?**
   Rien ne serait enregistré : Git répond « nothing added to commit » (rien dans le panier). Le commit ne prend que ce qui a été mis dans la zone de préparation.
4. **Que se passerait-il si deux personnes modifiaient la même ligne puis faisaient un push ?**
   Le premier push passe. Le second est **refusé** (`rejected … fetch first`), exactement comme à l'étape 0. La seconde personne doit faire `git pull` ; Git signale alors un **conflit** (marqueurs `<<<<<<<`, `=======`, `>>>>>>>`). Elle choisit la bonne version, supprime les marqueurs, puis fait `git add`, `git commit` et `git push`.
5. **Pourquoi un dépôt privé ?**
   Le travail est évalué **de manière compétitive** (énoncé, page 1). Un dépôt public permettrait à d'autres groupes de copier la conception et le code. En privé, seuls les membres invités (et les professeurs si on les invite) y ont accès.

**Exercice réalisé :** section « Équipe » ajoutée au README, puis `git add README.md`, `git commit -m "Ajout de l'équipe dans le README"` et `git push` (commit `aa04aa1`).

## 9. Pour le rapport et la soutenance
**À écrire dans le chapitre « Conception, implémentation et tests » (section Environnement de travail) :**
> L'environnement de développement repose sur Java 17 (LTS, Eclipse Temurin), Visual Studio Code (extensions Java, Spring Boot, XML de Red Hat, Live Server) et Git pour la gestion des versions. Le code est hébergé sur un dépôt GitHub privé partagé entre les membres du groupe. Chaque itération du Processus Unifié correspond à un ou plusieurs commits, ce qui rend l'évolution du projet traçable.

Tu peux y ajouter un tableau « Outil – Version – Rôle ».

**Captures d'écran à prendre :**
- La page GitHub du dépôt après le premier push (liste des fichiers + README).
- L'onglet *Commits* de GitHub (historique).
- La liste des extensions installées dans VS Code.
