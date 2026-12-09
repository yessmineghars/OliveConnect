package tn.isims.oliveconnect.collectes.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.collectes.modele.DemandeModification;

/** Réalisation en mémoire de DepotDemandesModification (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotDemandesModificationMemoire extends DepotMemoire<DemandeModification> implements DepotDemandesModification {
}
