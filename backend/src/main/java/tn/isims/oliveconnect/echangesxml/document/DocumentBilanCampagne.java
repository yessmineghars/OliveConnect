package tn.isims.oliveconnect.echangesxml.document;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Materiel;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.Tracteur;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Document XML &lt;bilanCampagne&gt; (schéma bilan-campagne.xsd) : toutes les données d'une campagne,
 * dans l'ordre du schéma. Le schéma vérifie que chaque référence (vergerRef, pressoirRef…) existe.
 */
@XmlRootElement(name = "bilanCampagne")
@XmlType(propOrder = {"vergers", "ressources", "pressoirs", "tournees", "recoltes", "receptions"})
public class DocumentBilanCampagne {

    @XmlAttribute(required = true)
    private String campagne;

    @XmlAttribute(required = true)
    private LocalDateTime dateExport;

    @XmlElement(name = "verger")
    private List<Verger> vergers = new ArrayList<>();

    @XmlElements({
            @XmlElement(name = "ouvrier", type = Ouvrier.class),
            @XmlElement(name = "materiel", type = Materiel.class),
            @XmlElement(name = "tracteur", type = Tracteur.class),
            @XmlElement(name = "benne", type = Benne.class)
    })
    private List<Ressource> ressources = new ArrayList<>();

    @XmlElement(name = "pressoir")
    private List<Pressoir> pressoirs = new ArrayList<>();

    @XmlElement(name = "tournee")
    private List<Tournee> tournees = new ArrayList<>();

    @XmlElement(name = "recolte")
    private List<Recolte> recoltes = new ArrayList<>();

    @XmlElement(name = "reception")
    private List<ReceptionOlives> receptions = new ArrayList<>();

    public DocumentBilanCampagne() {
    }

    public DocumentBilanCampagne(String campagne, LocalDateTime dateExport, List<Verger> vergers,
                                 List<Ressource> ressources, List<Pressoir> pressoirs, List<Tournee> tournees,
                                 List<Recolte> recoltes, List<ReceptionOlives> receptions) {
        this.campagne = campagne;
        this.dateExport = dateExport;
        this.vergers = new ArrayList<>(vergers);
        this.ressources = new ArrayList<>(ressources);
        this.pressoirs = new ArrayList<>(pressoirs);
        this.tournees = new ArrayList<>(tournees);
        this.recoltes = new ArrayList<>(recoltes);
        this.receptions = new ArrayList<>(receptions);
    }

    public String getCampagne() { return campagne; }
    public LocalDateTime getDateExport() { return dateExport; }
    public List<Verger> getVergers() { return vergers; }
    public List<Ressource> getRessources() { return ressources; }
    public List<Pressoir> getPressoirs() { return pressoirs; }
    public List<Tournee> getTournees() { return tournees; }
    public List<Recolte> getRecoltes() { return recoltes; }
    public List<ReceptionOlives> getReceptions() { return receptions; }
}
