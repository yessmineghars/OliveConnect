package tn.isims.oliveconnect.signalements.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.signalements.modele.Signalement;
import tn.isims.oliveconnect.signalements.modele.StatutSignalement;

/**
 * Dépôt des alertes (UML : Signalement).
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotSignalements extends Depot<Signalement> {

    /** Alertes d'un statut. */
    default List<Signalement> rechercherParStatut(StatutSignalement statut) {
        return filtrer(s -> s.getStatut() == statut);
    }

    /** Alertes créées par un agriculteur. */
    default List<Signalement> rechercherParAgriculteur(Long agriculteurId) {
        return filtrer(s -> agriculteurId.equals(s.getAgriculteurId()));
    }
}
