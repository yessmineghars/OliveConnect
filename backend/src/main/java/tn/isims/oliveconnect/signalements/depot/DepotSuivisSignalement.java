package tn.isims.oliveconnect.signalements.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.signalements.modele.SuiviSignalement;

/**
 * Dépôt de l'historique des alertes.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotSuivisSignalement extends Depot<SuiviSignalement> {

    /** Historique d'une alerte. */
    default List<SuiviSignalement> consulterHistorique(Long signalementId) {
        return filtrer(s -> signalementId.equals(s.getSignalementId()));
    }
}
