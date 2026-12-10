package tn.isims.oliveconnect.ressources.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.ressources.modele.Affectation;

/**
 * Réalisation BaseX de DepotAffectations (étape 8).
 * Un document par objet dans le dossier « affectations » de la base : {@code <affectation>}.
 */
@Repository
public class DepotAffectationsBaseX extends DepotBaseX<Affectation> implements DepotAffectations {

    public DepotAffectationsBaseX(BaseOliveConnect base) {
        super(base, "affectations", Affectation.class, "affectation");
    }

    /** XQuery : db:get('oliveconnect', 'affectations')/*[@ressourceRef = $valeur] */
    @Override
    public List<Affectation> rechercherParRessource(Long ressourceId) {
        return rechercher("@ressourceRef = $valeur", ressourceId);
    }

    /** XQuery : db:get('oliveconnect', 'affectations')/*[@tourneeRef = $valeur] */
    @Override
    public List<Affectation> rechercherParTournee(Long tourneeId) {
        return rechercher("@tourneeRef = $valeur", tourneeId);
    }
}
