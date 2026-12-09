package tn.isims.oliveconnect.ressources.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.ressources.modele.Materiel;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.StatutRessource;

/**
 * Dépôt des ressources (ouvriers et matériels : polymorphisme).
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotRessources extends Depot<Ressource> {

    /** Ressources d'un statut. */
    default List<Ressource> rechercherParStatut(StatutRessource statut) {
        return filtrer(r -> r.getStatut() == statut);
    }

    /** Les ouvriers seulement. */
    default List<Ressource> listerOuvriers() {
        return filtrer(r -> r instanceof Ouvrier);
    }

    /** Les matériels seulement (tracteurs, bennes, approvisionnements). */
    default List<Ressource> listerMateriels() {
        return filtrer(r -> r instanceof Materiel);
    }
}
