package tn.isims.oliveconnect.pressoirs.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;

/**
 * Dépôt des réceptions d'olives.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotReceptionsBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotReceptions extends Depot<ReceptionOlives> {

    /** Réceptions d'une tournée. */
    List<ReceptionOlives> rechercherParTournee(Long tourneeId);

    /** Réceptions d'un pressoir. */
    List<ReceptionOlives> rechercherParPressoir(Long pressoirId);
}
