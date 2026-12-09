package tn.isims.oliveconnect.comptes.depot;

import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.comptes.modele.JournalComptes;

/**
 * Dépôt du journal des opérations sur les comptes (⚠ classe ajoutée).
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotJournalComptes extends Depot<JournalComptes> {
}
