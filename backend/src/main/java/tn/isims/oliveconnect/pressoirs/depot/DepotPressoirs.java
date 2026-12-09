package tn.isims.oliveconnect.pressoirs.depot;

import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;

/**
 * Dépôt des pressoirs.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotPressoirs extends Depot<Pressoir> {
}
