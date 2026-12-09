package tn.isims.oliveconnect.collectes.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.collectes.modele.Tournee;

/** Réalisation en mémoire de DepotTournees (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotTourneesMemoire extends DepotMemoire<Tournee> implements DepotTournees {
}
