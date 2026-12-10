package tn.isims.oliveconnect.signalements.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.signalements.modele.Signalement;
import tn.isims.oliveconnect.signalements.modele.StatutSignalement;

/**
 * Dépôt des alertes (UML : Signalement).
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotSignalementsBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotSignalements extends Depot<Signalement> {

    /** Alertes d'un statut. */
    List<Signalement> rechercherParStatut(StatutSignalement statut);

    /** Alertes créées par un agriculteur. */
    List<Signalement> rechercherParAgriculteur(Long agriculteurId);
}
