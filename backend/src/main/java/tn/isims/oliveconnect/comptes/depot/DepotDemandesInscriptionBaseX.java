package tn.isims.oliveconnect.comptes.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.comptes.modele.DemandeInscription;

/**
 * Réalisation BaseX de DepotDemandesInscription (étape 8).
 * Un document par objet dans le dossier « demandesInscription » de la base : {@code <demandeInscription>}.
 */
@Repository
public class DepotDemandesInscriptionBaseX extends DepotBaseX<DemandeInscription> implements DepotDemandesInscription {

    public DepotDemandesInscriptionBaseX(BaseOliveConnect base) {
        super(base, "demandesInscription", DemandeInscription.class, "demandeInscription");
    }

    /** XQuery : db:get('oliveconnect', 'demandesInscription')/*[oc:statut = $valeur] */
    @Override
    public List<DemandeInscription> rechercherParStatut(StatutDemande statut) {
        return rechercher("oc:statut = $valeur", statut.name());
    }
}
