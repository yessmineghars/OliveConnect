# Fiche 06 — XML et XSD dérivés du diagramme de classes

## 1. Objectif de l'étape
L'énoncé (Partie 3, §2.1 à 2.3) demande trois choses :
- des **schémas XSD** qui décrivent les documents XML échangés par OliveConnect ;
- des schémas **cohérents avec le diagramme de classes**, avec une justification de chaque choix ;
- des documents **validés automatiquement**, avec des messages d'erreur explicites.

L'étape 6 construit les schémas, des documents d'exemple corrects et fautifs, et des tests qui prouvent que chaque erreur est détectée.

Les étapes suivantes les utiliseront :
- **étape 7** : Java fabriquera ces documents (sérialisation) et les relira (désérialisation) ;
- **étape 8** : BaseX les stockera ;
- **étape 9** : les systèmes simulés (météo, pressoir) les échangeront.

> **Analogie : le formulaire administratif.**
> - Le **XSD** est le modèle officiel du formulaire : quelles cases, dans quel ordre, ce qu'on a le droit d'y écrire.
> - Le **document XML** est un formulaire rempli.
> - Le **validateur** est le guichetier : il refuse un formulaire où une case obligatoire est vide ou une date mal écrite, et il dit **quelle case** pose problème.

## 2. Ce que nous avons construit

