package tn.isims.oliveconnect.collectes.depot;

import java.util.List;
import tn.isims.oliveconnect.collectes.modele.SuiviTournee;
import tn.isims.oliveconnect.commun.Depot;

/**
 * Dépôt de l'historique des tournées.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotSuivisTournee extends Depot<SuiviTournee> {

    /** UML : consulterHistorique(tournee). */
    default List<SuiviTournee> consulterHistorique(Long tourneeId) {
        return filtrer(s -> tourneeId.equals(s.getTourneeId()));
    }
}
