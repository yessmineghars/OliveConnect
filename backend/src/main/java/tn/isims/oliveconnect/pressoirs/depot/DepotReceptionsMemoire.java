package tn.isims.oliveconnect.pressoirs.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;

/** Réalisation en mémoire de DepotReceptions (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotReceptionsMemoire extends DepotMemoire<ReceptionOlives> implements DepotReceptions {
}
