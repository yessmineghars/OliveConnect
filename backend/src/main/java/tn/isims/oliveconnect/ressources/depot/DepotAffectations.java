package tn.isims.oliveconnect.ressources.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.ressources.modele.Affectation;

/**
 * Dépôt des affectations.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotAffectationsBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotAffectations extends Depot<Affectation> {

    /** Affectations d'une ressource. */
    List<Affectation> rechercherParRessource(Long ressourceId);

    /** Affectations d'une tournée. */
    List<Affectation> rechercherParTournee(Long tourneeId);
}
