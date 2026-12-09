package tn.isims.oliveconnect.comptes.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;

/** Réalisation en mémoire de DepotUtilisateurs (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotUtilisateursMemoire extends DepotMemoire<Utilisateur> implements DepotUtilisateurs {
}
