package tn.isims.oliveconnect.ressources.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.StatutRessource;

/**
 * Dépôt des ressources (ouvriers et matériels : polymorphisme).
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotRessourcesBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotRessources extends Depot<Ressource> {

    /** Ressources d'un statut. */
    List<Ressource> rechercherParStatut(StatutRessource statut);

    /** Les ouvriers seulement. */
    List<Ressource> listerOuvriers();

    /** Les matériels seulement (tracteurs, bennes, approvisionnements). */
    List<Ressource> listerMateriels();
}
