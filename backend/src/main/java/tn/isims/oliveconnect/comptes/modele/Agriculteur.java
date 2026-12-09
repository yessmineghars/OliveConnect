package tn.isims.oliveconnect.comptes.modele;

/** Agriculteur adhérent : possède des vergers, déclare des récoltes, crée des alertes. */
public class Agriculteur extends Utilisateur {

    public Agriculteur() {
    }

    public Agriculteur(String nom, String prenom, String login, String motDePasse, String email, String telephone) {
        super(nom, prenom, login, motDePasse, email, telephone);
    }
}
