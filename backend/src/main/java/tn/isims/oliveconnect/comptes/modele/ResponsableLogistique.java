package tn.isims.oliveconnect.comptes.modele;

/** Responsable logistique : gère les ressources (ouvriers, matériels). */
public class ResponsableLogistique extends Utilisateur {

    public ResponsableLogistique() {
    }

    public ResponsableLogistique(String nom, String prenom, String login, String motDePasse, String email, String telephone) {
        super(nom, prenom, login, motDePasse, email, telephone);
    }
}
