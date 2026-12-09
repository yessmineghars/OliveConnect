# Tests navigateur — Étape 2 (espaces et formulaires)

Ouvrir `http://127.0.0.1:5500/frontend/connexion.html` avec Live Server. Mot de passe de tous les comptes : `olive2026`.
Avant de commencer : bouton « Réinitialiser les données de démonstration ». Cocher chaque ligne réussie.

## Connexion et cadre commun
- [ ] Mauvais mot de passe → « Identifiant ou mot de passe incorrect. »
- [ ] Chaque compte (agri1, agri2, collecte, chef, logistique, pressoir, admin) arrive dans **son** espace avec **son** menu.
- [ ] Premier accès → visite guidée (6 étapes, l'étape 5 montre le bouton « ? ») ; F5 → elle ne revient pas ; « ? » → « Revoir la visite guidée ».
- [ ] Connecté en agri1, taper `admin.html` → renvoi vers `agriculteur.html`. Déconnecté, taper `agriculteur.html` → renvoi vers la connexion.
- [ ] Cloche : nombre de non lues ; ouvrir « Notifications » → le nombre disparaît.
- [ ] Largeur téléphone : menu ☰, fermeture par la zone grise.

## Agriculteur (agri1)
- [ ] Vergers : ajout avec superficie `-2` → erreur ; clic sur la carte → latitude/longitude remplies ; enregistrement → épingle sur la carte.
- [ ] Supprimer « Verger Agareb 1 » → refusé (récolte en cours). Supprimer un verger sans récolte → confirmation puis suppression.
- [ ] Déclarer : date d'hier → erreur ; type Urgente → motif obligatoire ; envoi → détail de la demande affiché.
- [ ] Doublon : récolte planifiée sur « Verger Sakiet Ezzit 1 » le 12/12/2026 → message de doublon.
- [ ] Signaler : clic hors du cercle → « position hors du verger » ; avec photo → photo visible dans « Mes alertes » ; même type sur le même verger → proposition de compléter.
- [ ] Mes récoltes : annulation sur Agareb 1 → refusée (tournée démarrée) ; sur Sakiet Ezzit 1 → « Demande en examen ».
- [ ] agri2 ne voit aucune donnée de agri1.

## Responsable de collecte (collecte)
- [ ] Refus sans motif → erreur ; refus avec motif → statut Refusée, agriculteur notifié.
- [ ] Onglet « Modifications / annulations » : anciennes et nouvelles valeurs ; accepter une annulation → récolte Annulée.
- [ ] Planifier : date pluvieuse → ⚠ et bouton « Utiliser le … » ; ressources indisponibles grisées avec la raison ; bennes trop petites → blocage ; pressoir trop petit → proposition d'un autre.
- [ ] Tournées : modifier une tournée planifiée (retirer un verger, changer la date) ; l'annuler → récoltes « Validées », ressources libérées ; annuler la tournée n°1 (en cours) → refusé.
- [ ] Alertes : prendre en charge, puis décision « récolte urgente » → nouvelle récolte validée dans « Planifier ».
- [ ] Tableau de bord : 4 tuiles, 3 graphiques avec infobulles, « Voir les données ».

## Chef d'équipe (chef)
- [ ] Avancement Agareb 1 à 20 000 kg → « Dépasse la capacité des bennes » ; 6 000 kg + « Récolté » → récolte Récoltée.
- [ ] El Hencha 1 « Non récolté » sans motif → erreur ; avec motif → collecte notifiée.
- [ ] « Départ vers le pressoir » → le pressoir est notifié ; agri1 voit l'étape dans « Mes tournées » (deux onglets : mise à jour automatique).

## Responsable du pressoir (pressoir)
- [ ] Benne B1 à 8 000 kg → « Poids incohérent » ; capacité restante proposée automatiquement.
- [ ] « Non conforme » sans commentaire → erreur ; avec commentaire → collecte notifiée ; bon de réception affiché et imprimable.
- [ ] Toutes les bennes reçues → tournée Terminée ; verger non récolté de nouveau « Validé » chez collecte.
- [ ] Recherche « Benne B1 » ou « 1 » → la tournée est retrouvée.

## Responsable logistique (logistique)
- [ ] Benne avec identifiant 201 → « déjà utilisé » ; capacité 0 → erreur.
- [ ] Indisponibilité sur une ressource affectée à une tournée planifiée → avertissement listant les tournées ; confirmation → collecte notifiée.
- [ ] Sortie de 10 vibreurs (6 en stock) → refusée.
- [ ] Calendrier : cases « T1 », « Indispo » ; filtre par type.

## Administrateur (admin)
- [ ] Valider l'inscription de Youssef Hammami → identifiant + mot de passe provisoire ; se connecter avec ce compte.
- [ ] Créer un compte avec un e-mail existant → erreur ; profil Responsable pressoir sans pressoir → erreur.
- [ ] Désactiver le dernier administrateur → refusé ; désactiver agri2 → agri2 ne peut plus se connecter.
- [ ] Ajouter une variété → visible dans « Déclarer une récolte » (agri1).
- [ ] Journal des opérations : chaque action apparaît.
