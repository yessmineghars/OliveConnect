package tn.isims.oliveconnect.collectes.modele;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/**
 * Récolte déclarée par un agriculteur sur un de ses vergers.
 * Associations : « provient de » Verger (vergerId), « déclare » Agriculteur (agriculteurId),
 * « regroupe » Tournee 0..1 (tourneeId).
 * ⚠ Ajouts : dateDeclaration, motifRefus, dateDecision, nbBennes, motifNonRecolte, dateMiseAJour.
 */
// XML : RecolteType de recoltes.xsd
@XmlType(propOrder = {"type", "variete", "quantiteEstimee", "quantiteRecoltee", "dateSouhaitee", "motifUrgence", "prioritaire", "avancement", "statut", "dateDeclaration", "motifRefus", "dateDecision", "nbBennes", "motifNonRecolte", "dateMiseAJour", "demandes"})
public class Recolte implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Verger d'où provient la récolte. */
    @XmlAttribute(name = "vergerRef")
    private Long vergerId;
    /** Agriculteur qui l'a déclarée. */
    @XmlAttribute(name = "agriculteurRef")
    private Long agriculteurId;
    /** NORMALE (planifiée) ou URGENTE. */
    private TypeRecolte type;
    /** Variété d'olives. */
    private String variete;
    /** Quantité estimée en kg (> 0). */
    private double quantiteEstimee;
    /** Quantité réellement récoltée en kg. */
    private double quantiteRecoltee;
    /** Date souhaitée par l'agriculteur. */
    private LocalDate dateSouhaitee;
    /** Motif obligatoire si la récolte est urgente. */
    private String motifUrgence;
    /** Vrai pour une récolte urgente. */
    private boolean prioritaire;
    /** Avancement en pourcentage (0 à 100). */
    private int avancement;
    /** Statut (cycle de vie fig. 3.11). */
    private StatutRecolte statut;
    /** Tournée qui regroupe la récolte (null si aucune). */
    @XmlAttribute(name = "tourneeRef")
    private Long tourneeId;
    /** ⚠ Date et heure de la déclaration. */
    private LocalDateTime dateDeclaration;
    /** ⚠ Motif en cas de refus. */
    private String motifRefus;
    /** ⚠ Date de la décision (acceptation ou refus). */
    private LocalDateTime dateDecision;
    /** ⚠ Nombre de bennes remplies (avancement). */
    private int nbBennes;
    /** ⚠ Motif si le verger n'a pas pu être récolté. */
    private String motifNonRecolte;
    /** ⚠ Horodatage du dernier avancement. */
    private LocalDateTime dateMiseAJour;
    /**
     * ⚠ Composition « une Récolte garde ses demandes de modification » (recoltes.xsd), utilisée pour le XML
     * (étape 10) : remplie par le gestionnaire des échanges XML juste avant d'écrire le bilan.
     */
    @XmlElement(name = "demandeModification")
    @JsonIgnore
    private List<DemandeModification> demandes = new ArrayList<>();

    /** Constructeur vide (relecture JSON / XML / BaseX). */
    public Recolte() {
    }

    /**
     * Déclaration d'une récolte (UML : creer) : statut EN_ATTENTE.
     * Une récolte urgente exige un motif et est marquée prioritaire.
     */
    public Recolte(Long vergerId, Long agriculteurId, TypeRecolte type, String variete, double quantiteEstimee,
                   LocalDate dateSouhaitee, String motifUrgence, LocalDateTime dateDeclaration) {
        if (quantiteEstimee <= 0) {
            throw new RegleMetierException("La quantité estimée doit être supérieure à 0.");
        }
        if (type == TypeRecolte.URGENTE && (motifUrgence == null || motifUrgence.isBlank())) {
            throw new RegleMetierException("Le motif est obligatoire pour une récolte urgente.");
        }
        this.vergerId = vergerId;
        this.agriculteurId = agriculteurId;
        this.type = type;
        this.variete = variete;
        this.quantiteEstimee = quantiteEstimee;
        this.dateSouhaitee = dateSouhaitee;
        this.motifUrgence = type == TypeRecolte.URGENTE ? motifUrgence : null;   // pas de motif = null (absent du XML)
        this.dateDeclaration = dateDeclaration;
        this.statut = StatutRecolte.EN_ATTENTE;
        if (type == TypeRecolte.URGENTE) {
            marquerPrioritaire();
        }
    }

    // ---------- Comportement métier ----------

    /** UML : setStatut(statut) — change le statut seulement si le diagramme 3.11 l'autorise. */
    public void setStatut(StatutRecolte nouveau) {
        if (statut == null) {                 // première affectation (relecture des données)
            statut = nouveau;
            return;
        }
        if (!statut.peutPasserA(nouveau)) {
            throw new TransitionInterditeException("la récolte", statut, nouveau);
        }
        statut = nouveau;
    }

    /** UML : marquerPrioritaire() — une récolte urgente passe en tête des demandes. */
    public void marquerPrioritaire() {
        this.prioritaire = true;
    }

    /** Le responsable de collecte accepte la demande. */
    public void valider(LocalDateTime horodatage) {
        setStatut(StatutRecolte.VALIDEE);
        this.dateDecision = horodatage;
    }

    /** Le responsable de collecte refuse la demande : motif obligatoire. */
    public void refuser(String motif, LocalDateTime horodatage) {
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif du refus est obligatoire.");
        }
        setStatut(StatutRecolte.REFUSEE);
        this.motifRefus = motif;
        this.dateDecision = horodatage;
    }

    /** Intégration à une tournée. */
    public void planifier(Long tourneeId) {
        setStatut(StatutRecolte.PLANIFIEE);
        this.tourneeId = tourneeId;
    }

    /** Retrait d'une tournée (tournée annulée ou modifiée) : de nouveau « Validée ». */
    public void retirerDeTournee() {
        setStatut(StatutRecolte.VALIDEE);
        this.tourneeId = null;
    }

    /** Démarrage de la tournée. */
    public void demarrer() {
        setStatut(StatutRecolte.EN_COURS);
    }

    /** Avancement saisi par le chef d'équipe (quantités positives). */
    public void enregistrerAvancement(double quantite, int bennes, LocalDateTime horodatage) {
        if (statut != StatutRecolte.EN_COURS) {
            throw new RegleMetierException("L'avancement ne peut être saisi que sur une récolte en cours.");
        }
        if (quantite < 0 || bennes < 0) {
            throw new RegleMetierException("Les quantités doivent être positives.");
        }
        this.quantiteRecoltee = quantite;
        this.nbBennes = bennes;
        this.avancement = (int) Math.min(99, Math.round(100 * quantite / quantiteEstimee));
        this.motifNonRecolte = null;
        this.dateMiseAJour = horodatage;
    }

    /** Le verger est entièrement récolté. */
    public void marquerRecoltee(LocalDateTime horodatage) {
        setStatut(StatutRecolte.RECOLTEE);
        this.avancement = 100;
        this.dateMiseAJour = horodatage;
    }

    /** Le verger ne peut pas être récolté (pluie, accès impossible) : motif obligatoire. */
    public void marquerNonRecoltee(String motif, LocalDateTime horodatage) {
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif est obligatoire si le verger n'est pas récolté.");
        }
        this.quantiteRecoltee = 0;
        this.avancement = 0;
        this.motifNonRecolte = motif;
        this.dateMiseAJour = horodatage;
    }

    /** Fin de tournée : « Récoltée » si une quantité a été saisie, sinon de nouveau « Validée » (à replanifier). */
    public void cloturer() {
        if (statut != StatutRecolte.EN_COURS) {
            return;
        }
        if (quantiteRecoltee > 0) {
            setStatut(StatutRecolte.RECOLTEE);
            avancement = 100;
        } else {
            setStatut(StatutRecolte.VALIDEE);
            tourneeId = null;
            avancement = 0;
        }
    }

    /** Annulation (demande de l'agriculteur acceptée), possible seulement avant le démarrage. */
    public void annuler() {
        setStatut(StatutRecolte.ANNULEE);
        this.tourneeId = null;
    }

    /** Vrai tant qu'une demande de modification / d'annulation est encore possible. */
    public boolean estModifiable() {
        return statut == StatutRecolte.EN_ATTENTE || statut == StatutRecolte.VALIDEE || statut == StatutRecolte.PLANIFIEE;
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getVergerId() { return vergerId; }
    public void setVergerId(Long vergerId) { this.vergerId = vergerId; }

    public Long getAgriculteurId() { return agriculteurId; }
    public void setAgriculteurId(Long agriculteurId) { this.agriculteurId = agriculteurId; }

    public TypeRecolte getType() { return type; }
    public void setType(TypeRecolte type) { this.type = type; }

    public String getVariete() { return variete; }
    public void setVariete(String variete) { this.variete = variete; }

    public double getQuantiteEstimee() { return quantiteEstimee; }
    public void setQuantiteEstimee(double quantiteEstimee) { this.quantiteEstimee = quantiteEstimee; }

    public double getQuantiteRecoltee() { return quantiteRecoltee; }
    public void setQuantiteRecoltee(double quantiteRecoltee) { this.quantiteRecoltee = quantiteRecoltee; }

    public LocalDate getDateSouhaitee() { return dateSouhaitee; }
    public void setDateSouhaitee(LocalDate dateSouhaitee) { this.dateSouhaitee = dateSouhaitee; }

    public String getMotifUrgence() { return motifUrgence; }
    public void setMotifUrgence(String motifUrgence) { this.motifUrgence = motifUrgence == null || motifUrgence.isBlank() ? null : motifUrgence; }

    public boolean isPrioritaire() { return prioritaire; }
    public void setPrioritaire(boolean prioritaire) { this.prioritaire = prioritaire; }

    public int getAvancement() { return avancement; }
    public void setAvancement(int avancement) { this.avancement = avancement; }

    public StatutRecolte getStatut() { return statut; }

    public Long getTourneeId() { return tourneeId; }
    public void setTourneeId(Long tourneeId) { this.tourneeId = tourneeId; }

    public LocalDateTime getDateDeclaration() { return dateDeclaration; }
    public void setDateDeclaration(LocalDateTime dateDeclaration) { this.dateDeclaration = dateDeclaration; }

    public String getMotifRefus() { return motifRefus; }
    public void setMotifRefus(String motifRefus) { this.motifRefus = motifRefus == null || motifRefus.isBlank() ? null : motifRefus; }

    public LocalDateTime getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDateTime dateDecision) { this.dateDecision = dateDecision; }

    public int getNbBennes() { return nbBennes; }
    public void setNbBennes(int nbBennes) { this.nbBennes = nbBennes; }

    public String getMotifNonRecolte() { return motifNonRecolte; }
    public void setMotifNonRecolte(String motifNonRecolte) { this.motifNonRecolte = motifNonRecolte == null || motifNonRecolte.isBlank() ? null : motifNonRecolte; }

    public LocalDateTime getDateMiseAJour() { return dateMiseAJour; }
    public void setDateMiseAJour(LocalDateTime dateMiseAJour) { this.dateMiseAJour = dateMiseAJour; }

    public List<DemandeModification> getDemandes() { return demandes; }
    public void setDemandes(List<DemandeModification> demandes) { this.demandes = demandes; }
}
