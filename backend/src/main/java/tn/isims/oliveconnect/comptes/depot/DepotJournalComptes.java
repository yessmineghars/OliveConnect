package tn.isims.oliveconnect.comptes.depot;

import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.comptes.modele.JournalComptes;

/**
 * Dépôt du journal des opérations sur les comptes (⚠ classe ajoutée).
 * Les opérations de base (enregistrer, trouverParId, lister, supprimer) suffisent ;
 * DepotJournalComptesBaseX les réalise avec BaseX.
 */
public interface DepotJournalComptes extends Depot<JournalComptes> {
}
