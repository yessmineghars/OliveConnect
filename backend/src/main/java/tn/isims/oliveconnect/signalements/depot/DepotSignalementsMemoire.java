package tn.isims.oliveconnect.signalements.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.signalements.modele.Signalement;

/** Réalisation en mémoire de DepotSignalements (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotSignalementsMemoire extends DepotMemoire<Signalement> implements DepotSignalements {
}
