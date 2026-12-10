package tn.isims.oliveconnect.echangesxml;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.Montage;
import tn.isims.oliveconnect.commun.DonneesDemonstration;
import tn.isims.oliveconnect.echangesxml.document.DocumentRessources;
import tn.isims.oliveconnect.echangesxml.document.DocumentVergers;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireEchangesXml;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireEchangesXml.CompteRendu;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireEchangesXml.ResumeBilan;
import tn.isims.oliveconnect.echangesxml.service.ServiceXml;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Tracteur;

/**
 * Étape 7 : sérialisation (objets → XML) et désérialisation (XML → objets), toujours validées par les XSD.
 * Données : celles de la démonstration (mêmes identifiants que dans l'application).
 */
class EchangesXmlTest {

    private static final Long ADMIN = 7L;

    private Montage m;
    private final ServiceXml xml = new ServiceXml();
    private GestionnaireEchangesXml echanges;

    @BeforeEach
    void preparer() {
        m = new Montage();
        new DonneesDemonstration(m.utilisateurs, m.demandesInscription, m.vergers, m.pressoirs, m.recoltes,
                m.tournees, m.suivisTournee, m.ressources, m.affectations, m.disponibilites, m.receptions,
                m.signalements, m.suivisSignalement, m.parametres, m.depotNotifications, m.chiffreur).run(null);
        echanges = new GestionnaireEchangesXml(xml, m.vergers, m.ressources, m.disponibilites, m.pressoirs,
                m.tournees, m.affectations, m.suivisTournee, m.demandesModification, m.recoltes, m.receptions,
                m.suivisSignalement, m.utilisateurs,
                m.gSignalements, m.gComptes, m.horloge);
    }

    private String fichier(String nom) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/xml/" + nom)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    // ------------------------------------------------------------ sérialisation / désérialisation

    @Test
    @DisplayName("Aller-retour vergers : les 14 vergers reviennent identiques après XML")
    void allerRetourVergers() {
        String texte = echanges.exporterVergers();
        System.out.println(texte.substring(0, 600));
        assertThat(texte).contains("<vergers dateExport=\"2026-12-09T10:00:00\" xmlns=\"http://www.isims.tn/oliveconnect\">")
                .contains("<verger id=\"1\" agriculteurRef=\"1\">")
                .contains("<niveauMaturite>MATURE</niveauMaturite>");

        DocumentVergers relu = xml.deserialiser(texte, DocumentVergers.class, "vergers.xsd");
        assertThat(relu.getVergers()).hasSize(14);
        assertThat(relu.getVergers()).usingRecursiveFieldByFieldElementComparator().isEqualTo(m.vergers.lister());
    }

    @Test
    @DisplayName("Héritage : chaque ressource revient avec sa vraie classe (Ouvrier, Tracteur, Benne…)")
    void allerRetourRessources() {
        String texte = echanges.exporterRessources();
        assertThat(texte).contains("<ouvrier id=\"1\"").contains("<tracteur id=\"6\"").contains("<benne id=\"9\"")
                .contains("<materiel id=\"13\"").contains("<indisponibilite id=\"1\" ressourceRef=\"5\">");

        DocumentRessources relu = xml.deserialiser(texte, DocumentRessources.class, "ressources.xsd");
        assertThat(relu.getRessources()).hasSize(14);
        assertThat(relu.getRessources().get(0)).isInstanceOf(Ouvrier.class);
        assertThat(relu.getRessources().get(5)).isInstanceOf(Tracteur.class);
        assertThat(((Benne) relu.getRessources().get(8)).getCapaciteKg()).isEqualTo(7000);
        assertThat(relu.getIndisponibilites()).hasSize(2);
    }

    @Test
    @DisplayName("Bilan de campagne : export validé (clés et références), puis relecture des objets")
    void bilan() {
        String texte = echanges.exporterBilan();
        assertThat(texte).contains("campagne=\"2026-2027\"")
                .contains("<affectation id=\"1\" ressourceRef=\"1\" tourneeRef=\"1\">");   // rangée DANS sa tournée

        ResumeBilan r = echanges.lireBilan(texte);
        assertThat(r.campagne()).isEqualTo("2026-2027");
        assertThat(r.vergers()).isEqualTo(14);
        assertThat(r.ressources()).isEqualTo(14);
        assertThat(r.pressoirs()).isEqualTo(3);
        assertThat(r.tournees()).isEqualTo(2);
        assertThat(r.recoltes()).isEqualTo(7);
        assertThat(r.receptions()).isEqualTo(1);
        assertThat(r.totalRecolteKg()).isEqualTo(10900);
    }

    @Test
    @DisplayName("Campagne : septembre à août")
    void campagne() {
        assertThat(GestionnaireEchangesXml.campagne(LocalDate.of(2026, 12, 9))).isEqualTo("2026-2027");
        assertThat(GestionnaireEchangesXml.campagne(LocalDate.of(2027, 3, 1))).isEqualTo("2026-2027");
        assertThat(GestionnaireEchangesXml.campagne(LocalDate.of(2027, 9, 1))).isEqualTo("2027-2028");
    }

