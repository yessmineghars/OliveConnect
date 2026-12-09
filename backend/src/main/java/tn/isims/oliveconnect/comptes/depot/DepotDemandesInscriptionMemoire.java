package tn.isims.oliveconnect.comptes.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.comptes.modele.DemandeInscription;

/** Réalisation en mémoire de DepotDemandesInscription (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotDemandesInscriptionMemoire extends DepotMemoire<DemandeInscription> implements DepotDemandesInscription {
}
