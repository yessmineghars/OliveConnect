package tn.isims.oliveconnect.performances.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.performances.modele.Parametres;

/**
 * Réalisation BaseX de DepotParametres (étape 8).
 * Un document par objet dans le dossier « parametres » de la base : {@code <parametres>}.
 */
@Repository
public class DepotParametresBaseX extends DepotBaseX<Parametres> implements DepotParametres {

    public DepotParametresBaseX(BaseOliveConnect base) {
        super(base, "parametres", Parametres.class, "parametres");
    }
}
