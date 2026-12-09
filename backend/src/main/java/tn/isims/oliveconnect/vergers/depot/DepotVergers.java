package tn.isims.oliveconnect.vergers.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Dépôt des vergers.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotVergers extends Depot<Verger> {

    /** Vergers d'un agriculteur (association « possède »). */
    default List<Verger> rechercherParAgriculteur(Long agriculteurId) {
        return filtrer(v -> agriculteurId.equals(v.getAgriculteurId()));
    }
}
