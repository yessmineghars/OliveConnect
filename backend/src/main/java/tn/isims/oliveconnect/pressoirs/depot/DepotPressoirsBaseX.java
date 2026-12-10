package tn.isims.oliveconnect.pressoirs.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;

/**
 * Réalisation BaseX de DepotPressoirs (étape 8).
 * Un document par objet dans le dossier « pressoirs » de la base : {@code <pressoir>}.
 */
@Repository
public class DepotPressoirsBaseX extends DepotBaseX<Pressoir> implements DepotPressoirs {

    public DepotPressoirsBaseX(BaseOliveConnect base) {
        super(base, "pressoirs", Pressoir.class, "pressoir");
    }
}
