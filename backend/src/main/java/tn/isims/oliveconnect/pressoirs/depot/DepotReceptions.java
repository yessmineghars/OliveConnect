package tn.isims.oliveconnect.pressoirs.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;

/**
 * Dépôt des réceptions d'olives.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotReceptions extends Depot<ReceptionOlives> {

    /** Réceptions d'une tournée. */
    default List<ReceptionOlives> rechercherParTournee(Long tourneeId) {
        return filtrer(r -> tourneeId.equals(r.getTourneeId()));
    }

    /** Réceptions d'un pressoir. */
    default List<ReceptionOlives> rechercherParPressoir(Long pressoirId) {
        return filtrer(r -> pressoirId.equals(r.getPressoirId()));
    }
}
