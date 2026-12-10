/**
 * Réglages XML (JAXB, étape 7 ; ajouté à l'étape 8 pour ranger ces objets dans BaseX) communs à toutes les classes de ce paquetage :
 * - espace de noms OliveConnect, écrit comme espace par défaut (pas de préfixe « ns2: ») ;
 * - éléments « qualifiés », comme elementFormDefault="qualified" dans les XSD ;
 * - JAXB lit et écrit les ATTRIBUTS JAVA directement (FIELD), sans passer par les setters
 *   (les setters contrôlent les transitions d'état, ce qui n'a pas de sens pendant une lecture) ;
 * - dates Java ⇄ xs:date / xs:dateTime grâce aux adaptateurs.
 */
@XmlSchema(namespace = "http://www.isims.tn/oliveconnect",
        elementFormDefault = XmlNsForm.QUALIFIED,
        xmlns = @XmlNs(prefix = "", namespaceURI = "http://www.isims.tn/oliveconnect"))
@XmlAccessorType(XmlAccessType.FIELD)
@XmlJavaTypeAdapters({
        @XmlJavaTypeAdapter(value = AdaptateurDate.class, type = LocalDate.class),
        @XmlJavaTypeAdapter(value = AdaptateurDateHeure.class, type = LocalDateTime.class)
})
package tn.isims.oliveconnect.notifications.modele;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlNs;
import jakarta.xml.bind.annotation.XmlNsForm;
import jakarta.xml.bind.annotation.XmlSchema;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapters;
import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.isims.oliveconnect.echangesxml.xml.AdaptateurDate;
import tn.isims.oliveconnect.echangesxml.xml.AdaptateurDateHeure;
