package tn.isims.oliveconnect.ressources.modele;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDateTime;
import java.util.Set;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/**
 * Ressource de la coopérative (classe abstraite) : Ouvrier ou Materiel.
 * Association « gère » : ResponsableLogistique (responsableLogistiqueId).
 * Chaque sous-classe fournit SON diagramme d'états (polymorphisme).
 * ⚠ Ajout : dateMiseAJour.
 */
// XML : RessourceType (abstrait) de ressources.xsd ; les sous-classes ajoutent leurs éléments après
@XmlType(propOrder = {"nom", "statut", "dateMiseAJour"})
public abstract class Ressource implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Nom (ex. « Benne B1 », « Ali Chaabane »). */
    private String nom;
    /** Statut courant. */
    private StatutRessource statut;
    /** Responsable logistique qui gère la ressource. */
    @XmlAttribute(name = "responsableLogistiqueRef")
    private Long responsableLogistiqueId;
    /** ⚠ Horodatage de la dernière modification. */
    private LocalDateTime dateMiseAJour;

    /** Constructeur vide (relecture JSON / XML / BaseX). */
    protected Ressource() {
    }

    /** Création : toute ressource commence « Disponible ». */
    protected Ressource(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom de la ressource est obligatoire.");
        }
        this.nom = nom;
        this.statut = StatutRessource.DISPONIBLE;
    }

    // ---------- Comportement métier ----------

    /** Transitions autorisées depuis un statut : propres à chaque sous-classe. */
    protected abstract Set<StatutRessource> suivants(StatutRessource depuis);

    /** Vrai si le diagramme de la sous-classe autorise le passage vers « cible ». */
    public boolean peutPasserA(StatutRessource cible) {
        return suivants(statut).contains(cible);
    }

    /** UML : setStatut(statut) — contrôlé par le diagramme de la sous-classe. */
    public void setStatut(StatutRessource nouveau) {
        if (statut == null) {                 // première affectation (relecture des données)
            statut = nouveau;
            return;
        }
        if (!peutPasserA(nouveau)) {
            throw new TransitionInterditeException("« " + nom + " »", statut, nouveau);
        }
        statut = nouveau;
    }

    /** Affectation à une tournée : Disponible → Affecté. */
    public void affecter() {
        setStatut(StatutRessource.AFFECTE);
    }

    /** UML : liberer() — fin de collecte : Affecté → Disponible. */
    public void liberer() {
        setStatut(StatutRessource.DISPONIBLE);
    }

    /** Type concret (« Ouvrier », « Tracteur », « Benne », « Materiel »). */
    public String getType() {
        return getClass().getSimpleName();
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public StatutRessource getStatut() { return statut; }

    public Long getResponsableLogistiqueId() { return responsableLogistiqueId; }
    public void setResponsableLogistiqueId(Long responsableLogistiqueId) { this.responsableLogistiqueId = responsableLogistiqueId; }

    public LocalDateTime getDateMiseAJour() { return dateMiseAJour; }
    public void setDateMiseAJour(LocalDateTime dateMiseAJour) { this.dateMiseAJour = dateMiseAJour; }
}
