package tn.isims.oliveconnect.collectes.depot;

import java.time.LocalDate;
import java.util.List;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.commun.Depot;

/**
 * Dépôt des tournées.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotTourneesBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotTournees extends Depot<Tournee> {

    /** Tournées d'un statut. */
    List<Tournee> rechercherParStatut(StatutTournee statut);

    /** Tournées dirigées par un chef d'équipe. */
    List<Tournee> rechercherParChefEquipe(Long chefEquipeId);

    /** Tournées d'un jour. */
    List<Tournee> rechercherParDate(LocalDate date);
}
