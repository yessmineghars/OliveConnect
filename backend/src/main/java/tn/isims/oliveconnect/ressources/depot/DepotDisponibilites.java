package tn.isims.oliveconnect.ressources.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.ressources.modele.Disponibilite;

/**
 * Dépôt des périodes d'indisponibilité.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotDisponibilites extends Depot<Disponibilite> {

    /** Indisponibilités d'une ressource. */
    default List<Disponibilite> rechercherParRessource(Long ressourceId) {
        return filtrer(d -> ressourceId.equals(d.getRessourceId()));
    }
}