| Fichier (`backend/src/main/resources/xsd/`) | Rôle | Classes UML |
|---|---|---|
| `oliveconnect-types.xsd` | Boîte à outils commune : types simples (identifiant, kilogrammes, hectares, latitude, téléphone…) et **toutes les énumérations** | les 7 énumérations du rapport, plus ⚠ StatutSignalement, DecisionAlerte, StatutDemande, TypeDemandeModification, Gravite, CategorieQualite |
| `vergers.xsd` | Liste des vergers | Verger |
| `recoltes.xsd` | Déclarations de récolte, avec leurs demandes de modification **imbriquées** | Recolte, ⚠ DemandeModification |
| `signalements.xsd` | Alertes terrain, avec leur historique **imbriqué** | Signalement, SuiviSignalement |
| `ressources.xsd` | Ressources et indisponibilités : **héritage** avec `xs:extension` | Ressource (abstraite), Ouvrier, Materiel, Tracteur, Benne, Disponibilite |
| `tournees.xsd` | Tournées, avec leurs affectations (1..*) et leur suivi **imbriqués** | Tournee, Affectation, SuiviTournee |
| `pressoirs.xsd` | Pressoirs et bons de réception | Pressoir, ReceptionOlives |
| `bilan-campagne.xsd` | **Bilan d'une campagne** (exemple de l'énoncé §2.4) : tout dans un seul document, références contrôlées par `xs:key` / `xs:keyref` | toutes les classes ci-dessus |
| `meteo.xsd` | Document **reçu** du service météo / des capteurs de maturité (acteur secondaire simulé) | PrevisionMeteo, Verger.niveauMaturite |
| `capacite-pressoir.xsd` | Document **reçu** du système d'un pressoir | Pressoir.capaciteDisponibleKg |
| `rapport-rendements.xsd` | **Rapport des rendements** (exemple de l'énoncé §2.4) | Indicateurs (tableau de bord) |

Fichiers de test :
- `backend/src/test/resources/xml/` contient 20 documents : pour chaque schéma, un `…-valide.xml` et un `…-invalide.xml` avec 4 erreurs commentées.
- `backend/src/test/java/…/echangesxml/SchemasXsdTest.java` contient 20 tests, et la suite complète passe à **112 tests**.
- `tests/junit/etape-06.md` est la liste des tests.

## 3. Définitions

| Terme | Définition | Analogie | Exemple OliveConnect |
|---|---|---|---|
| **XML** | Format de texte où chaque donnée est rangée entre des **balises** `<nom>…</nom>`, imbriquées comme des boîtes. | Des boîtes étiquetées rangées dans d'autres boîtes. | `<verger id="1"><nom>Verger Sakiet Ezzit 1</nom>…</verger>` |
| **XSD** (XML Schema Definition) | Document qui décrit la forme autorisée d'un XML : éléments, ordre, types, valeurs permises. | Le modèle officiel d'un formulaire. | `vergers.xsd` |
| **Valide / bien formé** | *Bien formé* : les balises sont correctement fermées. *Valide* : bien formé **et** conforme au schéma. | Une lettre lisible, contre une lettre qui respecte le modèle administratif. | `vergers-invalide.xml` est bien formé, mais pas valide. |
| **Espace de noms** (namespace) | Adresse unique qui dit « ces balises appartiennent à OliveConnect » : `http://www.isims.tn/oliveconnect`. | Un nom de famille : deux « Ali » ne se confondent pas s'ils n'ont pas le même nom. | Un `<nom>` d'OliveConnect ne se confond pas avec le `<nom>` d'un autre système. |
| **Élément / attribut** | Élément : `<surface>4.5</surface>`. Attribut : `id="1"`, écrit dans la balise. | Le contenu d'une boîte / l'étiquette collée dessus. | Nous mettons **les identifiants et les références en attributs**, les données en éléments. |
| **Type simple** | Une valeur sans balise à l'intérieur, avec des **facettes** (règles) : minimum, maximum, longueur, motif. | Une case à remplir avec une consigne : « nombre positif ». | `Hectares` : décimal > 0 ; `Telephone` : 8 chiffres. |
| **Type complexe** | Une valeur qui contient d'autres éléments et/ou des attributs. | Un formulaire entier. | `VergerType`, `TourneeType`. |
| **`xs:sequence`** | Les éléments enfants doivent venir **dans cet ordre**. | Les cases d'un formulaire, dans l'ordre imprimé. | `nom` puis `localisation` puis `latitude`… |
| **`minOccurs` / `maxOccurs`** | Combien de fois un élément peut apparaître (0 = facultatif, `unbounded` = sans limite). | « Joindre au moins une pièce justificative. » | `affectation` : `minOccurs="1" maxOccurs="unbounded"` (1..*). |
| **`xs:enumeration`** | Liste fermée des valeurs permises. | Une case à cocher parmi des choix imprimés. | `StatutRecolte` : EN_ATTENTE, VALIDEE… |
| **`xs:extension`** | Un type reprend **tous** les éléments d'un autre type et en ajoute à la fin. | Un formulaire « tracteur » = le formulaire « matériel » + une case « modèle ». | `TracteurType` étend `MaterielType`, qui étend `RessourceType`. |
| **`abstract="true"`** | Type qu'on ne peut pas utiliser directement, seulement à travers ses types dérivés. | Le mot « véhicule » : on achète une voiture ou un camion, jamais un « véhicule » tout court. | `RessourceType`, comme la classe abstraite Ressource. |
| **`xs:key` / `xs:keyref`** | `key` : cette valeur est **unique** dans le document. `keyref` : cette référence doit **correspondre à une clé** existante. | Clé primaire et clé étrangère d'une base de données. | `recolte/@vergerRef` doit être l'`id` d'un `<verger>` du bilan. |
| **`xs:unique`** | Comme `key`, mais la valeur peut manquer. | Un numéro de téléphone : facultatif, mais jamais partagé par deux personnes. | Une seule prévision météo par jour. |
| **`xs:include`** | Un schéma reprend les définitions d'un autre schéma du même espace de noms. | Agrafer la page « types communs » à chaque formulaire. | Tous les schémas incluent `oliveconnect-types.xsd`. |
| **Validateur** | Programme qui compare un XML à son XSD et liste les erreurs. Java en contient un : `javax.xml.validation`. | Le guichetier. | `SchemasXsdTest.valider(schéma, document)`. |

## 4. Comment ça marche

### L'organisation des schémas

```mermaid
flowchart LR
  T[oliveconnect-types.xsd<br/>types simples + énumérations]
  T --> V[vergers.xsd]
  T --> R[recoltes.xsd]
  T --> S[signalements.xsd]
  T --> Res[ressources.xsd]
  T --> To[tournees.xsd]
  T --> P[pressoirs.xsd]
  T --> M[meteo.xsd]
  T --> C[capacite-pressoir.xsd]
  T --> RR[rapport-rendements.xsd]
  V & Res & P & To & R --> B[bilan-campagne.xsd<br/>+ xs:key / xs:keyref]
```

### La validation dans le test

```
document XML ──► Validator (javax.xml.validation) ◄── schéma XSD
                     │
                     ├── aucune erreur → le document est accepté
                     └── erreurs → « ligne 12 : La valeur '150' … maxInclusive '100' … PourcentageEntier »
```

- Le validateur s'arrête normalement à la **première** erreur.
- Notre `ErrorHandler` les **collecte toutes**, avec le numéro de ligne, comme le demande l'énoncé (« messages d'erreur explicites »).
- Le JDK écrit ces messages en français.

