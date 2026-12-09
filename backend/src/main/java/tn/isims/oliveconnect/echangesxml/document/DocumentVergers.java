package tn.isims.oliveconnect.echangesxml.document;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tn.isims.oliveconnect.vergers.modele.Verger;

/** Document XML &lt;vergers&gt; (schéma vergers.xsd) : la liste des vergers. */
@XmlRootElement(name = "vergers")
public class DocumentVergers {

    @XmlAttribute(required = true)
    private LocalDateTime dateExport;

    @XmlElement(name = "verger")
    private List<Verger> vergers = new ArrayList<>();

    public DocumentVergers() {
    }

    public DocumentVergers(LocalDateTime dateExport, List<Verger> vergers) {
        this.dateExport = dateExport;
        this.vergers = new ArrayList<>(vergers);
    }

    public LocalDateTime getDateExport() { return dateExport; }
    public List<Verger> getVergers() { return vergers; }
}
