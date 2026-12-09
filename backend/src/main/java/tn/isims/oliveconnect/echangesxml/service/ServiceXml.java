package tn.isims.oliveconnect.echangesxml.service;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;
import jakarta.xml.bind.ValidationEvent;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.xml.XMLConstants;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.sax.SAXSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import org.springframework.stereotype.Component;
import org.xml.sax.InputSource;
import org.xml.sax.SAXParseException;
import org.xml.sax.XMLReader;
import tn.isims.oliveconnect.echangesxml.XmlInvalideException;

/**
 * Le « traducteur juré » de l'application : objets Java ⇄ documents XML, avec JAXB.
 * Règle de l'énoncé (§2.3) : TOUT document qui sort ou qui entre est validé par son schéma XSD.
 *  - serialiser   : objet → texte XML ; refusé si le résultat ne respecte pas le schéma ;
 *  - deserialiser : texte XML → objet ; refusé (avec la liste des erreurs et leur ligne) si le
 *                   document ne respecte pas le schéma.
 */
@Component
public class ServiceXml {

    /** Les contextes JAXB et les schémas sont longs à préparer : on les garde après le premier usage. */
    private final Map<Class<?>, JAXBContext> contextes = new ConcurrentHashMap<>();
    private final Map<String, Schema> schemas = new ConcurrentHashMap<>();

    /** Écrit l'objet en XML (avec retours à la ligne), après validation par le schéma (ex. "vergers.xsd"). */
    public String serialiser(Object document, String schema) {
        List<String> erreurs = new ArrayList<>();
        try {
            Marshaller m = contexte(document.getClass()).createMarshaller();
            m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
            m.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");
            m.setSchema(schema(schema));
            m.setEventHandler(evenement -> {      // noter l'erreur et continuer, pour les avoir toutes
                erreurs.add(decrire(evenement));
                return true;
            });
            StringWriter texte = new StringWriter();
            m.marshal(document, texte);
            if (erreurs.isEmpty()) {
                return texte.toString();
            }
        } catch (JAXBException e) {
            erreurs.add(cause(e));
        }
        throw new XmlInvalideException(
                "Les données ne respectent pas le schéma " + schema + " : le document n'a pas été produit.", erreurs);
    }

    /** Lit un document XML et reconstruit l'objet Java, après validation par le schéma. */
    public <T> T deserialiser(String xml, Class<T> type, String schema) {
        List<String> erreurs = new ArrayList<>();
        Object resultat = null;
        try {
            Unmarshaller u = contexte(type).createUnmarshaller();
            u.setSchema(schema(schema));
            u.setEventHandler(evenement -> {
                erreurs.add(decrire(evenement));
                return true;
            });
            resultat = u.unmarshal(sourceSure(xml));
        } catch (JAXBException e) {
            if (erreurs.isEmpty()) {             // erreur grave non encore notée : XML mal formé
                erreurs.add(cause(e));
            }
        }
        if (erreurs.isEmpty() && !type.isInstance(resultat)) {
            erreurs.add("Ce document n'est pas du bon type (élément racine inattendu).");
        }
        if (!erreurs.isEmpty()) {
            throw new XmlInvalideException("Le document ne respecte pas le schéma " + schema + ".", erreurs);
        }
        return type.cast(resultat);
    }

    // ------------------------------------------------------------------ outils

    private JAXBContext contexte(Class<?> type) {
        return contextes.computeIfAbsent(type, t -> {
            try {
                return JAXBContext.newInstance(t);
            } catch (JAXBException e) {
                throw new IllegalStateException("Classe non traduisible en XML : " + t.getName(), e);
            }
        });
    }

    /** Charge un schéma de src/main/resources/xsd ; l'URL permet de trouver ses xs:include. */
    private Schema schema(String nom) {
        return schemas.computeIfAbsent(nom, n -> {
            try {
                URL url = getClass().getResource("/xsd/" + n);
                if (url == null) {
                    throw new IllegalStateException("Schéma introuvable : " + n);
                }
                return SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI).newSchema(url);
            } catch (org.xml.sax.SAXException e) {
                throw new IllegalStateException("Schéma illisible : " + n, e);
            }
        });
    }

    /**
     * Lecteur XML SÉCURISÉ : il refuse les déclarations DOCTYPE.
     * Sans cela, un fichier piégé pourrait faire lire au serveur un fichier de son disque
     * (attaque « XXE », XML External Entity).
     */
    private static SAXSource sourceSure(String xml) {
        try {
            SAXParserFactory fabrique = SAXParserFactory.newInstance();
            fabrique.setNamespaceAware(true);
            fabrique.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            XMLReader lecteur = fabrique.newSAXParser().getXMLReader();
            return new SAXSource(lecteur, new InputSource(new StringReader(xml)));
        } catch (Exception e) {
            throw new IllegalStateException("Lecteur XML indisponible", e);
        }
    }

    /** « ligne 12 : message », comme dans les tests de l'étape 6. */
    private static String decrire(ValidationEvent e) {
        int ligne = e.getLocator() == null ? -1 : e.getLocator().getLineNumber();
        return (ligne > 0 ? "ligne " + ligne + " : " : "") + e.getMessage();
    }

    private static String cause(JAXBException e) {
        Throwable c = e.getLinkedException() != null ? e.getLinkedException() : e.getCause();
        if (c instanceof SAXParseException s) {
            return "ligne " + s.getLineNumber() + " : " + s.getMessage();
        }
        return "Document XML illisible : " + (c != null ? c.getMessage() : e.getMessage());
    }
}
