package tn.isims.oliveconnect.echangesxml.document;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Disponibilite;
import tn.isims.oliveconnect.ressources.modele.Materiel;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.Tracteur;

/**
 * Document XML &lt;ressources&gt; (schéma ressources.xsd).
 * Une seule liste Java de Ressource (classe abstraite) ; JAXB choisit le nom de la balise
 * selon la classe réelle de chaque objet : &lt;ouvrier&gt;, &lt;materiel&gt;, &lt;tracteur&gt; ou &lt;benne&gt;.
 */
@XmlRootElement(name = "ressources")
@XmlType(propOrder = {"ressources", "indisponibilites"})
public class DocumentRessources {

    @XmlAttribute(required = true)
    private LocalDateTime dateExport;

    @XmlElements({
            @XmlElement(name = "ouvrier", type = Ouvrier.class),
            @XmlElement(name = "materiel", type = Materiel.class),
            @XmlElement(name = "tracteur", type = Tracteur.class),
            @XmlElement(name = "benne", type = Benne.class)
    })
    private List<Ressource> ressources = new ArrayList<>();

    @XmlElement(name = "indisponibilite")
    private List<Disponibilite> indisponibilites = new ArrayList<>();

    public DocumentRessources() {
    }

    public DocumentRessources(LocalDateTime dateExport, List<Ressource> ressources, List<Disponibilite> indisponibilites) {
        this.dateExport = dateExport;
        this.ressources = new ArrayList<>(ressources);
        this.indisponibilites = new ArrayList<>(indisponibilites);
    }

    public LocalDateTime getDateExport() { return dateExport; }
    public List<Ressource> getRessources() { return ressources; }
    public List<Disponibilite> getIndisponibilites() { return indisponibilites; }
}
