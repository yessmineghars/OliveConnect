package tn.isims.oliveconnect.ressources.modele;

import jakarta.xml.bind.annotation.XmlType;
import tn.isims.oliveconnect.commun.RegleMetierException;

/** Benne (sous-classe de Materiel) : sa capacité limite les quantités transportées. */
// XML : BenneType = extension de MaterielType
@XmlType(propOrder = {"capaciteKg"})
public class Benne extends Materiel {

    /** Capacité en kg (> 0). */
    private double capaciteKg;

    public Benne() {
    }

    public Benne(String nom, int reference, double capaciteKg) {
        super(nom, reference, "Benne", 1);
        if (capaciteKg <= 0) {
            throw new RegleMetierException("La capacité de la benne doit être supérieure à 0.");
        }
        this.capaciteKg = capaciteKg;
    }

    // ---------- Accesseurs ----------

    public double getCapaciteKg() { return capaciteKg; }
    public void setCapaciteKg(double capaciteKg) { this.capaciteKg = capaciteKg; }
}
