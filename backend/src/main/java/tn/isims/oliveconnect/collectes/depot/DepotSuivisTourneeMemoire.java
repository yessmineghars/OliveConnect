package tn.isims.oliveconnect.collectes.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.collectes.modele.SuiviTournee;

/** Réalisation en mémoire de DepotSuivisTournee (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotSuivisTourneeMemoire extends DepotMemoire<SuiviTournee> implements DepotSuivisTournee {
}
