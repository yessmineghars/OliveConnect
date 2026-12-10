package tn.isims.oliveconnect.collectes.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;

/**
 * Réalisation BaseX de DepotRecoltes (étape 8).
 * Un document par objet dans le dossier « recoltes » de la base : {@code <recolte>}.
 */
@Repository
public class DepotRecoltesBaseX extends DepotBaseX<Recolte> implements DepotRecoltes {

    public DepotRecoltesBaseX(BaseOliveConnect base) {
        super(base, "recoltes", Recolte.class, "recolte");
    }

    /** XQuery : db:get('oliveconnect', 'recoltes')/*[oc:statut = $valeur] */
    @Override
    public List<Recolte> rechercherParStatut(StatutRecolte statut) {
        return rechercher("oc:statut = $valeur", statut.name());
    }

    /** XQuery : db:get('oliveconnect', 'recoltes')/*[@agriculteurRef = $valeur] */
    @Override
    public List<Recolte> rechercherParAgriculteur(Long agriculteurId) {
        return rechercher("@agriculteurRef = $valeur", agriculteurId);
    }

    /** XQuery : db:get('oliveconnect', 'recoltes')/*[@vergerRef = $valeur] */
    @Override
    public List<Recolte> rechercherParVerger(Long vergerId) {
        return rechercher("@vergerRef = $valeur", vergerId);
    }

    /** XQuery : db:get('oliveconnect', 'recoltes')/*[@tourneeRef = $valeur] */
    @Override
    public List<Recolte> rechercherParTournee(Long tourneeId) {
        return rechercher("@tourneeRef = $valeur", tourneeId);
    }
}
