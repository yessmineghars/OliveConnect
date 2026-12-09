package tn.isims.oliveconnect.ressources.modele;

import jakarta.xml.bind.annotation.XmlType;
import java.util.Set;
import tn.isims.oliveconnect.commun.RegleMetierException;

/**
 * Matériel — cycle de vie fig. 3.15 :
 * Disponible ⇄ Affecté ; Disponible ⇄ En maintenance ; Affecté → En maintenance ;
 * En maintenance → Hors service (puis suppression).
 * Les approvisionnements (filets, vibreurs) sont des Materiel avec une quantité (décision 9).
 */
// XML : MaterielType = extension de RessourceType
@XmlType(propOrder = {"reference", "typeMateriel", "quantite"})
public class Materiel extends Ressource {

    /** Identifiant du matériel (unique). */
    private int reference;
    /** Type (UML : type) : Filet, Vibreur, Tracteur, Benne… */
    private String typeMateriel;
    /** Quantité en stock (1 pour un tracteur ou une benne). */
    private double quantite;

    public Materiel() {
    }

    public Materiel(String nom, int reference, String typeMateriel, double quantite) {
        super(nom);
        if (reference <= 0) {
            throw new RegleMetierException("L'identifiant du matériel doit être un entier positif.");
        }
        if (quantite < 0) {
            throw new RegleMetierException("La quantité ne peut pas être négative.");
        }
        this.reference = reference;
        this.typeMateriel = typeMateriel;
        this.quantite = quantite;
    }

    // ---------- Comportement métier ----------

    @Override
    protected Set<StatutRessource> suivants(StatutRessource depuis) {
        return switch (depuis) {
            case DISPONIBLE -> Set.of(StatutRessource.AFFECTE, StatutRessource.EN_MAINTENANCE);
            case AFFECTE -> Set.of(StatutRessource.DISPONIBLE, StatutRessource.EN_MAINTENANCE);
            case EN_MAINTENANCE -> Set.of(StatutRessource.DISPONIBLE, StatutRessource.HORS_SERVICE);
            default -> Set.of();              // HORS_SERVICE : état final ; INDISPONIBLE : réservé aux ouvriers
        };
    }

    /** signalerPanne : Disponible ou Affecté → En maintenance. */
    public void signalerPanne() {
        setStatut(StatutRessource.EN_MAINTENANCE);
    }

    /** finMaintenance : En maintenance → Disponible. */
    public void finMaintenance() {
        setStatut(StatutRessource.DISPONIBLE);
    }

    /** declarerIrreparable : En maintenance → Hors service. */
    public void declarerIrreparable() {
        setStatut(StatutRessource.HORS_SERVICE);
    }

    /** supprimerMateriel : seulement depuis « Hors service » (fig. 3.15). */
    public boolean estSupprimable() {
        return getStatut() == StatutRessource.HORS_SERVICE;
    }

    /** Entrée (+) ou sortie (−) de stock ; le stock ne devient jamais négatif. */
    public void mouvementStock(double variation) {
        if (quantite + variation < 0) {
            throw new RegleMetierException("Sortie impossible : il n'y a que " + quantite + " en stock.");
        }
        quantite += variation;
    }

    // ---------- Accesseurs ----------

    public int getReference() { return reference; }
    public void setReference(int reference) { this.reference = reference; }

    public String getTypeMateriel() { return typeMateriel; }
    public void setTypeMateriel(String typeMateriel) { this.typeMateriel = typeMateriel; }

    public double getQuantite() { return quantite; }
    public void setQuantite(double quantite) { this.quantite = quantite; }
}
