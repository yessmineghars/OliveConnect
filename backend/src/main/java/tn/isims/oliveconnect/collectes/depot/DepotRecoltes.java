package tn.isims.oliveconnect.collectes.depot;

import java.util.List;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.commun.Depot;

/**
 * Dépôt des récoltes.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotRecoltes extends Depot<Recolte> {

    /** UML : rechercherParStatut(statut). */
    default List<Recolte> rechercherParStatut(StatutRecolte statut) {
        return filtrer(r -> r.getStatut() == statut);
    }

    /** Récoltes déclarées par un agriculteur. */
    default List<Recolte> rechercherParAgriculteur(Long agriculteurId) {
        return filtrer(r -> agriculteurId.equals(r.getAgriculteurId()));
    }

    /** Récoltes d'un verger. */
    default List<Recolte> rechercherParVerger(Long vergerId) {
        return filtrer(r -> vergerId.equals(r.getVergerId()));
    }

    /** Récoltes regroupées dans une tournée. */
    default List<Recolte> rechercherParTournee(Long tourneeId) {
        return filtrer(r -> tourneeId.equals(r.getTourneeId()));
    }
}
