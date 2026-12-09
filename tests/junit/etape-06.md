# Tests de l'étape 6 — schémas XSD

Toutes les commandes se tapent dans un terminal ouvert dans le dossier `backend/`.
Le serveur n'a **pas** besoin d'être démarré.

## A. Tests automatiques (JUnit)

| # | Commande | Résultat attendu |
|---|---|---|
| 1 | `.\mvnw test -Dtest=SchemasXsdTest` | `Tests run: 20, Failures: 0, Errors: 0`. |
| 2 | Même commande, en lisant le terminal | Les erreurs des documents fautifs s'affichent : `ligne N : cvc-...`. Il y en a 4 par document fautif, et chacune est expliquée par un commentaire dans le fichier XML. |
| 3 | `.\mvnw test` | `Tests run: 112, Failures: 0` (92 tests des étapes 3 à 5 + 20 tests de schémas). |

### Ce que vérifient les 20 tests

| Schéma | Document valide | Document fautif : les 4 erreurs à détecter |
|---|---|---|
| `vergers.xsd` | 2 vergers | surface négative · maturité `PRESQUE_MUR` · id en double (`xs:key`) · localisation manquante |
| `recoltes.xsd` | 3 récoltes + 1 demande imbriquée | `vergerRef` absent · avancement 150 · date `10/12/2026` · statut `OUBLIEE` |
| `signalements.xsd` | 2 alertes + 1 suivi imbriqué | gravité `Catastrophique` · latitude 134 · décision `ARROSER` · suivi sans commentaire |
| `ressources.xsd` | 5 ressources (les 4 classes concrètes) + 2 indisponibilités | téléphone à 7 chiffres · élément du fils avant ceux du parent · benne sans capacité · indisponibilité d'une ressource inconnue (`xs:keyref`) |
| `tournees.xsd` | tournées 1 et 2 avec affectations et suivis | `pressoirRef` absent · créneau 3 · affectation en double · tournée sans affectation (1..*) |
| `pressoirs.xsd` | 3 pressoirs + 1 réception | pressoir inconnu (`xs:keyref`) · qualité `Excellente` · impuretés 120 % · poids manquant |
| `bilan-campagne.xsd` | tournées 1-2 avec vergers, ressources, pressoir, récoltes, réception | pressoir 2 absent · ressource 77 absente · verger 99 absent · `benneRef` qui désigne un tracteur |
| `meteo.xsd` | 5 prévisions + 2 mesures de maturité | `source` absent · deux prévisions le même jour (`xs:unique`) · pluie négative · maturité `VERT` |
| `capacite-pressoir.xsd` | capacité du Pressoir Centre | `pressoirRef` absent · date `hier` · capacité négative · élément inconnu `capaciteMax` |
| `rapport-rendements.xsd` | chiffres du tableau de bord | campagne `2026` · total manquant · rendement `beaucoup` · surface nulle |

## B. Test « à la main » (pour comprendre)

1. Ouvre `backend/src/test/resources/xml/tournees-valide.xml`.
2. Supprime les 5 lignes `<affectation …>…</affectation>` de la tournée 1, puis enregistre.
3. Relance la commande 1 : le test `documentsValides` échoue, avec un message du genre « Le contenu de l'élément 'tournee' n'est pas complet… 'affectation' est attendu ».
4. Fais **Ctrl+Z** pour remettre le fichier, enregistre, puis relance : tout redevient vert.
