package tn.isims.oliveconnect.ressources.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.ressources.modele.Disponibilite;

/**
 * Réalisation BaseX de DepotDisponibilites (étape 8).
 * Un document par objet dans le dossier « disponibilites » de la base : {@code <indisponibilite>}.
 */
@Repository
public class DepotDisponibilitesBaseX extends DepotBaseX<Disponibilite> implements DepotDisponibilites {

    public DepotDisponibilitesBaseX(BaseOliveConnect base) {
        super(base, "disponibilites", Disponibilite.class, "indisponibilite");
    }

    /** XQuery : db:get('oliveconnect', 'disponibilites')/*[@ressourceRef = $valeur] */
    @Override
    public List<Disponibilite> rechercherParRessource(Long ressourceId) {
        return rechercher("@ressourceRef = $valeur", ressourceId);
    }
}
