package tn.isims.oliveconnect.ressources.modele;

/** Tracteur (sous-classe de Materiel). */
public class Tracteur extends Materiel {

    /** Modèle du tracteur. */
    private String modele;

    public Tracteur() {
    }

    public Tracteur(String nom, int reference, String modele) {
        super(nom, reference, "Tracteur", 1);
        this.modele = modele;
    }

    // ---------- Accesseurs ----------

    public String getModele() { return modele; }
    public void setModele(String modele) { this.modele = modele; }
}
