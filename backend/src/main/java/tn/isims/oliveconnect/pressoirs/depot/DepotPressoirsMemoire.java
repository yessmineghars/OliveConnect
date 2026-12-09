package tn.isims.oliveconnect.pressoirs.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;

/** Réalisation en mémoire de DepotPressoirs (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotPressoirsMemoire extends DepotMemoire<Pressoir> implements DepotPressoirs {
}
