package tn.isims.oliveconnect.comptes.modele;

/** Administrateur : gère les comptes et les référentiels. */
public class Administrateur extends Utilisateur {

    public Administrateur() {
    }

    public Administrateur(String nom, String prenom, String login, String motDePasse, String email, String telephone) {
        super(nom, prenom, login, motDePasse, email, telephone);
    }
}
