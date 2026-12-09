package tn.isims.oliveconnect.signalements.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.signalements.modele.SuiviSignalement;

/** Réalisation en mémoire de DepotSuivisSignalement (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotSuivisSignalementMemoire extends DepotMemoire<SuiviSignalement> implements DepotSuivisSignalement {
}
