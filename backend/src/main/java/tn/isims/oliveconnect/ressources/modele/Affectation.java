package tn.isims.oliveconnect.ressources.modele;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlTransient;
import java.time.LocalDate;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/**
 * Affectation d'une ressource à une tournée sur une période — cycle de vie fig. 3.13 :
 * Planifiée → En cours → Terminée ; Planifiée ou En cours → Annulée.
 */
// XML : AffectationType de tournees.xsd
@XmlType(propOrder = {"dateDebut", "dateFin", "statut"})
public class Affectation implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Ressource affectée (association « concerne »). */
    @XmlAttribute(name = "ressourceRef")
    private Long ressourceId;
    /** Tournée qui reçoit la ressource (association « reçoit »). */
    @XmlTransient   // dans le XML, l'affectation est rangée DANS sa tournée
    private Long tourneeId;
    /** Début de l'affectation. */
    private LocalDate dateDebut;
    /** Fin de l'affectation. */
    private LocalDate dateFin;
    /** Statut (fig. 3.13). */
    private StatutAffectation statut;

    public Affectation() {
    }

    /** UML : creer(ressource, tournee) — une affectation naît « Planifiée ». */
    public Affectation(Long ressourceId, Long tourneeId, LocalDate dateDebut, LocalDate dateFin) {
        if (dateFin.isBefore(dateDebut)) {
            throw new RegleMetierException("La fin doit être après le début.");
        }
        this.ressourceId = ressourceId;
        this.tourneeId = tourneeId;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.statut = StatutAffectation.PLANIFIEE;
    }

    // ---------- Comportement métier ----------

    public void setStatut(StatutAffectation nouveau) {
        if (statut != null && !statut.peutPasserA(nouveau)) {
            throw new TransitionInterditeException("l'affectation", statut, nouveau);
        }
        statut = nouveau;
    }

    /** demarrerTournee. */
    public void demarrer() {
        setStatut(StatutAffectation.EN_COURS);
    }

    /** finCollecte. */
    public void terminer() {
        setStatut(StatutAffectation.TERMINEE);
    }

    /** annulerAffectation, annulerTournee, declarerIndisponibilite. */
    public void annuler() {
        setStatut(StatutAffectation.ANNULEE);
    }

    /** Vrai si l'affectation occupe encore la ressource (planifiée ou en cours). */
    public boolean estActive() {
        return statut == StatutAffectation.PLANIFIEE || statut == StatutAffectation.EN_COURS;
    }

    /** Vrai si le jour donné est dans la période. */
    public boolean couvre(LocalDate jour) {
        return !jour.isBefore(dateDebut) && !jour.isAfter(dateFin);
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRessourceId() { return ressourceId; }
    public void setRessourceId(Long ressourceId) { this.ressourceId = ressourceId; }

    public Long getTourneeId() { return tourneeId; }
    public void setTourneeId(Long tourneeId) { this.tourneeId = tourneeId; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public StatutAffectation getStatut() { return statut; }
}
