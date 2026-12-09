package tn.isims.oliveconnect.comptes.depot;

import java.util.List;
import java.util.Optional;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;

/**
 * Dépôt des comptes utilisateurs.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotUtilisateurs extends Depot<Utilisateur> {

    /** Compte d'un login (sert à la connexion). */
    default Optional<Utilisateur> trouverParLogin(String login) {
        return lister().stream().filter(u -> u.getLogin().equalsIgnoreCase(login)).findFirst();
    }

    /** Compte d'une adresse e-mail (unicité). */
    default Optional<Utilisateur> trouverParEmail(String email) {
        return lister().stream().filter(u -> u.getEmail() != null && u.getEmail().equalsIgnoreCase(email)).findFirst();
    }

    /** Comptes d'un profil (ex. « ResponsableCollecte »). */
    default List<Utilisateur> rechercherParProfil(String profil) {
        return filtrer(u -> u.getProfil().equals(profil));
    }
}
