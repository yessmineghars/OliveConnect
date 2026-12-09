package tn.isims.oliveconnect.collectes.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.collectes.modele.Recolte;

/** Réalisation en mémoire de DepotRecoltes (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotRecoltesMemoire extends DepotMemoire<Recolte> implements DepotRecoltes {
}
