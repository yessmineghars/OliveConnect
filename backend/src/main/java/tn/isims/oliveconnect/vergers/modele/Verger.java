package tn.isims.oliveconnect.vergers.modele;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDateTime;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;

/**
 * Verger d'un agriculteur (association « possède » : agriculteurId).
 * ⚠ Ajouts à la conception : variete, latitude, longitude, nombreArbres, dateMiseAJour.
 */
// XML (étape 7) : type VergerType de vergers.xsd, éléments dans le même ordre
@XmlType(propOrder = {"nom", "localisation", "latitude", "longitude", "surface", "nombreArbres", "variete", "niveauMaturite", "statut", "dateMiseAJour"})
public class Verger implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Nom du verger (ex. « Verger Agareb 1 »). */
    private String nom;
    /** Zone / délégation. */
    private String localisation;
    /** ⚠ Position GPS (carte). */
    private double latitude;
    /** ⚠ Position GPS (carte). */
    private double longitude;
    /** Superficie en hectares (> 0). */
    private double surface;
    /** ⚠ Nombre d'arbres (fiche 2.4.3). */
    private int nombreArbres;
    /** ⚠ Variété d'olives principale. */
    private String variete;
    /** Niveau de maturité. */
    private NiveauMat niveauMaturite;
    /** Statut de récolte du verger. */
    private StatutVerger statut;
    /** Propriétaire (association « possède »). */
    @XmlAttribute(name = "agriculteurRef")
    private Long agriculteurId;
    /** ⚠ Horodatage de la dernière modification. */
    private LocalDateTime dateMiseAJour;

    /** Constructeur vide (utilisé pour relire les données : JSON, XML, BaseX). */
    public Verger() {
    }

    /** Nouveau verger : immature et non récolté au départ. */
    public Verger(String nom, String localisation, double surface, int nombreArbres, String variete,
                  double latitude, double longitude, Long agriculteurId) {
        verifier(nom, localisation, surface, nombreArbres);
        this.nom = nom;
        this.localisation = localisation;
        this.surface = surface;
        this.nombreArbres = nombreArbres;
        this.variete = variete;
        this.latitude = latitude;
        this.longitude = longitude;
        this.agriculteurId = agriculteurId;
        this.niveauMaturite = NiveauMat.IMMATURE;
        this.statut = StatutVerger.NON_RECOLTE;
    }

    // ---------- Comportement métier ----------

    /** Règles communes à la création et à la modification. */
    private static void verifier(String nom, String localisation, double surface, int nombreArbres) {
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom du verger est obligatoire.");
        }
        if (localisation == null || localisation.isBlank()) {          // fiche 2.4.3, E1 (ajouté à l'étape 10)
            throw new RegleMetierException("La localisation du verger est obligatoire.");
        }
        if (surface <= 0) {
            throw new RegleMetierException("La superficie doit être un nombre positif.");
        }
        if (nombreArbres < 1) {
            throw new RegleMetierException("Le nombre d'arbres doit être au moins 1.");
        }
    }

    /** Modification des informations par l'agriculteur (fiche 2.4.3). */
    public void modifierInformations(String nom, String localisation, double surface, int nombreArbres,
                                     String variete, double latitude, double longitude, LocalDateTime horodatage) {
        verifier(nom, localisation, surface, nombreArbres);
        this.nom = nom;
        this.localisation = localisation;
        this.surface = surface;
        this.nombreArbres = nombreArbres;
        this.variete = variete;
        this.latitude = latitude;
        this.longitude = longitude;
        this.dateMiseAJour = horodatage;
    }

    /** UML : modifierStatut(statut) — appelé quand le chef d'équipe saisit l'avancement. */
    public void modifierStatut(StatutVerger nouveauStatut, LocalDateTime horodatage) {
        this.statut = nouveauStatut;
        this.dateMiseAJour = horodatage;
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getLocalisation() { return localisation; }
    public void setLocalisation(String localisation) { this.localisation = localisation; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getSurface() { return surface; }
    public void setSurface(double surface) { this.surface = surface; }

    public int getNombreArbres() { return nombreArbres; }
    public void setNombreArbres(int nombreArbres) { this.nombreArbres = nombreArbres; }

    public String getVariete() { return variete; }
    public void setVariete(String variete) { this.variete = variete; }

    public NiveauMat getNiveauMaturite() { return niveauMaturite; }
    public void setNiveauMaturite(NiveauMat niveauMaturite) { this.niveauMaturite = niveauMaturite; }

    public StatutVerger getStatut() { return statut; }
    public void setStatut(StatutVerger statut) { this.statut = statut; }

    public Long getAgriculteurId() { return agriculteurId; }
    public void setAgriculteurId(Long agriculteurId) { this.agriculteurId = agriculteurId; }

    public LocalDateTime getDateMiseAJour() { return dateMiseAJour; }
    public void setDateMiseAJour(LocalDateTime dateMiseAJour) { this.dateMiseAJour = dateMiseAJour; }
}
