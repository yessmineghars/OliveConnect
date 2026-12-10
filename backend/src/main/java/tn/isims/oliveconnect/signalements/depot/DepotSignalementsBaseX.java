package tn.isims.oliveconnect.signalements.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.signalements.modele.Signalement;
import tn.isims.oliveconnect.signalements.modele.StatutSignalement;

/**
 * Réalisation BaseX de DepotSignalements (étape 8).
 * Un document par objet dans le dossier « signalements » de la base : {@code <signalement>}.
 */
@Repository
public class DepotSignalementsBaseX extends DepotBaseX<Signalement> implements DepotSignalements {

    public DepotSignalementsBaseX(BaseOliveConnect base) {
        super(base, "signalements", Signalement.class, "signalement");
    }

    /** XQuery : db:get('oliveconnect', 'signalements')/*[oc:statut = $valeur] */
    @Override
    public List<Signalement> rechercherParStatut(StatutSignalement statut) {
        return rechercher("oc:statut = $valeur", statut.name());
    }

    /** XQuery : db:get('oliveconnect', 'signalements')/*[@agriculteurRef = $valeur] */
    @Override
    public List<Signalement> rechercherParAgriculteur(Long agriculteurId) {
        return rechercher("@agriculteurRef = $valeur", agriculteurId);
    }
}
