package tn.isims.oliveconnect.echangesxml.document;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tn.isims.oliveconnect.signalements.modele.Signalement;

/** Document XML &lt;signalements&gt; (schéma signalements.xsd) : une ou plusieurs alertes avec leur historique. */
@XmlRootElement(name = "signalements")
public class DocumentSignalements {

    @XmlAttribute(required = true)
    private LocalDateTime dateExport;

    @XmlElement(name = "signalement")
    private List<Signalement> signalements = new ArrayList<>();

    public DocumentSignalements() {
    }

    public DocumentSignalements(LocalDateTime dateExport, List<Signalement> signalements) {
        this.dateExport = dateExport;
        this.signalements = new ArrayList<>(signalements);
    }

    public LocalDateTime getDateExport() { return dateExport; }
    public List<Signalement> getSignalements() { return signalements; }
}