### Ce que XSD ne sait PAS faire
XSD 1.0 contrôle chaque valeur **seule**. Il ne sait pas exprimer une règle qui relie deux champs, par exemple :
- « une récolte URGENTE doit avoir un motif » ;
- « la date de fin est après la date de début » ;
- « on ne passe pas de RECOLTEE à EN_ATTENTE ».

Ces règles restent dans le code Java (Gestionnaires, énumérations `CycleDeVie`). XSD garantit la **forme** du document, Java garantit le **sens**.

## 5. Lien avec la conception UML

### Tableau de correspondance UML → XML (à mettre dans le rapport, §2.2 de l'énoncé)

| Concept UML | Représentation XML choisie | Exemple OliveConnect | Justification |
|---|---|---|---|
| Classe | `xs:complexType` nommé `<Classe>Type` + un élément | `VergerType`, `<verger>` | Un type nommé est réutilisable : `VergerType` sert dans `vergers.xsd` **et** dans le bilan. |
| Attribut (identifiant) | Attribut XML `id`, type `Identifiant` (entier ≥ 1) | `<verger id="1">` | L'identifiant décrit l'objet, il n'en est pas une donnée : c'est une étiquette. |
| Attribut (donnée) | Élément enfant, type simple avec facettes | `<surface>4.5</surface>` (`Hectares` > 0) | Un élément peut être facultatif, ordonné et documenté ; les facettes reprennent les contraintes du diagramme. |
| Attribut facultatif | `minOccurs="0"` | `motifRefus`, `photo`, `dateMiseAJour` | La valeur n'existe qu'à un certain moment du cycle de vie. |
| Énumération | `xs:simpleType` + `xs:enumeration` | `StatutRecolte`, `NiveauMat`, `StatutRessource`… | Mêmes valeurs que les énumérations Java : un statut inconnu est refusé. |
| Association simple | Attribut `…Ref` contenant l'identifiant de l'objet lié | `recolte/@vergerRef`, `tournee/@pressoirRef` | Comme en Java (`Recolte.vergerId`) : on ne recopie pas le verger dans chaque récolte. |
| Multiplicité 0..1 d'une association | Attribut `use="optional"` | `recolte/@tourneeRef` | Une récolte en attente n'a pas encore de tournée. |
| Association contrôlée | `xs:key` + `xs:keyref` | Bilan : `vergerRef` → `verger/@id` | Dans un même document, le schéma vérifie que la référence pointe vers un objet présent (clé étrangère). |
| Composition (◆) | **Imbrication** : la partie est rangée dans le tout | `<tournee><affectation/>…</tournee>`, `<signalement><suivi/>…</signalement>` | La partie n'existe pas sans le tout ; son `…Ref` vers le tout devient inutile. |
| Multiplicité d'une composition | `minOccurs` / `maxOccurs` | `affectation` : 1..unbounded ; `suivi` : 0..unbounded | Reprend les multiplicités du diagramme (Tournée 1..* Affectations, comme l'exemple de l'énoncé). |
| Héritage | `xs:complexContent` + `xs:extension base="…"` | `OuvrierType`, `MaterielType` ← `RessourceType` ; `TracteurType`, `BenneType` ← `MaterielType` | Les éléments du parent viennent d'abord, puis ceux du fils, comme `extends` en Java. |
| Classe abstraite | `abstract="true"` | `RessourceType` | Aucun élément ne peut être une « ressource » tout court. |
| Polymorphisme (une liste de ressources variées) | `xs:group` + `xs:choice` | groupe `UneRessource` : `ouvrier` \| `materiel` \| `tracteur` \| `benne` | Un document mélange les 4 classes concrètes ; chaque balise dit quelle classe c'est. |
| Unicité | `xs:key` (ou `xs:unique`) | `cleVerger`, `cleRessource`, `unJourUnePrevision` | Deux objets du document ne peuvent pas avoir le même identifiant. |
| Paquetage | Un fichier XSD par paquetage, même espace de noms, `xs:include` | `vergers.xsd`, `ressources.xsd`… | Même découpage que le diagramme de paquetages. |

