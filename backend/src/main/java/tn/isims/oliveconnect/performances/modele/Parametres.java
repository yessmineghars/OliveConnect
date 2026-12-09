package tn.isims.oliveconnect.performances.modele;

import java.util.ArrayList;
import java.util.List;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;

/**
 * ⚠ Classe ajoutée : seuils paramétrables par l'administrateur (fiche 2.4.11)
 * et liste des variétés proposées.
 */
public class Parametres implements Identifiable {

    /** Identifiant (un seul jeu de paramètres). */
    private Long id;
    /** Maturité minimale pour planifier une récolte. */
    private NiveauMat maturiteMinimale;
    /** Pluie maximale tolérée (mm) le jour de la tournée. */
    private int pluieMaxMm;
    /** Variétés d'olives proposées dans les formulaires. */
    private List<String> varietes;

    public Parametres() {
    }

    public Parametres(NiveauMat maturiteMinimale, int pluieMaxMm, List<String> varietes) {
        if (pluieMaxMm < 0) {
            throw new RegleMetierException("La pluie maximale ne peut pas être négative.");
        }
        this.maturiteMinimale = maturiteMinimale;
        this.pluieMaxMm = pluieMaxMm;
        this.varietes = new ArrayList<>(varietes);
    }

    // ---------- Comportement métier ----------

    /** Vrai si le niveau de maturité atteint le seuil (ordre de l'énumération). */
    public boolean maturiteSuffisante(NiveauMat niveau) {
        return niveau.ordinal() >= maturiteMinimale.ordinal();
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public NiveauMat getMaturiteMinimale() { return maturiteMinimale; }
    public void setMaturiteMinimale(NiveauMat maturiteMinimale) { this.maturiteMinimale = maturiteMinimale; }

    public int getPluieMaxMm() { return pluieMaxMm; }
    public void setPluieMaxMm(int pluieMaxMm) { this.pluieMaxMm = pluieMaxMm; }

    public List<String> getVarietes() { return varietes; }
    public void setVarietes(List<String> varietes) { this.varietes = varietes; }
}
