package tn.isims.oliveconnect.echangesxml.document;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Étape 9 : document XML {@code <capacitePressoir>} (schéma capacite-pressoir.xsd) envoyé par le système
 * d'un pressoir SIMULÉ : combien de kilos il peut encore traiter. Met à jour Pressoir.capaciteDisponibleKg.
 */
@XmlRootElement(name = "capacitePressoir")
@XmlType(propOrder = {"capaciteDisponibleKg", "commentaire"})
public class DocumentCapacitePressoir {

    /** Le pressoir concerné (Pressoir.id). */
    @XmlAttribute(name = "pressoirRef", required = true)
    private Long pressoirId;

    @XmlAttribute(required = true)
    private LocalDateTime dateEmission;

    /** Kilogrammes : au plus 2 chiffres après la virgule (type XSD Kilogrammes). */
    private BigDecimal capaciteDisponibleKg;

    /** Facultatif. */
    private String commentaire;

    public DocumentCapacitePressoir() {
    }

    public DocumentCapacitePressoir(Long pressoirId, LocalDateTime dateEmission, double capaciteDisponibleKg,
                                    String commentaire) {
        this.pressoirId = pressoirId;
        this.dateEmission = dateEmission;
        this.capaciteDisponibleKg = BigDecimal.valueOf(capaciteDisponibleKg).setScale(2, RoundingMode.HALF_UP);
        this.commentaire = commentaire;
    }

    public Long getPressoirId() { return pressoirId; }
    public LocalDateTime getDateEmission() { return dateEmission; }
    public double getCapaciteDisponibleKg() { return capaciteDisponibleKg.doubleValue(); }
    public String getCommentaire() { return commentaire; }
}
