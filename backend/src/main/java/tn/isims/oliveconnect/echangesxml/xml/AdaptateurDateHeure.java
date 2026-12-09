package tn.isims.oliveconnect.echangesxml.xml;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * LocalDateTime ⇄ texte xs:dateTime (2026-12-09T10:00:00).
 * On écrit toujours les secondes : xs:dateTime les exige (LocalDateTime.toString() peut les omettre).
 */
public class AdaptateurDateHeure extends XmlAdapter<String, LocalDateTime> {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @Override
    public LocalDateTime unmarshal(String texte) {
        return texte == null ? null : LocalDateTime.parse(texte.trim());
    }

    @Override
    public String marshal(LocalDateTime dateHeure) {
        return dateHeure == null ? null : dateHeure.format(FORMAT);
    }
}
