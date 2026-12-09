package tn.isims.oliveconnect.ressources.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.ressources.modele.Disponibilite;

/** Réalisation en mémoire de DepotDisponibilites (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotDisponibilitesMemoire extends DepotMemoire<Disponibilite> implements DepotDisponibilites {
}
