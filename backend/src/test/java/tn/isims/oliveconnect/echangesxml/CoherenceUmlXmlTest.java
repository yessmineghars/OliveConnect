package tn.isims.oliveconnect.echangesxml;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlTransient;
import jakarta.xml.bind.annotation.XmlType;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import tn.isims.oliveconnect.collectes.modele.*;
import tn.isims.oliveconnect.comptes.modele.*;
import tn.isims.oliveconnect.echangesxml.document.DocumentMeteo;
import tn.isims.oliveconnect.echangesxml.document.DocumentRapportRendements;
import tn.isims.oliveconnect.notifications.modele.Notification;
import tn.isims.oliveconnect.pressoirs.modele.*;
import tn.isims.oliveconnect.ressources.modele.*;
import tn.isims.oliveconnect.signalements.modele.*;
import tn.isims.oliveconnect.vergers.modele.*;

/**
 * Étape 10 : démonstration AUTOMATIQUE de la cohérence UML ↔ Java ↔ XML (énoncé, « Remarques importantes » :
 * toute incohérence entre le modèle UML et les structures XML pourra être pénalisée).
 *   1. les classes du diagramme de classes détaillé (fig. 3.16) existent en Java, avec le même héritage ;
 *   2. chaque énumération a les MÊMES valeurs dans le rapport (UML), en Java et dans le XSD ;
 *   3. chaque classe Java produit EXACTEMENT les éléments (dans le même ordre) et les attributs de son type XSD.
 */
class CoherenceUmlXmlTest {

    private static final String XS = "http://www.w3.org/2001/XMLSchema";

    // ------------------------------------------------------------ 1. classes et héritage

    @Test
    @DisplayName("UML → Java : les 23 classes du diagramme 3.16 existent, avec le même héritage et les mêmes classes abstraites")
    void classesDuDiagramme() {
        for (Class<?> c : List.of(Agriculteur.class, ResponsableCollecte.class, ChefEquipe.class,
                ResponsableLogistique.class, ResponsablePressoir.class, Administrateur.class)) {
            assertEquals(Utilisateur.class, c.getSuperclass(), c.getSimpleName());
        }
        assertEquals(Ressource.class, Ouvrier.class.getSuperclass());
        assertEquals(Ressource.class, Materiel.class.getSuperclass());
        assertEquals(Materiel.class, Tracteur.class.getSuperclass());
        assertEquals(Materiel.class, Benne.class.getSuperclass());
        assertTrue(Modifier.isAbstract(Utilisateur.class.getModifiers()));
        assertTrue(Modifier.isAbstract(Ressource.class.getModifiers()));
        // les autres classes du diagramme (le compilateur vérifie déjà qu'elles existent)
        assertThat(List.of(Verger.class, Recolte.class, Tournee.class, SuiviTournee.class, Affectation.class,
                Disponibilite.class, Pressoir.class, ReceptionOlives.class, Signalement.class, SuiviSignalement.class,
                Notification.class)).hasSize(11);
    }

    // ------------------------------------------------------------ 2. énumérations

