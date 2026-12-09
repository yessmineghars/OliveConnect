package tn.isims.oliveconnect.ressources.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.ressources.modele.Ressource;

/** Réalisation en mémoire de DepotRessources (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotRessourcesMemoire extends DepotMemoire<Ressource> implements DepotRessources {
}
