package tn.isims.oliveconnect.collectes.depot;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;

/**
 * Réalisation BaseX de DepotTournees (étape 8).
 * Un document par objet dans le dossier « tournees » de la base : {@code <tournee>}.
 */
@Repository
public class DepotTourneesBaseX extends DepotBaseX<Tournee> implements DepotTournees {

    public DepotTourneesBaseX(BaseOliveConnect base) {
        super(base, "tournees", Tournee.class, "tournee");
    }

    /** XQuery : db:get('oliveconnect', 'tournees')/*[oc:statut = $valeur] */
    @Override
    public List<Tournee> rechercherParStatut(StatutTournee statut) {
        return rechercher("oc:statut = $valeur", statut.name());
    }

    /** XQuery : db:get('oliveconnect', 'tournees')/*[@chefEquipeRef = $valeur] */
    @Override
    public List<Tournee> rechercherParChefEquipe(Long chefEquipeId) {
        return rechercher("@chefEquipeRef = $valeur", chefEquipeId);
    }

    /** XQuery : db:get('oliveconnect', 'tournees')/*[oc:date = $valeur] */
    @Override
    public List<Tournee> rechercherParDate(LocalDate date) {
        return rechercher("oc:date = $valeur", date);
    }
}
