package tn.isims.oliveconnect.ressources.modele;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDate;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;

/** Période d'indisponibilité d'une ressource (panne, absence) — association Ressource 1 — * Disponibilite. */
// XML : DisponibiliteType de ressources.xsd
@XmlType(propOrder = {"dateDebut", "dateFin", "motif"})
public class Disponibilite implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Ressource concernée. */
    @XmlAttribute(name = "ressourceRef")
    private Long ressourceId;
    /** Premier jour d'indisponibilité. */
    private LocalDate dateDebut;
    /** Dernier jour d'indisponibilité. */
    private LocalDate dateFin;
    /** Motif (panne, absence…). */
    private String motif;

    public Disponibilite() {
    }

    /** UML : declarerIndisponibilite(ressource, periode, motif). */
    public Disponibilite(Long ressourceId, LocalDate dateDebut, LocalDate dateFin, String motif) {
        if (dateFin.isBefore(dateDebut)) {
            throw new RegleMetierException("La fin doit être après le début.");
        }
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif est obligatoire.");
        }
        this.ressourceId = ressourceId;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.motif = motif;
    }

    // ---------- Comportement métier ----------

    /** Vrai si le jour donné est dans la période. */
    public boolean couvre(LocalDate jour) {
        return !jour.isBefore(dateDebut) && !jour.isAfter(dateFin);
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRessourceId() { return ressourceId; }
    public void setRessourceId(Long ressourceId) { this.ressourceId = ressourceId; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
}
