package tn.isims.oliveconnect.signalements.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.signalements.modele.SuiviSignalement;

/**
 * Réalisation BaseX de DepotSuivisSignalement (étape 8).
 * Un document par objet dans le dossier « suivisSignalement » de la base : {@code <suivi>}.
 */
@Repository
public class DepotSuivisSignalementBaseX extends DepotBaseX<SuiviSignalement> implements DepotSuivisSignalement {

    public DepotSuivisSignalementBaseX(BaseOliveConnect base) {
        super(base, "suivisSignalement", SuiviSignalement.class, "suivi");
    }

    /** XQuery : db:get('oliveconnect', 'suivisSignalement')/*[@signalementRef = $valeur] */
    @Override
    public List<SuiviSignalement> consulterHistorique(Long signalementId) {
        return rechercher("@signalementRef = $valeur", signalementId);
    }
}
