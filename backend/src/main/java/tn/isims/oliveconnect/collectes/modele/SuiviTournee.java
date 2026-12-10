package tn.isims.oliveconnect.collectes.modele;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnore;
import tn.isims.oliveconnect.commun.Identifiable;

/**
 * Historique d'une tournée (association « possède » avec Tournee) :
 * une ligne par changement de statut ou par étape.
 * ⚠ Ajout : etape (« Verger terminé », « Départ vers le pressoir »).
 */
// XML : SuiviTourneeType de tournees.xsd (étape 10 : annotations alignées sur le schéma)
@XmlType(propOrder = {"dateMiseAJour", "ancienStatut", "nouveauStatut", "etape"})
public class SuiviTournee implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute(name = "id")
    private Long idSuivi;
    /** Tournée suivie. */
    @XmlAttribute(name = "tourneeRef")
    private Long tourneeId;
    /** Date et heure de l'événement. */
    private LocalDateTime dateMiseAJour;
    /** Statut avant. */
    private StatutTournee ancienStatut;
    /** Statut après. */
    private StatutTournee nouveauStatut;
    /** ⚠ Étape intermédiaire (null pour un simple changement de statut). */
    private String etape;

    /** Constructeur vide (relecture JSON / XML / BaseX). */
    public SuiviTournee() {
    }

    /** UML : enregistrer(ancienStatut, nouveauStatut). */
    public SuiviTournee(Long tourneeId, LocalDateTime dateMiseAJour, StatutTournee ancienStatut,
                        StatutTournee nouveauStatut, String etape) {
        this.tourneeId = tourneeId;
        this.dateMiseAJour = dateMiseAJour;
        this.ancienStatut = ancienStatut;
        this.nouveauStatut = nouveauStatut;
        this.etape = etape;
    }

    // ---------- Identifiable ----------

    /** Clé générique utilisée par les dépôts : c'est l'attribut UML idSuivi. */
    @Override
    public Long getId() { return idSuivi; }

    @Override
    public void setId(Long id) { this.idSuivi = id; }

    // ---------- Accesseurs ----------

    /** Nom UML ; caché du JSON, qui expose déjà « id ». */
    @JsonIgnore
    public Long getIdSuivi() { return idSuivi; }
    public void setIdSuivi(Long idSuivi) { this.idSuivi = idSuivi; }

    public Long getTourneeId() { return tourneeId; }
    public void setTourneeId(Long tourneeId) { this.tourneeId = tourneeId; }

    public LocalDateTime getDateMiseAJour() { return dateMiseAJour; }
    public void setDateMiseAJour(LocalDateTime dateMiseAJour) { this.dateMiseAJour = dateMiseAJour; }

    public StatutTournee getAncienStatut() { return ancienStatut; }
    public void setAncienStatut(StatutTournee ancienStatut) { this.ancienStatut = ancienStatut; }

    public StatutTournee getNouveauStatut() { return nouveauStatut; }
    public void setNouveauStatut(StatutTournee nouveauStatut) { this.nouveauStatut = nouveauStatut; }

    public String getEtape() { return etape; }
    public void setEtape(String etape) { this.etape = etape; }
}
