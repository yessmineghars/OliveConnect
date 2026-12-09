package tn.isims.oliveconnect.pressoirs.modele;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDateTime;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.ressources.modele.Benne;

/**
 * Réception d'une benne au pressoir (fiche 2.4.15).
 * Associations : « provient de » Tournee, « concerne » Benne 0..1, « reçoit » Pressoir,
 * « enregistre » ResponsablePressoir.
 * ⚠ Ajouts : etatSanitaire, tauxImpuretes, conforme, commentaire.
 */
// XML : ReceptionOlivesType de pressoirs.xsd
@XmlType(propOrder = {"dateReception", "poids", "qualite", "etatSanitaire", "tauxImpuretes", "conforme", "commentaire"})
public class ReceptionOlives implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Tournée d'où proviennent les olives. */
    @XmlAttribute(name = "tourneeRef")
    private Long tourneeId;
    /** Benne réceptionnée. */
    @XmlAttribute(name = "benneRef")
    private Long benneId;
    /** Pressoir qui reçoit. */
    @XmlAttribute(name = "pressoirRef")
    private Long pressoirId;
    /** Responsable qui enregistre la réception. */
    @XmlAttribute(name = "responsablePressoirRef")
    private Long responsablePressoirId;
    /** Date et heure de réception. */
    private LocalDateTime dateReception;
    /** Poids net en kg. */
    private double poids;
    /** Catégorie (Extra, Première, Seconde). */
    private String qualite;
    /** ⚠ État sanitaire. */
    private String etatSanitaire;
    /** ⚠ Taux d'impuretés en %. */
    private double tauxImpuretes;
    /** ⚠ Faux si la qualité est jugée non conforme. */
    private boolean conforme;
    /** ⚠ Commentaire obligatoire si non conforme. */
    private String commentaire;

    public ReceptionOlives() {
    }

    /** UML : creer(idBenne, idPressoir, poids, qualite) — contrôle du poids et de la conformité. */
    public ReceptionOlives(Long tourneeId, Benne benne, Long pressoirId, Long responsablePressoirId,
                           LocalDateTime dateReception, double poids, String qualite, String etatSanitaire,
                           double tauxImpuretes, boolean conforme, String commentaire) {
        if (poids <= 0) {
            throw new RegleMetierException("Le poids doit être supérieur à 0.");
        }
        if (poids > benne.getCapaciteKg()) {
            throw new RegleMetierException("Poids incohérent : la benne contient au plus " + benne.getCapaciteKg() + " kg.");
        }
        if (tauxImpuretes < 0 || tauxImpuretes > 100) {
            throw new RegleMetierException("Le taux d'impuretés doit être entre 0 et 100 %.");
        }
        if (!conforme && (commentaire == null || commentaire.isBlank())) {
            throw new RegleMetierException("Le commentaire est obligatoire si la qualité est non conforme.");
        }
        this.tourneeId = tourneeId;
        this.benneId = benne.getId();
        this.pressoirId = pressoirId;
        this.responsablePressoirId = responsablePressoirId;
        this.dateReception = dateReception;
        this.poids = poids;
        this.qualite = qualite;
        this.etatSanitaire = etatSanitaire;
        this.tauxImpuretes = tauxImpuretes;
        this.conforme = conforme;
        this.commentaire = conforme ? null : commentaire;   // pas de commentaire = null (absent du XML)
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTourneeId() { return tourneeId; }
    public void setTourneeId(Long tourneeId) { this.tourneeId = tourneeId; }

    public Long getBenneId() { return benneId; }
    public void setBenneId(Long benneId) { this.benneId = benneId; }

    public Long getPressoirId() { return pressoirId; }
    public void setPressoirId(Long pressoirId) { this.pressoirId = pressoirId; }

    public Long getResponsablePressoirId() { return responsablePressoirId; }
    public void setResponsablePressoirId(Long responsablePressoirId) { this.responsablePressoirId = responsablePressoirId; }

    public LocalDateTime getDateReception() { return dateReception; }
    public void setDateReception(LocalDateTime dateReception) { this.dateReception = dateReception; }

    public double getPoids() { return poids; }
    public void setPoids(double poids) { this.poids = poids; }

    public String getQualite() { return qualite; }
    public void setQualite(String qualite) { this.qualite = qualite; }

    public String getEtatSanitaire() { return etatSanitaire; }
    public void setEtatSanitaire(String etatSanitaire) { this.etatSanitaire = etatSanitaire; }

    public double getTauxImpuretes() { return tauxImpuretes; }
    public void setTauxImpuretes(double tauxImpuretes) { this.tauxImpuretes = tauxImpuretes; }

    public boolean isConforme() { return conforme; }
    public void setConforme(boolean conforme) { this.conforme = conforme; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire == null || commentaire.isBlank() ? null : commentaire; }
}
