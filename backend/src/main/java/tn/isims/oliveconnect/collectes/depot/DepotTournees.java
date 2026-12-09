package tn.isims.oliveconnect.collectes.depot;

import java.time.LocalDate;
import java.util.List;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.commun.Depot;

/**
 * Dépôt des tournées.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotTournees extends Depot<Tournee> {

    /** Tournées d'un statut. */
    default List<Tournee> rechercherParStatut(StatutTournee statut) {
        return filtrer(t -> t.getStatut() == statut);
    }

    /** Tournées dirigées par un chef d'équipe. */
    default List<Tournee> rechercherParChefEquipe(Long chefEquipeId) {
        return filtrer(t -> chefEquipeId.equals(t.getChefEquipeId()));
    }

    /** Tournées d'un jour. */
    default List<Tournee> rechercherParDate(LocalDate date) {
        return filtrer(t -> date.equals(t.getDate()));
    }
}
