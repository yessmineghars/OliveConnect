package tn.isims.oliveconnect.performances.depot;

import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.performances.modele.Parametres;

/**
 * Dépôt des paramètres (un seul jeu, identifiant 1).
 * Les opérations de base (enregistrer, trouverParId, lister, supprimer) suffisent ;
 * DepotParametresBaseX les réalise avec BaseX.
 */
public interface DepotParametres extends Depot<Parametres> {

    /** Le jeu de paramètres en vigueur. */
    default Parametres lire() {
        return trouverParId(1L).orElseThrow();
    }
}