    /** Valeurs du rapport (diagramme de classes et diagrammes d'états) ; ⚠ = ajout signalé dans les fiches. */
    static Stream<Arguments> enumerations() {
        return Stream.of(
                Arguments.of(TypeRecolte.class, List.of("NORMALE", "URGENTE")),
                Arguments.of(StatutRecolte.class, List.of("EN_ATTENTE", "VALIDEE", "REFUSEE", "PLANIFIEE", "EN_COURS",
                        "RECOLTEE", "ANNULEE")),                                            // ⚠ ANNULEE
                Arguments.of(NiveauMat.class, List.of("IMMATURE", "EN_MATURATION", "MATURE", "SURMATURE")),
                Arguments.of(StatutVerger.class, List.of("NON_RECOLTE", "PARTIELLEMENT_RECOLTE", "RECOLTE")),
                Arguments.of(StatutTournee.class, List.of("PLANIFIEE", "EN_COURS", "TERMINEE", "ANNULEE")),
                Arguments.of(StatutRessource.class, List.of("DISPONIBLE", "AFFECTE", "INDISPONIBLE", "EN_MAINTENANCE",
                        "HORS_SERVICE")),
                Arguments.of(StatutAffectation.class, List.of("PLANIFIEE", "EN_COURS", "TERMINEE", "ANNULEE")),
                Arguments.of(StatutSignalement.class, List.of("NOUVELLE", "EN_COURS", "TRAITEE", "REJETEE")));  // ⚠
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("enumerations")
    @DisplayName("Énumérations : mêmes valeurs dans le rapport (UML), en Java et dans oliveconnect-types.xsd")
    void enumeration(Class<? extends Enum<?>> java, List<String> uml) throws Exception {
        List<String> valeursJava = Arrays.stream(java.getEnumConstants()).map(Enum::name).toList();
        assertEquals(uml, valeursJava, "Java ≠ UML pour " + java.getSimpleName());

        Element type = type(schema("oliveconnect-types.xsd"), "simpleType", java.getSimpleName());
        List<String> valeursXsd = new ArrayList<>();
        for (Element e : descendants(type, "enumeration")) {
            valeursXsd.add(e.getAttribute("value"));
        }
        assertEquals(uml, valeursXsd, "XSD ≠ UML pour " + java.getSimpleName());
    }

    // ------------------------------------------------------------ 3. classes ↔ types XSD

    static Stream<Arguments> classesEtTypes() {
        return Stream.of(
                Arguments.of(Verger.class, "vergers.xsd", "VergerType"),
                Arguments.of(Recolte.class, "recoltes.xsd", "RecolteType"),
                Arguments.of(DemandeModification.class, "recoltes.xsd", "DemandeModificationType"),
                Arguments.of(Signalement.class, "signalements.xsd", "SignalementType"),
                Arguments.of(SuiviSignalement.class, "signalements.xsd", "SuiviSignalementType"),
                Arguments.of(Ouvrier.class, "ressources.xsd", "OuvrierType"),
                Arguments.of(Materiel.class, "ressources.xsd", "MaterielType"),
                Arguments.of(Tracteur.class, "ressources.xsd", "TracteurType"),
                Arguments.of(Benne.class, "ressources.xsd", "BenneType"),
                Arguments.of(Disponibilite.class, "ressources.xsd", "DisponibiliteType"),
                Arguments.of(Tournee.class, "tournees.xsd", "TourneeType"),
                Arguments.of(Affectation.class, "tournees.xsd", "AffectationType"),
                Arguments.of(SuiviTournee.class, "tournees.xsd", "SuiviTourneeType"),
                Arguments.of(Pressoir.class, "pressoirs.xsd", "PressoirType"),
                Arguments.of(ReceptionOlives.class, "pressoirs.xsd", "ReceptionOlivesType"),
                Arguments.of(DocumentMeteo.Prevision.class, "meteo.xsd", "PrevisionMeteoType"),
                Arguments.of(DocumentMeteo.MesureMaturite.class, "meteo.xsd", "MesureMaturiteType"),
                Arguments.of(DocumentRapportRendements.Synthese.class, "rapport-rendements.xsd", "SyntheseType"),
                Arguments.of(DocumentRapportRendements.RendementVerger.class, "rapport-rendements.xsd",
                        "RendementVergerType"),
                Arguments.of(DocumentRapportRendements.Zone.class, "rapport-rendements.xsd", "ZoneType"));
    }

    @ParameterizedTest(name = "{0} ↔ {2}")
    @MethodSource("classesEtTypes")
    @DisplayName("Classe Java ↔ type XSD : mêmes éléments (même ordre) et mêmes attributs")
    void classeEtType(Class<?> java, String fichier, String nomType) throws Exception {
        Document xsd = schema(fichier);
        Map<String, List<String>> attendu = contenuXsd(xsd, nomType);
        assertEquals(attendu.get("elements"), elementsJava(java), "éléments de " + java.getSimpleName());
        assertThat(attributsJava(java)).as("attributs de " + java.getSimpleName())
                .containsExactlyInAnyOrderElementsOf(attendu.get("attributs"));
    }

    // ------------------------------------------------------------ outils : côté Java (annotations JAXB)

    /** Éléments XML produits par JAXB : ceux de la classe mère d'abord, puis ceux de la classe (comme xs:extension). */
    private static List<String> elementsJava(Class<?> c) {
        List<String> noms = new ArrayList<>();
        if (c.getSuperclass() != null && c.getSuperclass() != Object.class) {
            noms.addAll(elementsJava(c.getSuperclass()));
        }
        XmlType t = c.getAnnotation(XmlType.class);
        List<String> ordre = t == null ? List.of() : Arrays.stream(t.propOrder()).filter(p -> !p.isEmpty()).toList();
        List<Field> champs = new ArrayList<>();
        if (ordre.isEmpty()) {
            champs.addAll(Arrays.asList(c.getDeclaredFields()));     // sans propOrder : ordre de déclaration
        } else {
            for (String p : ordre) {
                champs.add(champ(c, p));
            }
        }
        for (Field f : champs) {
            if (estElement(f)) {
                XmlElement e = f.getAnnotation(XmlElement.class);
                noms.add(e != null && !e.name().equals("##default") ? e.name() : f.getName());
            }
        }
        return noms;
    }

    private static List<String> attributsJava(Class<?> c) {
        List<String> noms = new ArrayList<>();
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                XmlAttribute a = f.getAnnotation(XmlAttribute.class);
                if (a != null) {
                    noms.add(a.name().equals("##default") ? f.getName() : a.name());
                }
            }
        }
        return noms;
    }

    private static boolean estElement(Field f) {
        int m = f.getModifiers();
        return !Modifier.isStatic(m) && !Modifier.isTransient(m) && !f.isSynthetic()
                && f.getAnnotation(XmlTransient.class) == null && f.getAnnotation(XmlAttribute.class) == null;
    }

    private static Field champ(Class<?> c, String nom) {
        try {
            return c.getDeclaredField(nom);
        } catch (NoSuchFieldException e) {
            throw new AssertionError("propOrder de " + c.getSimpleName() + " : champ inconnu " + nom);
        }
    }

    // ------------------------------------------------------------ outils : côté XSD (lecture DOM)

    private static Document schema(String fichier) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        try (InputStream in = CoherenceUmlXmlTest.class.getResourceAsStream("/xsd/" + fichier)) {
            return f.newDocumentBuilder().parse(in);
        }
    }

    private static Element type(Document xsd, String sorte, String nom) {
        for (Element e : descendants(xsd.getDocumentElement(), sorte)) {
            if (nom.equals(e.getAttribute("name"))) {
                return e;
            }
        }
        throw new AssertionError("Type " + nom + " absent du schéma");
    }

    /** Éléments (dans l'ordre) et attributs d'un type XSD, y compris ceux de son type de base (xs:extension). */
    private static Map<String, List<String>> contenuXsd(Document xsd, String nomType) {
        Map<String, List<String>> contenu = new LinkedHashMap<>();
        contenu.put("elements", new ArrayList<>());
        contenu.put("attributs", new ArrayList<>());
        Element type = type(xsd, "complexType", nomType);
        for (Element ext : descendants(type, "extension")) {
            Map<String, List<String>> base = contenuXsd(xsd, ext.getAttribute("base"));
            contenu.get("elements").addAll(base.get("elements"));
            contenu.get("attributs").addAll(base.get("attributs"));
        }
        for (Element e : descendants(type, "element")) {
            contenu.get("elements").add(e.getAttribute("name"));
        }
        for (Element a : descendants(type, "attribute")) {
            contenu.get("attributs").add(a.getAttribute("name"));
        }
        return contenu;
    }

    /** Descendants xs:nom, dans l'ordre du document. */
    private static List<Element> descendants(Node racine, String nom) {
        List<Element> liste = new ArrayList<>();
        for (Node n = racine.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e) {
                if (XS.equals(e.getNamespaceURI()) && nom.equals(e.getLocalName())) {
                    liste.add(e);
                }
                if (!"complexType".equals(e.getLocalName()) || racine.getLocalName() == null) {
                    liste.addAll(descendants(e, nom));
                }
            }
        }
        return liste;
    }
}
