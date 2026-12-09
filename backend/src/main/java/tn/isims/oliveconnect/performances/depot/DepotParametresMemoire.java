package tn.isims.oliveconnect.performances.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.performances.modele.Parametres;

/** Réalisation en mémoire de DepotParametres (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotParametresMemoire extends DepotMemoire<Parametres> implements DepotParametres {
}
