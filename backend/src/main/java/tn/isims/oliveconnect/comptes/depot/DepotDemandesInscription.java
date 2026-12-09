package tn.isims.oliveconnect.comptes.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.comptes.modele.DemandeInscription;

/**
 * Dépôt des demandes d'inscription (⚠ classe ajoutée).
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotDemandesInscription extends Depot<DemandeInscription> {

    /** Demandes d'un statut. */
    default List<DemandeInscription> rechercherParStatut(StatutDemande statut) {
        return filtrer(d -> d.getStatut() == statut);
    }
}
