package tn.isims.oliveconnect.vergers.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Dépôt des vergers.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotVergersBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotVergers extends Depot<Verger> {

    /** Vergers d'un agriculteur (association « possède »). */
    List<Verger> rechercherParAgriculteur(Long agriculteurId);
}
