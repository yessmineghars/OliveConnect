package tn.isims.oliveconnect.vergers.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Réalisation BaseX de DepotVergers (étape 8).
 * Un document par objet dans le dossier « vergers » de la base : {@code <verger>}.
 */
@Repository
public class DepotVergersBaseX extends DepotBaseX<Verger> implements DepotVergers {

    public DepotVergersBaseX(BaseOliveConnect base) {
        super(base, "vergers", Verger.class, "verger");
    }

    /** XQuery : db:get('oliveconnect', 'vergers')/*[@agriculteurRef = $valeur] */
    @Override
    public List<Verger> rechercherParAgriculteur(Long agriculteurId) {
        return rechercher("@agriculteurRef = $valeur", agriculteurId);
    }
}
