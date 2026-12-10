package tn.isims.oliveconnect.comptes.depot;

import java.util.List;
import java.util.Optional;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;

/**
 * Dépôt des comptes utilisateurs.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotUtilisateursBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotUtilisateurs extends Depot<Utilisateur> {

    /** Compte d'un login (sert à la connexion). */
    Optional<Utilisateur> trouverParLogin(String login);

    /** Compte d'une adresse e-mail (unicité). */
    Optional<Utilisateur> trouverParEmail(String email);

    /** Comptes d'un profil (ex. « ResponsableCollecte »). */
    List<Utilisateur> rechercherParProfil(String profil);
}
