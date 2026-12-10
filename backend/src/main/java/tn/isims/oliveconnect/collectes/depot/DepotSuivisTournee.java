package tn.isims.oliveconnect.collectes.depot;

import java.util.List;
import tn.isims.oliveconnect.collectes.modele.SuiviTournee;
import tn.isims.oliveconnect.commun.Depot;

/**
 * Dépôt de l'historique des tournées.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotSuivisTourneeBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotSuivisTournee extends Depot<SuiviTournee> {

    /** UML : consulterHistorique(tournee). */
    List<SuiviTournee> consulterHistorique(Long tourneeId);
}
