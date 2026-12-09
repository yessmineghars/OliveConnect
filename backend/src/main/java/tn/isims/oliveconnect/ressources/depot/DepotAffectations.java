package tn.isims.oliveconnect.ressources.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.ressources.modele.Affectation;

/**
 * Dépôt des affectations.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotAffectations extends Depot<Affectation> {

    /** Affectations d'une ressource. */
    default List<Affectation> rechercherParRessource(Long ressourceId) {
        return filtrer(a -> ressourceId.equals(a.getRessourceId()));
    }

    /** Affectations d'une tournée. */
    default List<Affectation> rechercherParTournee(Long tourneeId) {
        return filtrer(a -> tourneeId.equals(a.getTourneeId()));
    }
}
