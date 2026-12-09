package tn.isims.oliveconnect.signalements.modele;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/**
 * Alerte signalée par un agriculteur (fiche 2.4.5) — UML : Signalement.
 * Associations : « crée » Agriculteur, « concerne » Verger.
 * ⚠ Ajouts : latitude, longitude, photo, responsableId (prise en charge), decision, dateTraitement ;
 *   statut typé par l'énumération StatutSignalement.
 */
// XML (étape 7) : type SignalementType de signalements.xsd
@XmlType(propOrder = {"dateSignalement", "type", "description", "gravite", "statut", "latitude", "longitude",
        "photo", "decision", "dateTraitement", "suivis"})
public class Signalement implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Verger concerné. */
    @XmlAttribute(name = "vergerRef")
    private Long vergerId;
    /** Agriculteur qui a créé l'alerte. */
    @XmlAttribute(name = "agriculteurRef")
    private Long agriculteurId;
    /** Date et heure. */
    private LocalDateTime dateSignalement;
    /** Maturité optimale, Pluie, Ravageurs ou Autre. */
    private String type;
    /** Description de la situation. */
    private String description;
    /** Faible, Moyenne ou Élevée. */
    private String gravite;
    /** Statut (cycle de vie ⚠ à ajouter). */
    private StatutSignalement statut;
    /** ⚠ Position GPS de l'alerte. */
    private double latitude;
    /** ⚠ Position GPS de l'alerte. */
    private double longitude;
    /** ⚠ Photo jointe (data URL), ou null. */
    private String photo;
    /** ⚠ Responsable de collecte qui a pris l'alerte en charge. */
    @XmlAttribute(name = "responsableRef")
    private Long responsableId;
    /** ⚠ Décision prise (RECOLTE_URGENTE, INTERVENTION, REJET…). */
    private String decision;
    /** ⚠ Date du traitement. */
    private LocalDateTime dateTraitement;
    /**
     * Composition UML « un Signalement contient son historique » (SuiviSignalement), utilisée pour le XML :
     * dans l'application, l'historique est rangé dans son propre dépôt.
     */
    @XmlElement(name = "suivi")
    @JsonIgnore
    private List<SuiviSignalement> suivis = new ArrayList<>();

    public Signalement() {
    }

    /** UML : creer(donnees) — une alerte naît « Nouvelle ». */
    public Signalement(Long vergerId, Long agriculteurId, LocalDateTime dateSignalement, String type, String description,
                       String gravite, double latitude, double longitude, String photo) {
        if (type == null || type.isBlank()) {
            throw new RegleMetierException("Le type d'alerte est obligatoire.");
        }
        if (description == null || description.isBlank()) {
            throw new RegleMetierException("La description est obligatoire.");
        }
        this.vergerId = vergerId;
        this.agriculteurId = agriculteurId;
        this.dateSignalement = dateSignalement;
        this.type = type;
        this.description = description;
        this.gravite = gravite;
        this.latitude = latitude;
        this.longitude = longitude;
        this.photo = photo == null || photo.isBlank() ? null : photo;
        this.statut = StatutSignalement.NOUVELLE;
    }

    // ---------- Comportement métier ----------

    /** UML : setStatut(statut) — contrôlé par le cycle de vie ; renvoie la ligne d'historique. */
    public SuiviSignalement setStatut(StatutSignalement nouveau, String commentaire, LocalDateTime horodatage) {
        if (statut != null && statut != nouveau && !statut.peutPasserA(nouveau)) {
            throw new TransitionInterditeException("l'alerte", statut, nouveau);
        }
        statut = nouveau;
        return new SuiviSignalement(id, horodatage, commentaire, nouveau);
    }

    /** Prise en charge ; E1 de 2.4.12 : refusée si un autre responsable l'a déjà prise. */
    public SuiviSignalement prendreEnCharge(Long responsable, String nomResponsable, LocalDateTime horodatage) {
        if (statut == StatutSignalement.EN_COURS && responsableId != null && !responsableId.equals(responsable)) {
            throw new RegleMetierException("Alerte déjà prise en charge par un autre responsable.");
        }
        responsableId = responsable;
        return setStatut(StatutSignalement.EN_COURS, "Prise en charge par " + nomResponsable + ".", horodatage);
    }

    /** UML : traiter(decision) — décision et commentaire obligatoires (E2). */
    public SuiviSignalement traiter(String decisionPrise, String commentaire, boolean rejet, LocalDateTime horodatage) {
        if (decisionPrise == null || decisionPrise.isBlank() || commentaire == null || commentaire.isBlank()) {
            throw new RegleMetierException("La décision et le commentaire sont obligatoires.");
        }
        decision = decisionPrise;
        dateTraitement = horodatage;
        return setStatut(rejet ? StatutSignalement.REJETEE : StatutSignalement.TRAITEE, commentaire, horodatage);
    }

    /** Vrai tant que l'alerte n'est ni traitée ni rejetée. */
    public boolean estOuverte() {
        return !statut.estFinal();
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getVergerId() { return vergerId; }
    public void setVergerId(Long vergerId) { this.vergerId = vergerId; }

    public Long getAgriculteurId() { return agriculteurId; }
    public void setAgriculteurId(Long agriculteurId) { this.agriculteurId = agriculteurId; }

    public LocalDateTime getDateSignalement() { return dateSignalement; }
    public void setDateSignalement(LocalDateTime dateSignalement) { this.dateSignalement = dateSignalement; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getGravite() { return gravite; }
    public void setGravite(String gravite) { this.gravite = gravite; }

    public StatutSignalement getStatut() { return statut; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo == null || photo.isBlank() ? null : photo; }

    public Long getResponsableId() { return responsableId; }
    public void setResponsableId(Long responsableId) { this.responsableId = responsableId; }

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }

    public LocalDateTime getDateTraitement() { return dateTraitement; }
    public void setDateTraitement(LocalDateTime dateTraitement) { this.dateTraitement = dateTraitement; }

    public List<SuiviSignalement> getSuivis() { return suivis; }
    public void setSuivis(List<SuiviSignalement> suivis) { this.suivis = suivis; }
}
