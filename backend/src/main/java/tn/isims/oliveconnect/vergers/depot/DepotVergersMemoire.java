package tn.isims.oliveconnect.vergers.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.vergers.modele.Verger;

/** Réalisation en mémoire de DepotVergers (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotVergersMemoire extends DepotMemoire<Verger> implements DepotVergers {
}
