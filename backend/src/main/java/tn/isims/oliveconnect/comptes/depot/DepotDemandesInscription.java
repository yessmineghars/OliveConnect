package tn.isims.oliveconnect.comptes.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.comptes.modele.DemandeInscription;

/**
 * Dépôt des demandes d'inscription (⚠ classe ajoutée).
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotDemandesInscriptionBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotDemandesInscription extends Depot<DemandeInscription> {

    /** Demandes d'un statut. */
    List<DemandeInscription> rechercherParStatut(StatutDemande statut);
}
