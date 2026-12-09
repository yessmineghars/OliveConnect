package tn.isims.oliveconnect.comptes.modele;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/** ⚠ Classe ajoutée : demande d'inscription d'un agriculteur (fiche 2.4.1), validée par l'administrateur. */
public class DemandeInscription implements Identifiable {

    /** Identifiant unique. */
    private Long id;
    /** Nom. */
    private String nom;
    /** Prénom. */
    private String prenom;
    /** Numéro de carte d'identité (8 chiffres). */
    private String cin;
    /** Téléphone. */
    private String telephone;
    /** Adresse e-mail. */
    private String email;
    /** Adresse. */
    private String adresse;
    /** Nombre de vergers déclarés. */
    private int nbVergers;
    /** Zone des vergers. */
    private String localisationVergers;
    /** Date de la demande. */
    private LocalDate dateDemande;
    /** EN_ATTENTE, ACCEPTEE ou REFUSEE. */
    private StatutDemande statut;
    /** Motif en cas de refus. */
    private String motifRefus;
    /** Date de la décision. */
    private LocalDateTime dateDecision;
    /** Compte créé si la demande est acceptée. */
    private Long utilisateurId;
    /**
     * ⚠ Mot de passe choisi par l'agriculteur lors de l'inscription (décision du 09/12/2026),
     * chiffré (BCrypt, morceau 4d). Effacé dès que la demande est traitée : il ne reste que dans le compte.
     */
    @JsonIgnore
    private String motDePasse;

    public DemandeInscription() {
    }

    public DemandeInscription(String nom, String prenom, String cin, String telephone, String email, String adresse,
                              int nbVergers, String localisationVergers, LocalDate dateDemande) {
        if (cin == null || !cin.matches("\\d{8}")) {
            throw new RegleMetierException("Le numéro de CIN doit contenir 8 chiffres.");
        }
        if (nbVergers < 1) {
            throw new RegleMetierException("Le nombre de vergers doit être au moins 1.");
        }
        this.nom = nom;
        this.prenom = prenom;
        this.cin = cin;
        this.telephone = telephone;
        this.email = email;
        this.adresse = adresse;
        this.nbVergers = nbVergers;
        this.localisationVergers = localisationVergers;
        this.dateDemande = dateDemande;
        this.statut = StatutDemande.EN_ATTENTE;
    }

    // ---------- Comportement métier ----------

    public void setStatut(StatutDemande nouveau) {
        if (statut != null && !statut.peutPasserA(nouveau)) {
            throw new TransitionInterditeException("la demande d'inscription", statut, nouveau);
        }
        statut = nouveau;
    }

    /** Validation : le compte Agriculteur créé est rattaché à la demande. */
    public void accepter(Long compteCree, LocalDateTime horodatage) {
        setStatut(StatutDemande.ACCEPTEE);
        utilisateurId = compteCree;
        dateDecision = horodatage;
        motDePasse = null;
    }

    public void refuser(String motif, LocalDateTime horodatage) {
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif du refus est obligatoire.");
        }
        setStatut(StatutDemande.REFUSEE);
        motifRefus = motif;
        dateDecision = horodatage;
        motDePasse = null;
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getCin() { return cin; }
    public void setCin(String cin) { this.cin = cin; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }

    public int getNbVergers() { return nbVergers; }
    public void setNbVergers(int nbVergers) { this.nbVergers = nbVergers; }

    public String getLocalisationVergers() { return localisationVergers; }
    public void setLocalisationVergers(String localisationVergers) { this.localisationVergers = localisationVergers; }

    public LocalDate getDateDemande() { return dateDemande; }
    public void setDateDemande(LocalDate dateDemande) { this.dateDemande = dateDemande; }

    public StatutDemande getStatut() { return statut; }

    public String getMotifRefus() { return motifRefus; }
    public void setMotifRefus(String motifRefus) { this.motifRefus = motifRefus; }

    public LocalDateTime getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDateTime dateDecision) { this.dateDecision = dateDecision; }

    public Long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }

    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
}
