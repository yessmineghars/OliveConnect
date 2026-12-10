package tn.isims.oliveconnect.collectes.depot;

import java.util.List;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.commun.Depot;

/**
 * Dépôt des récoltes.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotRecoltesBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotRecoltes extends Depot<Recolte> {

    /** UML : rechercherParStatut(statut). */
    List<Recolte> rechercherParStatut(StatutRecolte statut);

    /** Récoltes déclarées par un agriculteur. */
    List<Recolte> rechercherParAgriculteur(Long agriculteurId);

    /** Récoltes d'un verger. */
    List<Recolte> rechercherParVerger(Long vergerId);

    /** Récoltes regroupées dans une tournée. */
    List<Recolte> rechercherParTournee(Long tourneeId);
}
