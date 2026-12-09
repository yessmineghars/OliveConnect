package tn.isims.oliveconnect.comptes.modele;

/** Responsable de collecte : examine les demandes, planifie les tournées, traite les alertes. */
public class ResponsableCollecte extends Utilisateur {

    public ResponsableCollecte() {
    }

    public ResponsableCollecte(String nom, String prenom, String login, String motDePasse, String email, String telephone) {
        super(nom, prenom, login, motDePasse, email, telephone);
    }
}
