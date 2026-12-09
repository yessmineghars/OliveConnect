package tn.isims.oliveconnect.echangesxml.document;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;

/** Document XML &lt;pressoirs&gt; (schéma pressoirs.xsd) : les pressoirs et, éventuellement, des réceptions. */
@XmlRootElement(name = "pressoirs")
@XmlType(propOrder = {"pressoirs", "receptions"})
public class DocumentPressoirs {

    @XmlAttribute(required = true)
    private LocalDateTime dateExport;

    @XmlElement(name = "pressoir")
    private List<Pressoir> pressoirs = new ArrayList<>();

    @XmlElement(name = "reception")
    private List<ReceptionOlives> receptions = new ArrayList<>();

    public DocumentPressoirs() {
    }

    public DocumentPressoirs(LocalDateTime dateExport, List<Pressoir> pressoirs) {
        this.dateExport = dateExport;
        this.pressoirs = new ArrayList<>(pressoirs);
    }

    public LocalDateTime getDateExport() { return dateExport; }
    public List<Pressoir> getPressoirs() { return pressoirs; }
    public List<ReceptionOlives> getReceptions() { return receptions; }
}
