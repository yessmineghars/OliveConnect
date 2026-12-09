package tn.isims.oliveconnect.comptes.modele;

/** Chef d'équipe de récolte : dirige les tournées et saisit l'avancement. */
public class ChefEquipe extends Utilisateur {

    public ChefEquipe() {
    }

    public ChefEquipe(String nom, String prenom, String login, String motDePasse, String email, String telephone) {
        super(nom, prenom, login, motDePasse, email, telephone);
    }
}
