package tn.isims.oliveconnect.collectes.depot;

import java.util.List;
import tn.isims.oliveconnect.collectes.modele.DemandeModification;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.commun.StatutDemande;

/**
 * Dépôt des demandes de modification / d'annulation (⚠ classe ajoutée).
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotDemandesModificationBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotDemandesModification extends Depot<DemandeModification> {

    /** Demandes d'un statut. */
    List<DemandeModification> rechercherParStatut(StatutDemande statut);

    /** Demandes portant sur une récolte. */
    List<DemandeModification> rechercherParRecolte(Long recolteId);
}
