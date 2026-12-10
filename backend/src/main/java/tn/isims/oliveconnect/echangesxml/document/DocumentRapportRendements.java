package tn.isims.oliveconnect.echangesxml.document;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import tn.isims.oliveconnect.performances.service.Indicateurs;

/**
 * Étape 9 : document XML {@code <rapportRendements>} (schéma rapport-rendements.xsd), produit
 * automatiquement à partir des indicateurs du tableau de bord (record Indicateurs) :
 * mêmes chiffres à l'écran et dans le rapport.
 *   {@code <synthese>} → totaux et moyennes · {@code <verger>} → Indicateurs.Rendement · {@code <zone>} → Indicateurs.Zone
 * Les nombres sont arrondis à 2 chiffres après la virgule (types XSD Kilogrammes, Hectares).
 */
@XmlRootElement(name = "rapportRendements")
@XmlType(propOrder = {"synthese", "vergers", "zones"})
public class DocumentRapportRendements {

    @XmlAttribute(required = true)
    private String campagne;

    @XmlAttribute(required = true)
    private LocalDateTime dateGeneration;

    private Synthese synthese;

    @XmlElement(name = "verger")
    private List<RendementVerger> vergers;

    @XmlElement(name = "zone")
    private List<Zone> zones;

    public DocumentRapportRendements() {
    }

    public DocumentRapportRendements(String campagne, LocalDateTime dateGeneration, Indicateurs i) {
        this.campagne = campagne;
        this.dateGeneration = dateGeneration;
        this.synthese = new Synthese(i);
        this.vergers = i.rendements().stream().map(RendementVerger::new).toList();
        this.zones = i.zones().stream().map(Zone::new).toList();
    }

    public String getCampagne() { return campagne; }
    public Synthese getSynthese() { return synthese; }
    public List<RendementVerger> getVergers() { return vergers; }
    public List<Zone> getZones() { return zones; }

    /** Nombre arrondi à 2 chiffres après la virgule ; null reste null (élément facultatif absent). */
    private static BigDecimal arrondi(Double valeur) {
        return valeur == null ? null : BigDecimal.valueOf(valeur).setScale(2, RoundingMode.HALF_UP);
    }

    @XmlType(name = "SyntheseType", propOrder = {"totalRecolteKg", "rendementMoyenKgHa", "delaiMoyenJours",
            "remplissageMoyen", "realisation"})
    public static class Synthese {
        private BigDecimal totalRecolteKg;
        private BigDecimal rendementMoyenKgHa;
        private BigDecimal delaiMoyenJours;
        private BigDecimal remplissageMoyen;
        private BigDecimal realisation;

        public Synthese() {
        }

        Synthese(Indicateurs i) {
            totalRecolteKg = arrondi(i.totalRecolteKg());
            rendementMoyenKgHa = arrondi(i.rendementMoyenKgHa());
            delaiMoyenJours = arrondi(i.delaiMoyenJours());
            remplissageMoyen = arrondi(i.remplissageMoyen());
            realisation = arrondi(i.realisation());
        }

        public BigDecimal getTotalRecolteKg() { return totalRecolteKg; }
    }

    @XmlType(name = "RendementVergerType", propOrder = {"nom", "recolteKg", "surfaceHa", "kgHa"})
    public static class RendementVerger {
        private String nom;
        private BigDecimal recolteKg;
        private BigDecimal surfaceHa;
        private BigDecimal kgHa;

        public RendementVerger() {
        }

        RendementVerger(Indicateurs.Rendement r) {
            nom = r.verger();
            recolteKg = arrondi(r.recolteKg());
            surfaceHa = arrondi(r.surfaceHa());
            kgHa = arrondi(r.kgHa());
        }

        public String getNom() { return nom; }
        public BigDecimal getKgHa() { return kgHa; }
    }

    @XmlType(name = "ZoneType", propOrder = {"zone", "kg"})
    public static class Zone {
        private String zone;
        private BigDecimal kg;

        public Zone() {
        }

        Zone(Indicateurs.Zone z) {
            zone = z.zone();
            kg = arrondi(z.kg());
        }
    }
}
