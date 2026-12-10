package tn.isims.oliveconnect.collectes.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.collectes.modele.DemandeModification;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.commun.StatutDemande;

/**
 * Réalisation BaseX de DepotDemandesModification (étape 8).
 * Un document par objet dans le dossier « demandesModification » de la base : {@code <demandeModification>}.
 */
@Repository
public class DepotDemandesModificationBaseX extends DepotBaseX<DemandeModification> implements DepotDemandesModification {

    public DepotDemandesModificationBaseX(BaseOliveConnect base) {
        super(base, "demandesModification", DemandeModification.class, "demandeModification");
    }

    /** XQuery : db:get('oliveconnect', 'demandesModification')/*[oc:statut = $valeur] */
    @Override
    public List<DemandeModification> rechercherParStatut(StatutDemande statut) {
        return rechercher("oc:statut = $valeur", statut.name());
    }

    /** XQuery : db:get('oliveconnect', 'demandesModification')/*[oc:recolteId = $valeur] */
    @Override
    public List<DemandeModification> rechercherParRecolte(Long recolteId) {
        return rechercher("oc:recolteId = $valeur", recolteId);
    }
}
