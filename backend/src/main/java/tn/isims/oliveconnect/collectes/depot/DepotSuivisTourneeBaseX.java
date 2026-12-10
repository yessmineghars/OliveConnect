package tn.isims.oliveconnect.collectes.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.collectes.modele.SuiviTournee;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;

/**
 * Réalisation BaseX de DepotSuivisTournee (étape 8).
 * Un document par objet dans le dossier « suivisTournee » de la base : {@code <suiviTournee>}.
 */
@Repository
public class DepotSuivisTourneeBaseX extends DepotBaseX<SuiviTournee> implements DepotSuivisTournee {

    public DepotSuivisTourneeBaseX(BaseOliveConnect base) {
        super(base, "suivisTournee", SuiviTournee.class, "suiviTournee");
    }

    /** XQuery : db:get('oliveconnect', 'suivisTournee')/*[oc:tourneeId = $valeur] */
    @Override
    public List<SuiviTournee> consulterHistorique(Long tourneeId) {
        return rechercher("oc:tourneeId = $valeur", tourneeId);
    }
}
