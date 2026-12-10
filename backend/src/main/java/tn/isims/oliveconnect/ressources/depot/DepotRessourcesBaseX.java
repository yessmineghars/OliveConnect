package tn.isims.oliveconnect.ressources.depot;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Materiel;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.StatutRessource;
import tn.isims.oliveconnect.ressources.modele.Tracteur;

/**
 * Réalisation BaseX de DepotRessources (étape 8).
 * Un document par objet dans le dossier « ressources » de la base : {@code <ouvrier>}, {@code <materiel>}, {@code <tracteur>}, {@code <benne>}.
 */
@Repository
public class DepotRessourcesBaseX extends DepotBaseX<Ressource> implements DepotRessources {

    public DepotRessourcesBaseX(BaseOliveConnect base) {
        super(base, "ressources", Map.of(
                Ouvrier.class, "ouvrier",
                Materiel.class, "materiel",
                Tracteur.class, "tracteur",
                Benne.class, "benne"));
    }

    /** XQuery : db:get('oliveconnect', 'ressources')/*[oc:statut = $valeur] */
    @Override
    public List<Ressource> rechercherParStatut(StatutRessource statut) {
        return rechercher("oc:statut = $valeur", statut.name());
    }

    /** XQuery : db:get('oliveconnect', 'ressources')/*[self::oc:ouvrier] */
    @Override
    public List<Ressource> listerOuvriers() {
        return rechercher("self::oc:ouvrier");
    }

    /** XQuery : db:get('oliveconnect', 'ressources')/*[not(self::oc:ouvrier)] */
    @Override
    public List<Ressource> listerMateriels() {
        return rechercher("not(self::oc:ouvrier)");
    }
}
