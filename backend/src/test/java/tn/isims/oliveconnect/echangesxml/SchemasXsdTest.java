package tn.isims.oliveconnect.echangesxml;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXParseException;

/**
 * Étape 6 : les schémas XSD acceptent les documents corrects et refusent les documents fautifs.
 * Le validateur est celui de Java (javax.xml.validation) : aucune bibliothèque à ajouter.
 * À l'étape 7, la même validation sera faite automatiquement par l'application.
 */
class SchemasXsdTest {

    /** Valide un document XML de src/test/resources/xml avec un schéma de src/main/resources/xsd ; renvoie TOUTES les erreurs. */
    private List<String> valider(String schema, String document) throws Exception {
        SchemaFactory fabrique = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        URL xsd = getClass().getResource("/xsd/" + schema);          // l'URL permet de trouver les <xs:include>
        Schema s = fabrique.newSchema(xsd);
        Validator validateur = s.newValidator();

        List<String> erreurs = new ArrayList<>();
        // Par défaut, le validateur s'arrête à la première erreur : on les collecte toutes
        validateur.setErrorHandler(new ErrorHandler() {
            public void warning(SAXParseException e) { }
            public void error(SAXParseException e) { erreurs.add("ligne " + e.getLineNumber() + " : " + e.getMessage()); }
            public void fatalError(SAXParseException e) { erreurs.add("ligne " + e.getLineNumber() + " : " + e.getMessage()); }
        });
        validateur.validate(new StreamSource(getClass().getResource("/xml/" + document).toString()));
        erreurs.forEach(System.out::println);       // visible dans le terminal : utile pour comprendre
        return erreurs;
    }

    @Test
    @DisplayName("vergers.xsd : le document d'exemple est valide")
    void vergersValide() throws Exception {
        assertThat(valider("vergers.xsd", "vergers-valide.xml")).isEmpty();
    }

    @Test
    @DisplayName("vergers.xsd : surface négative, maturité inconnue, id en double, élément manquant → refusés")
    void vergersInvalide() throws Exception {
        List<String> erreurs = valider("vergers.xsd", "vergers-invalide.xml");
        String tout = String.join("\n", erreurs);
        assertThat(tout).contains("-4.5");               // surface négative (Hectares)
        assertThat(tout).contains("PRESQUE_MUR");        // hors de l'énumération NiveauMat
        assertThat(tout).contains("cleVerger");          // id 1 en double (xs:key)
        assertThat(tout).contains("localisation");       // élément obligatoire manquant
    }

    @Test
    @DisplayName("recoltes.xsd : le document d'exemple est valide (avec une demande imbriquée)")
    void recoltesValide() throws Exception {
        assertThat(valider("recoltes.xsd", "recoltes-valide.xml")).isEmpty();
    }

    @Test
    @DisplayName("recoltes.xsd : référence au verger absente, avancement > 100, date mal écrite, statut inconnu → refusés")
    void recoltesInvalide() throws Exception {
        String tout = String.join("\n", valider("recoltes.xsd", "recoltes-invalide.xml"));
        assertThat(tout).contains("vergerRef");          // attribut obligatoire absent
        assertThat(tout).contains("150");                // PourcentageEntier : 100 au maximum
        assertThat(tout).contains("10/12/2026");         // xs:date attend 2026-12-10
        assertThat(tout).contains("OUBLIEE");            // hors de l'énumération StatutRecolte
    }

    @Test
    @DisplayName("signalements.xsd : le document d'exemple est valide (avec un suivi imbriqué)")
    void signalementsValide() throws Exception {
        assertThat(valider("signalements.xsd", "signalements-valide.xml")).isEmpty();
    }

    @Test
    @DisplayName("signalements.xsd : statut inconnu, latitude impossible, date mal écrite, suivi incomplet → refusés")
    void signalementsInvalide() throws Exception {
        String tout = String.join("\n", valider("signalements.xsd", "signalements-invalide.xml"));
        assertThat(tout).contains("OUVERTE");            // hors de l'énumération StatutSignalement
        assertThat(tout).contains("134.736");            // Latitude : 90 au maximum
        assertThat(tout).contains("06/12/2026 17h45");   // xs:dateTime attend 2026-12-06T17:45:00
        assertThat(tout).contains("commentaire");        // élément obligatoire du suivi manquant
    }

    // ------------------------------------------------------------------ 6c à 6f

