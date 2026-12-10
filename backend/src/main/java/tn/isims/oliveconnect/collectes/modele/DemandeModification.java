package tn.isims.oliveconnect.collectes.modele;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/**
 * ⚠ Classe ajoutée : demande de modification ou d'annulation d'une récolte
 * par l'agriculteur (fiche 2.4.6, « extend » Demande de modification / de suppression).
 */
// XML : DemandeModificationType de recoltes.xsd (étape 10 : annotations alignées sur le schéma)
@XmlType(propOrder = {"type", "motif", "nouvelleDate", "nouvelleQuantite", "statut", "dateDemande", "motifRefus", "dateDecision"})
public class DemandeModification implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Récolte concernée. */
    @XmlAttribute(name = "recolteRef")
    private Long recolteId;
    /** Agriculteur demandeur. */
    @XmlAttribute(name = "agriculteurRef")
    private Long agriculteurId;
    /** MODIFICATION ou ANNULATION. */
    private TypeDemandeModification type;
    /** Motif donné par l'agriculteur (obligatoire). */
    private String motif;
    /** Nouvelle date souhaitée (modification), ou null. */
    private LocalDate nouvelleDate;
    /** Nouvelle quantité estimée (modification), ou null. */
    private Double nouvelleQuantite;
    /** EN_ATTENTE, ACCEPTEE ou REFUSEE. */
    private StatutDemande statut;
    /** Date et heure de la demande. */
    private LocalDateTime dateDemande;
    /** Motif du refus. */
    private String motifRefus;
    /** Date de la décision. */
    private LocalDateTime dateDecision;

    /** Constructeur vide (relecture JSON / XML / BaseX). */
    public DemandeModification() {
    }

    public DemandeModification(Long recolteId, Long agriculteurId, TypeDemandeModification type, String motif,
                               LocalDate nouvelleDate, Double nouvelleQuantite, LocalDateTime dateDemande) {
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif est obligatoire.");
        }
        if (type == TypeDemandeModification.MODIFICATION && nouvelleDate == null && nouvelleQuantite == null) {
            throw new RegleMetierException("Indiquez une nouvelle date ou une nouvelle quantité.");
        }
        if (nouvelleQuantite != null && nouvelleQuantite <= 0) {
            throw new RegleMetierException("La quantité doit être supérieure à 0.");
        }
        this.recolteId = recolteId;
        this.agriculteurId = agriculteurId;
        this.type = type;
        this.motif = motif;
        this.nouvelleDate = nouvelleDate;
        this.nouvelleQuantite = nouvelleQuantite;
        this.dateDemande = dateDemande;
        this.statut = StatutDemande.EN_ATTENTE;
    }

    // ---------- Comportement métier ----------

    public void setStatut(StatutDemande nouveau) {
        if (statut != null && !statut.peutPasserA(nouveau)) {
            throw new TransitionInterditeException("la demande de modification", statut, nouveau);
        }
        statut = nouveau;
    }

    public void accepter(LocalDateTime horodatage) {
        setStatut(StatutDemande.ACCEPTEE);
        dateDecision = horodatage;
    }

    public void refuser(String motif, LocalDateTime horodatage) {
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif du refus est obligatoire.");
        }
        setStatut(StatutDemande.REFUSEE);
        motifRefus = motif;
        dateDecision = horodatage;
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRecolteId() { return recolteId; }
    public void setRecolteId(Long recolteId) { this.recolteId = recolteId; }

    public Long getAgriculteurId() { return agriculteurId; }
    public void setAgriculteurId(Long agriculteurId) { this.agriculteurId = agriculteurId; }

    public TypeDemandeModification getType() { return type; }
    public void setType(TypeDemandeModification type) { this.type = type; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }

    public LocalDate getNouvelleDate() { return nouvelleDate; }
    public void setNouvelleDate(LocalDate nouvelleDate) { this.nouvelleDate = nouvelleDate; }

    public Double getNouvelleQuantite() { return nouvelleQuantite; }
    public void setNouvelleQuantite(Double nouvelleQuantite) { this.nouvelleQuantite = nouvelleQuantite; }

    public StatutDemande getStatut() { return statut; }

    public LocalDateTime getDateDemande() { return dateDemande; }
    public void setDateDemande(LocalDateTime dateDemande) { this.dateDemande = dateDemande; }

    public String getMotifRefus() { return motifRefus; }
    public void setMotifRefus(String motifRefus) { this.motifRefus = motifRefus; }

    public LocalDateTime getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDateTime dateDecision) { this.dateDecision = dateDecision; }
}
