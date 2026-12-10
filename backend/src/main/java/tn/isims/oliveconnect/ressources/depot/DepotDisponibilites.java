package tn.isims.oliveconnect.ressources.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.ressources.modele.Disponibilite;

/**
 * Dépôt des périodes d'indisponibilité.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotDisponibilitesBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotDisponibilites extends Depot<Disponibilite> {

    /** Indisponibilités d'une ressource. */
    List<Disponibilite> rechercherParRessource(Long ressourceId);
}
