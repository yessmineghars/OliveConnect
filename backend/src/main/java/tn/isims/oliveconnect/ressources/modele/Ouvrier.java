package tn.isims.oliveconnect.ressources.modele;

import jakarta.xml.bind.annotation.XmlType;
import java.util.Set;

/**
 * Ouvrier saisonnier — cycle de vie fig. 3.14 :
 * Disponible ⇄ Affecté ; Disponible ⇄ Indisponible ; Affecté → Indisponible.
 */
// XML : OuvrierType = extension de RessourceType
@XmlType(propOrder = {"fonction", "telephone"})
public class Ouvrier extends Ressource {

    /** Compétences (ex. cueilleur, conducteur). */
    private String fonction;
    /** Contact. */
    private String telephone;

    public Ouvrier() {
    }

    public Ouvrier(String nom, String fonction, String telephone) {
        super(nom);
        this.fonction = fonction;
        this.telephone = telephone;
    }

    // ---------- Comportement métier ----------

    @Override
    protected Set<StatutRessource> suivants(StatutRessource depuis) {
        return switch (depuis) {
            case DISPONIBLE -> Set.of(StatutRessource.AFFECTE, StatutRessource.INDISPONIBLE);
            case AFFECTE -> Set.of(StatutRessource.DISPONIBLE, StatutRessource.INDISPONIBLE);
            case INDISPONIBLE -> Set.of(StatutRessource.DISPONIBLE);
            default -> Set.of();              // un ouvrier n'est jamais « en maintenance » ni « hors service »
        };
    }

    /** declarerIndisponibilite (absence) : Disponible ou Affecté → Indisponible. */
    public void declarerIndisponibilite() {
        setStatut(StatutRessource.INDISPONIBLE);
    }

    /** finIndisponibilite : Indisponible → Disponible. */
    public void finIndisponibilite() {
        setStatut(StatutRessource.DISPONIBLE);
    }

    // ---------- Accesseurs ----------

    public String getFonction() { return fonction; }
    public void setFonction(String fonction) { this.fonction = fonction; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
}
