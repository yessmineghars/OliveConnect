package tn.isims.oliveconnect.echangesxml.document;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tn.isims.oliveconnect.echangesxml.meteo.PrevisionMeteo;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;

/**
 * Étape 9 : document XML {@code <donneesMeteo>} (schéma meteo.xsd) envoyé par la station météo
 * et les capteurs de maturité SIMULÉS (acteur secondaire, énoncé § 8).
 *   {@code <prevision>}      → record Java PrevisionMeteo (date, pluieMm, libelle)
 *   {@code <mesureMaturite>} → met à jour Verger.niveauMaturite (pas de nouvelle classe : décision 1)
 */
@XmlRootElement(name = "donneesMeteo")
@XmlType(propOrder = {"previsions", "mesures"})
public class DocumentMeteo {

    /** Qui a produit le document (ex. « Station météo simulée de Sfax »). */
    @XmlAttribute(required = true)
    private String source;

    @XmlAttribute(required = true)
    private LocalDateTime dateEmission;

    @XmlElement(name = "prevision")
    private List<Prevision> previsions = new ArrayList<>();

    @XmlElement(name = "mesureMaturite")
    private List<MesureMaturite> mesures = new ArrayList<>();

    public DocumentMeteo() {
    }

    public DocumentMeteo(String source, LocalDateTime dateEmission) {
        this.source = source;
        this.dateEmission = dateEmission;
    }

    public String getSource() { return source; }
    public LocalDateTime getDateEmission() { return dateEmission; }
    public List<Prevision> getPrevisions() { return previsions; }
    public List<MesureMaturite> getMesures() { return mesures; }

    /** {@code <prevision>} = PrevisionMeteoType : la même chose que le record PrevisionMeteo. */
    @XmlType(name = "", propOrder = {"date", "pluieMm", "libelle"})
    public static class Prevision {
        private LocalDate date;
        private int pluieMm;
        private String libelle;

        public Prevision() {
        }

        public Prevision(PrevisionMeteo p) {
            this.date = p.date();
            this.pluieMm = p.pluieMm();
            this.libelle = p.libelle();
        }

        public PrevisionMeteo enPrevisionMeteo() {
            return new PrevisionMeteo(date, pluieMm, libelle);
        }
    }

    /** {@code <mesureMaturite vergerRef="…">} = MesureMaturiteType : le niveau mesuré d'un verger. */
    @XmlType(name = "", propOrder = {"dateMesure", "niveauMaturite"})
    public static class MesureMaturite {
        @XmlAttribute(name = "vergerRef", required = true)
        private Long vergerId;
        private LocalDateTime dateMesure;
        private NiveauMat niveauMaturite;

        public MesureMaturite() {
        }

        public MesureMaturite(Long vergerId, LocalDateTime dateMesure, NiveauMat niveauMaturite) {
            this.vergerId = vergerId;
            this.dateMesure = dateMesure;
            this.niveauMaturite = niveauMaturite;
        }

        public Long getVergerId() { return vergerId; }
        public LocalDateTime getDateMesure() { return dateMesure; }
        public NiveauMat getNiveauMaturite() { return niveauMaturite; }
    }
}
