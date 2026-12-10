package tn.isims.oliveconnect.pressoirs.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;

/**
 * Réalisation BaseX de DepotReceptions (étape 8).
 * Un document par objet dans le dossier « receptions » de la base : {@code <reception>}.
 */
@Repository
public class DepotReceptionsBaseX extends DepotBaseX<ReceptionOlives> implements DepotReceptions {

    public DepotReceptionsBaseX(BaseOliveConnect base) {
        super(base, "receptions", ReceptionOlives.class, "reception");
    }

    /** XQuery : db:get('oliveconnect', 'receptions')/*[@tourneeRef = $valeur] */
    @Override
    public List<ReceptionOlives> rechercherParTournee(Long tourneeId) {
        return rechercher("@tourneeRef = $valeur", tourneeId);
    }

    /** XQuery : db:get('oliveconnect', 'receptions')/*[@pressoirRef = $valeur] */
    @Override
    public List<ReceptionOlives> rechercherParPressoir(Long pressoirId) {
        return rechercher("@pressoirRef = $valeur", pressoirId);
    }
}
