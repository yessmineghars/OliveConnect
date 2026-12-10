package tn.isims.oliveconnect.comptes.depot;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ChefEquipe;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.comptes.modele.ResponsableLogistique;
import tn.isims.oliveconnect.comptes.modele.ResponsablePressoir;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;

/**
 * Réalisation BaseX de DepotUtilisateurs (étape 8).
 * Un document par objet dans le dossier « utilisateurs » de la base : {@code <agriculteur>}, {@code <responsableCollecte>}, {@code <chefEquipe>}, {@code <responsableLogistique>}, {@code <responsablePressoir>}, {@code <administrateur>}.
 */
@Repository
public class DepotUtilisateursBaseX extends DepotBaseX<Utilisateur> implements DepotUtilisateurs {

    public DepotUtilisateursBaseX(BaseOliveConnect base) {
        super(base, "utilisateurs", Map.of(
                Agriculteur.class, "agriculteur",
                ResponsableCollecte.class, "responsableCollecte",
                ChefEquipe.class, "chefEquipe",
                ResponsableLogistique.class, "responsableLogistique",
                ResponsablePressoir.class, "responsablePressoir",
                Administrateur.class, "administrateur"));
    }

    /** XQuery : db:get('oliveconnect', 'utilisateurs')/*[lower-case(oc:login) = lower-case($valeur)] */
    @Override
    public Optional<Utilisateur> trouverParLogin(String login) {
        return rechercher("lower-case(oc:login) = lower-case($valeur)", login).stream().findFirst();
    }

    /** XQuery : db:get('oliveconnect', 'utilisateurs')/*[lower-case(oc:email) = lower-case($valeur)] */
    @Override
    public Optional<Utilisateur> trouverParEmail(String email) {
        return rechercher("lower-case(oc:email) = lower-case($valeur)", email).stream().findFirst();
    }

    /** XQuery : db:get('oliveconnect', 'utilisateurs')/*[local-name() = $valeur] */
    @Override
    public List<Utilisateur> rechercherParProfil(String profil) {
        return rechercher("local-name() = $valeur", nomElement(profil));
    }

    /** Nom de l'élément XML d'un profil (ex. "ChefEquipe" → "chefEquipe"). */
    private static String nomElement(String profil) {
        return Character.toLowerCase(profil.charAt(0)) + profil.substring(1);
    }
}
