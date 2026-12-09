package tn.isims.oliveconnect.comptes.modele;

import com.fasterxml.jackson.annotation.JsonIgnore;
import tn.isims.oliveconnect.commun.Identifiable;

/**
 * Utilisateur (classe abstraite) : chaque profil est une sous-classe concrète.
 * ⚠ Ajouts : prenom, email, telephone, actif.
 */
public abstract class Utilisateur implements Identifiable {

    /** Identifiant unique. */
    private Long id;
    /** Nom de famille. */
    private String nom;
    /** ⚠ Prénom. */
    private String prenom;
    /** Identifiant de connexion (unique). */
    private String login;
    /** Mot de passe (chiffré avec BCrypt au morceau 4d) ; jamais envoyé dans les réponses JSON. */
    @JsonIgnore
    private String motDePasse;
    /** ⚠ Adresse e-mail (unique). */
    private String email;
    /** ⚠ Téléphone. */
    private String telephone;
    /** ⚠ Faux si le compte est désactivé. */
    private boolean actif;

    protected Utilisateur() {
    }

    protected Utilisateur(String nom, String prenom, String login, String motDePasse, String email, String telephone) {
        this.nom = nom;
        this.prenom = prenom;
        this.login = login;
        this.motDePasse = motDePasse;
        this.email = email;
        this.telephone = telephone;
        this.actif = true;
    }

    // ---------- Comportement métier ----------

    /** Profil = nom de la sous-classe (Agriculteur, ChefEquipe…). */
    public String getProfil() {
        return getClass().getSimpleName();
    }

    public void desactiver() {
        this.actif = false;
    }

    public void activer() {
        this.actif = true;
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }

    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
}
