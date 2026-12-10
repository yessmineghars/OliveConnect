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
import tn.isims.oliveconnect.ressources.modele.Affectation;

/**
 * Tournée de collecte : regroupe des récoltes, reçoit des affectations de ressources.
 * Associations : « dirige » ChefEquipe (chefEquipeId), « planifie » ResponsableCollecte
 * (responsableCollecteId), ⚠ destination Pressoir (pressoirId).
 * ⚠ Ajout : etapeCourante.
 */
// XML (étape 7) : type TourneeType de tournees.xsd
@XmlType(propOrder = {"date", "creneau", "poidsEstimeKg", "statut", "etapeCourante", "affectations", "suivis"})
public class Tournee implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Jour de la tournée. */
    private LocalDate date;
    /** Créneau : 1 = matin, 2 = après-midi. */
    private int creneau;
    /** Poids estimé total des récoltes regroupées. */
    private double poidsEstimeKg;
    /** Statut (cycle de vie fig. 3.12). */
    private StatutTournee statut;
    /** Chef d'équipe qui dirige la tournée. */
    @XmlAttribute(name = "chefEquipeRef")
    private Long chefEquipeId;
    /** Responsable de collecte qui l'a planifiée. */
    @XmlAttribute(name = "responsableCollecteRef")
    private Long responsableCollecteId;
    /** ⚠ Pressoir de destination. */
    @XmlAttribute(name = "pressoirRef")
    private Long pressoirId;
    /** ⚠ Dernière étape atteinte sur le terrain. */
    private String etapeCourante;
    /**
     * Composition UML « une Tournée contient ses Affectations » (1..*), utilisée pour le XML :
     * dans l'application, les affectations sont rangées dans leur propre dépôt.
     * Le gestionnaire des échanges XML remplit cette liste juste avant d'écrire le document.
     * @JsonIgnore : elle n'apparaît pas dans les réponses JSON de l'API.
     */
    @XmlElement(name = "affectation")
    @JsonIgnore
    private List<Affectation> affectations = new ArrayList<>();
    /**
     * Composition UML « une Tournée garde son historique » (SuiviTournee), utilisée pour le XML (étape 10),
     * remplie par le gestionnaire des échanges XML comme les affectations.
     */
    @XmlElement(name = "suivi")
    @JsonIgnore
    private List<SuiviTournee> suivis = new ArrayList<>();

    /** Constructeur vide (relecture JSON / XML / BaseX). */
    public Tournee() {
    }

    /** UML : creer(date, creneau, statut) — une tournée naît « Planifiée ». */
    public Tournee(LocalDate date, int creneau, double poidsEstimeKg, Long chefEquipeId,
                   Long responsableCollecteId, Long pressoirId) {
        verifierCreneau(creneau);
        this.date = date;
        this.creneau = creneau;
        this.poidsEstimeKg = poidsEstimeKg;
        this.chefEquipeId = chefEquipeId;
        this.responsableCollecteId = responsableCollecteId;
        this.pressoirId = pressoirId;
        this.statut = StatutTournee.PLANIFIEE;
    }

    // ---------- Comportement métier ----------

    private static void verifierCreneau(int creneau) {
        if (creneau != 1 && creneau != 2) {
            throw new RegleMetierException("Le créneau doit être 1 (matin) ou 2 (après-midi).");
        }
    }

    /**
     * UML : setStatut(statut) — contrôle le diagramme 3.12 et renvoie la ligne d'historique
     * (SuiviTournee) à enregistrer.
     */
    public SuiviTournee setStatut(StatutTournee nouveau, LocalDateTime horodatage) {
        if (statut == null) {             // première affectation (relecture des données) : pas d'historique
            statut = nouveau;
            return null;
        }
        if (!statut.peutPasserA(nouveau)) {
            throw new TransitionInterditeException("la tournée", statut, nouveau);
        }
        StatutTournee ancien = statut;
        statut = nouveau;
        return new SuiviTournee(id, horodatage, ancien, nouveau, null);
    }

    /** UML : modifier(date, creneau) — seulement tant que la tournée est planifiée. */
    public void modifier(LocalDate nouvelleDate, int nouveauCreneau) {
        if (statut != StatutTournee.PLANIFIEE) {
            throw new RegleMetierException("Seule une tournée planifiée peut être modifiée.");
        }
        verifierCreneau(nouveauCreneau);
        this.date = nouvelleDate;
        this.creneau = nouveauCreneau;
    }

    public SuiviTournee demarrer(LocalDateTime horodatage) {
        etapeCourante = "Démarrage";
        return setStatut(StatutTournee.EN_COURS, horodatage);
    }

    public SuiviTournee terminer(LocalDateTime horodatage) {
        etapeCourante = "Fin de tournée";
        return setStatut(StatutTournee.TERMINEE, horodatage);
    }

    public SuiviTournee annuler(LocalDateTime horodatage) {
        return setStatut(StatutTournee.ANNULEE, horodatage);
    }

    /** Étape intermédiaire sur le terrain (la tournée reste « En cours »). */
    public SuiviTournee enregistrerEtape(String etape, LocalDateTime horodatage) {
        if (statut != StatutTournee.EN_COURS) {
            throw new RegleMetierException("Une étape ne peut être enregistrée que sur une tournée en cours.");
        }
        etapeCourante = etape;
        return new SuiviTournee(id, horodatage, statut, statut, etape);
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public int getCreneau() { return creneau; }
    public void setCreneau(int creneau) { this.creneau = creneau; }

    public double getPoidsEstimeKg() { return poidsEstimeKg; }
    public void setPoidsEstimeKg(double poidsEstimeKg) { this.poidsEstimeKg = poidsEstimeKg; }

    public StatutTournee getStatut() { return statut; }

    public Long getChefEquipeId() { return chefEquipeId; }
    public void setChefEquipeId(Long chefEquipeId) { this.chefEquipeId = chefEquipeId; }

    public Long getResponsableCollecteId() { return responsableCollecteId; }
    public void setResponsableCollecteId(Long responsableCollecteId) { this.responsableCollecteId = responsableCollecteId; }

    public Long getPressoirId() { return pressoirId; }
    public void setPressoirId(Long pressoirId) { this.pressoirId = pressoirId; }

    public String getEtapeCourante() { return etapeCourante; }
    public void setEtapeCourante(String etapeCourante) { this.etapeCourante = etapeCourante; }

    public List<Affectation> getAffectations() { return affectations; }
    public void setAffectations(List<Affectation> affectations) { this.affectations = affectations; }
    public List<SuiviTournee> getSuivis() { return suivis; }
    public void setSuivis(List<SuiviTournee> suivis) { this.suivis = suivis; }
}