    @Test
    @DisplayName("Document XML d'une alerte : son historique est rangé dedans (fiche 2.4.5)")
    void documentAlerte() {
        String texte = echanges.exporterAlerte(2L);
        assertThat(texte).contains("<signalement id=\"2\" vergerRef=\"13\" agriculteurRef=\"1\" responsableRef=\"3\">")
                .contains("<suivi id=\"1\" signalementRef=\"2\">")
                .contains("<commentaire>Pris en charge, visite prévue.</commentaire>");
    }

    // ------------------------------------------------------------ import (situation 1)

    @Test
    @DisplayName("Import : un verger existant est mis à jour, un nouveau est créé ; le journal le note")
    void importVergers() {
        String texte = echanges.exporterVergers()
                .replace("<nom>Verger Sakiet Ezzit 1</nom>", "<nom>Verger Sakiet Ezzit (renommé)</nom>")
                .replace("</vergers>", """
                          <verger id="15" agriculteurRef="2">
                            <nom>Verger Chaal 1</nom><localisation>Chaal</localisation>
                            <latitude>34.570</latitude><longitude>10.330</longitude>
                            <surface>30</surface><nombreArbres>3000</nombreArbres><variete>Chemlali</variete>
                            <niveauMaturite>IMMATURE</niveauMaturite><statut>NON_RECOLTE</statut>
                          </verger>
                        </vergers>""");

        CompteRendu c = echanges.importerVergers(texte, ADMIN);

        assertThat(c.crees()).isEqualTo(1);
        assertThat(c.misAJour()).isEqualTo(14);
        assertThat(m.vergers.trouverParId(1L).orElseThrow().getNom()).isEqualTo("Verger Sakiet Ezzit (renommé)");
        assertThat(m.vergers.trouverParId(15L).orElseThrow().getSurface()).isEqualTo(30);
        assertThat(m.gComptes.journal().get(0).getOperation()).isEqualTo("Import XML (vergers)");
    }

    @Test
    @DisplayName("Import refusé : document non conforme au XSD → toutes les erreurs avec leur ligne, rien n'est enregistré")
    void importInvalide() throws IOException {
        String texte = fichier("vergers-invalide.xml");
        assertThatThrownBy(() -> echanges.importerVergers(texte, ADMIN))
                .isInstanceOf(XmlInvalideException.class)
                .satisfies(e -> {
                    String tout = String.join("\n", ((XmlInvalideException) e).getErreurs());
                    System.out.println(tout);
                    assertThat(tout).contains("ligne").contains("-4.5").contains("PRESQUE_MUR")
                            .contains("cleVerger").contains("localisation");
                });
        assertThat(m.vergers.lister()).hasSize(14);
    }

    @Test
    @DisplayName("Import refusé : agriculteur inconnu (règle vérifiée en Java, pas par le XSD)")
    void importAgriculteurInconnu() {
        String texte = echanges.exporterVergers().replace("<verger id=\"1\" agriculteurRef=\"1\">",
                "<verger id=\"1\" agriculteurRef=\"3\">");                   // 3 = responsable de collecte
        assertThatThrownBy(() -> echanges.importerVergers(texte, ADMIN))
                .isInstanceOf(XmlInvalideException.class)
                .satisfies(e -> assertThat(((XmlInvalideException) e).getErreurs())
                        .containsExactly("Verger n°1 : l'agriculteur n°3 n'existe pas dans OliveConnect."));
    }

    @Test
    @DisplayName("Import refusé : une ressource existante ne change pas de classe")
    void importRessourceMauvaiseClasse() {
        String texte = echanges.exporterRessources().replace("<tracteur id=\"6\"", "<benne id=\"6\"")
                .replace("<modele>New Holland TD5</modele>\n    </tracteur>", "<capaciteKg>5000</capaciteKg>\n    </benne>");
        assertThatThrownBy(() -> echanges.importerRessources(texte, ADMIN))
                .isInstanceOf(XmlInvalideException.class)
                .satisfies(e -> assertThat(((XmlInvalideException) e).getErreurs().get(0))
                        .contains("Ressource n°6").contains("Tracteur").contains("Benne"));
    }

    @Test
    @DisplayName("Sécurité : un document avec DOCTYPE (attaque XXE) est refusé")
    void xxeRefuse() {
        String piege = """
                <?xml version="1.0"?>
                <!DOCTYPE vergers [ <!ENTITY secret SYSTEM "file:///C:/Windows/win.ini"> ]>
                <vergers xmlns="http://www.isims.tn/oliveconnect" dateExport="2026-12-09T10:00:00">&secret;</vergers>
                """;
        assertThatThrownBy(() -> echanges.importerVergers(piege, ADMIN))
                .isInstanceOf(XmlInvalideException.class)
                .satisfies(e -> assertThat(((XmlInvalideException) e).getErreurs().get(0)).contains("DOCTYPE"));
    }

    @Test
    @DisplayName("Mauvais document : un fichier de pressoirs envoyé à la place des vergers est refusé")
    void mauvaisDocument() {
        String pressoirs = echanges.exporterPressoirs();
        assertThatThrownBy(() -> echanges.importerVergers(pressoirs, ADMIN))
                .isInstanceOf(XmlInvalideException.class);
    }
}
