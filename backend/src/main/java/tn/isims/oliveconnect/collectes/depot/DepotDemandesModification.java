package tn.isims.oliveconnect.collectes.depot;

import java.util.List;
import tn.isims.oliveconnect.collectes.modele.DemandeModification;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.commun.StatutDemande;

/**
 * Dépôt des demandes de modification / d'annulation (⚠ classe ajoutée).
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotDemandesModification extends Depot<DemandeModification> {

    /** Demandes d'un statut. */
    default List<DemandeModification> rechercherParStatut(StatutDemande statut) {
        return filtrer(d -> d.getStatut() == statut);
    }

    /** Demandes portant sur une récolte. */
    default List<DemandeModification> rechercherParRecolte(Long recolteId) {
        return filtrer(d -> recolteId.equals(d.getRecolteId()));
    }
}
