package tn.isims.oliveconnect.pressoirs.depot;

import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;

/**
 * Dépôt des pressoirs.
 * Les opérations de base (enregistrer, trouverParId, lister, supprimer) suffisent ;
 * DepotPressoirsBaseX les réalise avec BaseX.
 */
public interface DepotPressoirs extends Depot<Pressoir> {
}
