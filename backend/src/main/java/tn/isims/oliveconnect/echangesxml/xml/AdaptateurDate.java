package tn.isims.oliveconnect.echangesxml.xml;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;
import java.time.LocalDate;

/**
 * JAXB ne connaît pas LocalDate (Java 8+) : cet adaptateur traduit une date Java
 * en texte xs:date (2026-12-09) et inversement.
 */
public class AdaptateurDate extends XmlAdapter<String, LocalDate> {

    @Override
    public LocalDate unmarshal(String texte) {
        return texte == null ? null : LocalDate.parse(texte.trim());
    }

    @Override
    public String marshal(LocalDate date) {
        return date == null ? null : date.toString();
    }
}