### ⚠ Écarts à reporter dans les diagrammes (ou à corriger à l'étape 7)

**Énumérations plus strictes que le code Java**
- `Gravite` (Faible, Moyenne, Élevée) : en Java, c'est un simple `String`. L'écran ne propose que ces trois valeurs. ⚠ Il faut ajouter cette énumération au diagramme, ou laisser un texte libre (décision à prendre ensemble à l'étape 7).
- `CategorieQualite` (Extra, Première, Seconde) : même situation pour `ReceptionOlives.qualite`.
- `Signalement.decision` utilise l'énumération `DecisionAlerte`, car le code n'y enregistre que ces 4 valeurs.

**Composition et références**
- `DemandeModification` est **imbriquée** dans `Recolte`, comme une composition. Dans le diagramme, c'est une association simple : il faudrait la dessiner en composition (◆).
- Les types d'échange externes `PrevisionMeteo` et `mesureMaturite` ne sont pas des classes du diagramme. Une mesure de maturité met à jour `Verger.niveauMaturite` (décision 1 : pas de classe MesureMaturite).

**Données de démonstration à aligner**
- La réception n°1 a l'état sanitaire « Bon », alors que l'écran propose « Sain / Légèrement abîmé / Abîmé ». `etatSanitaire` reste donc un texte libre dans le schéma. À aligner à l'étape 7.

**Ce qui n'est pas dans les schémas**
- Les **utilisateurs** ne sont jamais exportés : ils ont des mots de passe chiffrés et des données personnelles. Les références vers eux (`agriculteurRef`, `chefEquipeRef`…) ne sont donc pas contrôlées par `xs:keyref`.

## 6. Commandes utilisées

| Commande | Rôle |
|---|---|
| `.\mvnw test -Dtest=SchemasXsdTest` (dans `backend/`) | Lancer seulement les 20 tests de schémas. Les erreurs trouvées s'affichent dans le terminal. |
| `.\mvnw test` | Lancer les 112 tests du projet. |
| `git status` / `git add` / `git commit` / `git push` | Publier l'étape (tu les tapes toi-même). |

## 7. Erreurs rencontrées et solutions

| Erreur | Cause | Solution |
|---|---|---|
| « Error 404 » sur la page admin | Le serveur avait démarré à 18 h 35, **avant** l'ajout de `/api/annuaire` et `/api/indicateurs` (19 h 08). | Arrêter avec `Ctrl+C`, puis relancer `.\mvnw spring-boot:run`. **Tout changement Java demande un redémarrage.** |
| « Live Server ne marche plus » | Depuis l'étape 5, les pages demandent leurs données à l'API Java ; Live Server ne sait servir que des fichiers. | Toujours ouvrir http://localhost:8081 après avoir lancé le serveur dans `backend/`. |
| (prévue) Nom de clé déjà utilisé | `bilan-campagne.xsd` inclut `vergers.xsd`, qui définit déjà la clé `cleVerger` ; deux contraintes ne peuvent pas porter le même nom. | Les clés du bilan sont préfixées : `bilanCleVerger`, `bilanRefRecolteVerger`… |
| (prévue) Un `xs:key` ne trouve rien | Le `selector` est un chemin XPath : sans le préfixe `oc:`, il cherche des balises **sans** espace de noms. | Déclarer `xmlns:oc="http://www.isims.tn/oliveconnect"` et écrire `oc:verger`. |

## 8. Questions de compréhension

1. **Pourquoi l'identifiant est-il un attribut et pas un élément ?**
   Parce que c'est une **étiquette** qui désigne l'objet, pas une donnée qui le décrit. C'est aussi ce qui permet de l'utiliser facilement dans `xs:key` (`@id`).

2. **Que se passerait-il si `tourneeRef` devenait `use="required"` ?**
   Les récoltes 1 et 2 de l'exemple (EN_ATTENTE) seraient refusées. Or, d'après le diagramme d'états, une récolte n'a pas de tournée avant d'être planifiée. Le schéma contredirait donc le cycle de vie : il refuserait des documents corrects.

3. **Pourquoi le suivi d'une alerte est-il imbriqué, alors que la réception n'est pas imbriquée dans le pressoir ?**
   Un suivi n'a aucun sens sans son alerte : c'est une **composition**. Une réception relie trois objets (tournée, benne, pressoir), et aucun ne la « possède » plus que les autres : c'est une **association**. On utilise donc des références.

4. **Que se passerait-il si on écrivait `<modele>` avant `<reference>` dans un `<tracteur>` ?**
   Le document serait refusé. Avec `xs:extension`, la séquence du fils est **ajoutée après** celle du parent : nom, statut (Ressource), puis reference, typeMateriel, quantite (Materiel), puis modele (Tracteur). Le test `ressourcesInvalide` le vérifie.

5. **Pourquoi valider en XSD si Java contrôle déjà tout ?**
   Les documents XML viennent aussi de **l'extérieur** (service météo, pressoir), écrits par d'autres programmes. Le XSD est un contrat que les deux côtés peuvent lire. On rejette un mauvais document **avant** de le charger dans la base. Java reste nécessaire pour les règles qui relient plusieurs champs.

**Exercice** : dans `meteo.xsd`, ajoute à `PrevisionMeteoType` un élément **facultatif** `temperatureMax` de type `xs:decimal`, placé après `pluieMm`.
1. Ajoute `<temperatureMax>18.5</temperatureMax>` à une prévision de `meteo-valide.xml`, puis vérifie que les tests restent verts.
2. Place cette balise **après** `<libelle>` : que dit le test ?

## 9. Pour le rapport et la soutenance

**Texte proposé** :
> « Les structures XML sont dérivées du diagramme de classes détaillé. Chaque paquetage a son schéma XSD, et tous partagent un fichier de types communs : identifiants, quantités, coordonnées et énumérations des statuts. Chaque classe devient un type complexe. Les attributs deviennent des éléments typés, avec des facettes : bornes, longueur, motif. Les identifiants deviennent des attributs. Les associations deviennent des références (`vergerRef`, `pressoirRef`), contrôlées par `xs:key`/`xs:keyref` quand les deux objets sont dans le même document, comme dans le bilan de campagne. Les compositions sont représentées par imbrication : une tournée contient ses affectations (1..*), une alerte son historique. L'héritage Ressource → Ouvrier, Matériel → Tracteur, Benne utilise `xs:extension` à partir d'un type abstrait. Onze schémas couvrent les données internes, deux documents externes (météo et maturité, capacité d'un pressoir) et deux documents produits (bilan de campagne, rapport de rendements). Pour chaque schéma, un document valide et un document comportant quatre erreurs volontaires sont vérifiés par des tests JUnit, au moyen du validateur standard de Java ; chaque erreur est signalée avec sa ligne et un message explicite. »

**Phrase pour le jury** : « Le XSD garantit la forme du document, Java garantit le sens. Une récolte urgente sans motif est un document bien formé, mais c'est le gestionnaire Java qui la refuse. »

**Captures à prendre** :
1. `ressources.xsd` ouvert à côté du diagramme de classes : l'héritage Ressource → Materiel → Tracteur avec `xs:extension`.
2. `tournees-valide.xml` : une tournée qui contient ses affectations (composition).
3. Le terminal de `.\mvnw test -Dtest=SchemasXsdTest` : les messages `ligne N : …` des documents fautifs, puis `Tests run: 20, Failures: 0`.
4. `bilan-campagne-invalide.xml` à côté de ses 4 erreurs `keyref` : « La clé 'bilanRefRecolteVerger' ayant la valeur '99' est introuvable ».
5. Le tableau de correspondance UML → XML (rubrique 5) recopié dans le rapport.