    /** Un même test répété pour chaque ligne : « schéma, document valide ». */
    @ParameterizedTest(name = "{0} accepte {1}")
    @CsvSource({
            "ressources.xsd,         ressources-valide.xml",
            "tournees.xsd,           tournees-valide.xml",
            "pressoirs.xsd,          pressoirs-valide.xml",
            "bilan-campagne.xsd,     bilan-campagne-valide.xml",
            "meteo.xsd,              meteo-valide.xml",
            "capacite-pressoir.xsd,  capacite-pressoir-valide.xml",
            "rapport-rendements.xsd, rapport-rendements-valide.xml"
    })
    void documentsValides(String schema, String document) throws Exception {
        assertThat(valider(schema, document)).isEmpty();
    }

    @Test
    @DisplayName("ressources.xsd (héritage) : téléphone trop court, ordre parent/fils inversé, benne sans capacité, ressource inconnue → refusés")
    void ressourcesInvalide() throws Exception {
        String tout = String.join("\n", valider("ressources.xsd", "ressources-invalide.xml"));
        assertThat(tout).contains("5011122");                    // Telephone : 8 chiffres
        assertThat(tout).contains("modele");                     // xs:extension : éléments du parent d'abord
        assertThat(tout).contains("capaciteKg");                 // élément propre à Benne manquant
        assertThat(tout).contains("refIndisponibiliteRessource"); // xs:keyref : ressource 99 absente
    }

    @Test
    @DisplayName("tournees.xsd : pressoir absent, créneau 3, affectation en double, tournée sans affectation → refusés")
    void tourneesInvalide() throws Exception {
        String tout = String.join("\n", valider("tournees.xsd", "tournees-invalide.xml"));
        assertThat(tout).contains("pressoirRef");
        assertThat(tout).contains("'3'");                        // Creneau : 1 ou 2
        assertThat(tout).contains("cleAffectation");             // id 1 en double
        assertThat(tout).contains("affectation");                // 1..* : au moins une affectation
        assertThat(tout).containsPattern("(?s)ligne 2[5-9].*affectation"); // l'erreur vient bien de la 2e tournée
    }

    @Test
    @DisplayName("pressoirs.xsd : pressoir inconnu, « oui » au lieu de true, impuretés > 100 %, poids manquant → refusés")
    void pressoirsInvalide() throws Exception {
        String tout = String.join("\n", valider("pressoirs.xsd", "pressoirs-invalide.xml"));
        assertThat(tout).contains("refReceptionPressoir");
        assertThat(tout).contains("oui");                // xs:boolean : true ou false
        assertThat(tout).contains("120");
        assertThat(tout).contains("poids");
    }

    @Test
    @DisplayName("bilan-campagne.xsd : 4 références vers des objets absents ou du mauvais type → refusées")
    void bilanInvalide() throws Exception {
        String tout = String.join("\n", valider("bilan-campagne.xsd", "bilan-campagne-invalide.xml"));
        assertThat(tout).contains("bilanRefTourneePressoir");       // pressoir 2 absent
        assertThat(tout).contains("bilanRefAffectationRessource");  // ressource 77 absente
        assertThat(tout).contains("bilanRefRecolteVerger");         // verger 99 absent
        assertThat(tout).contains("bilanRefReceptionBenne");        // 6 est un tracteur, pas une benne
    }

    @Test
    @DisplayName("meteo.xsd : source absente, deux prévisions le même jour, pluie négative, maturité inconnue → refusées")
    void meteoInvalide() throws Exception {
        String tout = String.join("\n", valider("meteo.xsd", "meteo-invalide.xml"));
        assertThat(tout).contains("source");
        assertThat(tout).contains("unJourUnePrevision");
        assertThat(tout).contains("-2");
        assertThat(tout).contains("VERT");
    }

    @Test
    @DisplayName("capacite-pressoir.xsd : pressoir absent, date illisible, capacité négative, élément inconnu → refusés")
    void capaciteInvalide() throws Exception {
        String tout = String.join("\n", valider("capacite-pressoir.xsd", "capacite-pressoir-invalide.xml"));
        assertThat(tout).contains("pressoirRef");
        assertThat(tout).contains("hier");
        assertThat(tout).contains("-500");
        assertThat(tout).contains("capaciteMax");
    }

    @Test
    @DisplayName("rapport-rendements.xsd : campagne mal écrite, total manquant, rendement en lettres, surface nulle → refusés")
    void rapportInvalide() throws Exception {
        String tout = String.join("\n", valider("rapport-rendements.xsd", "rapport-rendements-invalide.xml"));
        assertThat(tout).contains("2026");
        assertThat(tout).contains("totalRecolteKg");
        assertThat(tout).contains("beaucoup");
        assertThat(tout).contains("surfaceHa");
    }
}
