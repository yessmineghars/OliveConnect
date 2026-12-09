package tn.isims.oliveconnect.signalements.modele;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlTransient;
import java.time.LocalDateTime;
import tn.isims.oliveconnect.commun.Identifiable;

/** Historique du traitement d'une alerte (association « historise »). */
// XML : SuiviSignalementType de signalements.xsd
@XmlType(propOrder = {"date", "commentaire", "nouveauStatut", "photo"})
public class SuiviSignalement implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Alerte suivie. */
    @XmlTransient   // dans le XML, le suivi est rangé DANS son signalement
    private Long signalementId;
    /** Date et heure. */
    private LocalDateTime date;
    /** Commentaire du traitement. */
    private String commentaire;
    /** Statut après le traitement. */
    private StatutSignalement nouveauStatut;
    /** ⚠ Photo jointe à un complément de l'agriculteur (data URL), ou null. */
    private String photo;

    public SuiviSignalement() {
    }

    /** UML : enregistrer(commentaire, nouveauStatut). */
    public SuiviSignalement(Long signalementId, LocalDateTime date, String commentaire, StatutSignalement nouveauStatut) {
        this.signalementId = signalementId;
        this.date = date;
        this.commentaire = commentaire;
        this.nouveauStatut = nouveauStatut;
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSignalementId() { return signalementId; }
    public void setSignalementId(Long signalementId) { this.signalementId = signalementId; }

    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }

    public StatutSignalement getNouveauStatut() { return nouveauStatut; }
    public void setNouveauStatut(StatutSignalement nouveauStatut) { this.nouveauStatut = nouveauStatut; }

    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo == null || photo.isBlank() ? null : photo; }
}
