package tn.isims.oliveconnect.pressoirs.modele;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;
import com.fasterxml.jackson.annotation.JsonIgnore;

import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;

/** Pressoir de la coopérative. ⚠ Ajout : localisation. */
// XML : PressoirType de pressoirs.xsd
@XmlType(propOrder = {"nom", "localisation", "capaciteDisponibleKg"})
public class Pressoir implements Identifiable {

    /** Identifiant unique. */
    @XmlAttribute
    private Long id;
    /** Nom (ex. « Pressoir Nord »). */
    private String nom;
    /** ⚠ Zone. */
    private String localisation;
    /** Capacité de traitement disponible en kg. */
    private double capaciteDisponibleKg;

    public Pressoir() {
    }

    public Pressoir(String nom, String localisation, double capaciteDisponibleKg) {
        this.nom = nom;
        this.localisation = localisation;
        mettreAJourCapacite(capaciteDisponibleKg);
    }

    // ---------- Comportement métier ----------

    /** UML : getCapaciteDisponible(). Caché du JSON (doublon de capaciteDisponibleKg). */
    @JsonIgnore
    public double getCapaciteDisponible() {
        return capaciteDisponibleKg;
    }

    /** UML : mettreAJourCapacite(poids) — la capacité ne peut pas être négative. */
    public void mettreAJourCapacite(double capaciteKg) {
        if (capaciteKg < 0) {
            throw new RegleMetierException("La capacité ne peut pas être négative.");
        }
        this.capaciteDisponibleKg = capaciteKg;
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getLocalisation() { return localisation; }
    public void setLocalisation(String localisation) { this.localisation = localisation; }

    public double getCapaciteDisponibleKg() { return capaciteDisponibleKg; }
    public void setCapaciteDisponibleKg(double capaciteDisponibleKg) { this.capaciteDisponibleKg = capaciteDisponibleKg; }
}
