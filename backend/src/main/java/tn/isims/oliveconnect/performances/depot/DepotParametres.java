package tn.isims.oliveconnect.performances.depot;

import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.performances.modele.Parametres;

/**
 * Dépôt des paramètres (un seul jeu, identifiant 1).
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotParametres extends Depot<Parametres> {

    /** Le jeu de paramètres en vigueur. */
    default Parametres lire() {
        return trouverParId(1L).orElseThrow();
    }
}
