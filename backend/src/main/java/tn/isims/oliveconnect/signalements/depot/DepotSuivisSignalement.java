package tn.isims.oliveconnect.signalements.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.signalements.modele.SuiviSignalement;

/**
 * Dépôt de l'historique des alertes.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotSuivisSignalementBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotSuivisSignalement extends Depot<SuiviSignalement> {

    /** Historique d'une alerte. */
    List<SuiviSignalement> consulterHistorique(Long signalementId);
}
