package tn.isims.oliveconnect.echangesxml;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static tn.isims.oliveconnect.Montage.relire;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.Montage;
import tn.isims.oliveconnect.commun.DonneesDemonstration;
import tn.isims.oliveconnect.echangesxml.document.DocumentCapacitePressoir;
import tn.isims.oliveconnect.echangesxml.document.DocumentRapportRendements;
import tn.isims.oliveconnect.echangesxml.meteo.PrevisionMeteo;
import tn.isims.oliveconnect.echangesxml.pressoir.SimulateurPressoir;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireInteroperabilite;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireInteroperabilite.CompteRenduEchange;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireInteroperabilite.EtatEchange;
import tn.isims.oliveconnect.performances.service.Indicateurs;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Étape 9 : interopérabilité simulée. Les systèmes externes (station météo, pressoirs) envoient des documents
 * XML ; OliveConnect les valide (XSD), les range dans BaseX et les applique. Horloge figée au 09/12/2026 10 h.
 */
class InteroperabiliteTest {

    private static final Long ADMIN = 7L;

    private Montage m;
    private GestionnaireInteroperabilite interop;

    @BeforeEach
    void preparer() {
        m = new Montage();
        new DonneesDemonstration(m.utilisateurs, m.demandesInscription, m.vergers, m.pressoirs, m.recoltes,
                m.tournees, m.suivisTournee, m.ressources, m.affectations, m.disponibilites, m.receptions,
                m.signalements, m.suivisSignalement, m.parametres, m.depotNotifications, m.chiffreur).run(null);
        interop = m.gInteroperabilite;
    }

    private String fichier(String nom) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/xml/" + nom)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    // ------------------------------------------------------------ station météo

    @Test
    @DisplayName("Prévisions : la planification les lit dans le bulletin rangé dans BaseX (XQuery), 15 jours")
    void previsionsLuesDansLaBase() {
        PrevisionMeteo pluie = interop.prevoir(LocalDate.of(2026, 12, 13));
        assertEquals(12, pluie.pluieMm());
        assertEquals("Pluie prévue (12 mm)", pluie.libelle());
        assertEquals(0, interop.prevoir(LocalDate.of(2026, 12, 23)).pluieMm());   // 15e jour
        assertNull(interop.prevoir(LocalDate.of(2026, 12, 24)));                  // au-delà : pas de prévision
    }

    @Test
    @DisplayName("Maturité : premier bulletin = mesures enregistrées sans changement ; 3 jours plus tard, un stade de plus")
    void maturite() {
        CompteRenduEchange premier = interop.recevoirMeteo(m.station.emettre(), null);
        assertThat(premier.resume()).isEqualTo("15 prévision(s), 12 mesure(s) de maturité, 0 verger(s) mis à jour");
        Verger thyna = relire(m.vergers, 3L);
        assertEquals(NiveauMat.IMMATURE, thyna.getNiveauMaturite());
        assertEquals(LocalDateTime.of(2026, 12, 9, 10, 0), thyna.getDateMiseAJour());   // date de la mesure

        thyna.setDateMiseAJour(LocalDateTime.of(2026, 12, 5, 8, 0));                 // dernière mesure il y a 4 jours
        m.vergers.enregistrer(thyna);
        CompteRenduEchange second = interop.recevoirMeteo(m.station.emettre(), null);
        assertThat(second.resume()).endsWith("1 verger(s) mis à jour");
        assertEquals(NiveauMat.EN_MATURATION, relire(m.vergers, 3L).getNiveauMaturite());
        assertEquals(NiveauMat.MATURE, relire(m.vergers, 1L).getNiveauMaturite());     // déjà mûr : inchangé
        assertThat(m.gComptes.journal()).anyMatch(j -> j.getOperation().equals("Échange XML reçu (meteo)")
                && j.getAdministrateurId() == null);
    }

    @Test
    @DisplayName("Import d'un bulletin par l'administrateur : prévisions remplacées, maturité mise à jour")
    void importBulletin() throws IOException {
        CompteRenduEchange c = interop.recevoirMeteo(fichier("meteo-valide.xml"), ADMIN);
        assertEquals("5 prévision(s), 2 mesure(s) de maturité, 2 verger(s) mis à jour", c.resume());
        assertEquals(NiveauMat.MATURE, relire(m.vergers, 2L).getNiveauMaturite());
        assertEquals(NiveauMat.EN_MATURATION, relire(m.vergers, 3L).getNiveauMaturite());
        assertNull(interop.prevoir(LocalDate.of(2026, 12, 20)));   // le dernier bulletin (5 jours) fait foi
        assertThat(interop.dernierBulletinMeteo()).contains("source=\"Service météo simulé\"");
    }

    @Test
    @DisplayName("Bulletin non conforme au schéma : refusé en entier, les 4 erreurs, rien n'est modifié")
    void bulletinInvalide() throws IOException {
        String texte = fichier("meteo-invalide.xml");
        XmlInvalideException e = assertThrows(XmlInvalideException.class, () -> interop.recevoirMeteo(texte, null));
        // 4 fautes, aux lignes 3, 6, 8 et 10 (une valeur de mauvais type donne 2 messages pour la même ligne)
        assertThat(e.getErreurs()).extracting(x -> x.substring(0, x.indexOf(" :"))).containsOnly(
                "ligne 3", "ligne 6", "ligne 8", "ligne 10");
        assertEquals(NiveauMat.EN_MATURATION, relire(m.vergers, 2L).getNiveauMaturite());
        assertEquals(12, interop.prevoir(LocalDate.of(2026, 12, 13)).pluieMm());   // ancien bulletin gardé
        EtatEchange etat = interop.etat().get(0);
        assertFalse(etat.accepte());
        assertThat(etat.resume()).startsWith("Refusé : ligne");
        assertThat(m.gComptes.journal()).anyMatch(j -> j.getOperation().equals("Échange XML refusé (meteo)"));
    }

    @Test
    @DisplayName("Bulletin valide mais verger inconnu : tout ou rien, aucun verger modifié")
    void vergerInconnu() throws IOException {
        String texte = fichier("meteo-valide.xml").replace("vergerRef=\"3\"", "vergerRef=\"99\"");
        XmlInvalideException e = assertThrows(XmlInvalideException.class, () -> interop.recevoirMeteo(texte, ADMIN));
        assertThat(e.getErreurs()).containsExactly(
                "Mesure de maturité : le verger n°99 n'existe pas dans OliveConnect.");
        assertEquals(NiveauMat.EN_MATURATION, relire(m.vergers, 2L).getNiveauMaturite());
    }

    // ------------------------------------------------------------ pressoirs

    @Test
    @DisplayName("Capacité d'un pressoir : document validé puis capacité mise à jour ; pressoir inconnu refusé")
    void capacitePressoir() throws IOException {
        CompteRenduEchange c = interop.recevoirCapacite(fichier("capacite-pressoir-valide.xml"), ADMIN);
        assertEquals(22500, relire(m.pressoirs, 2L).getCapaciteDisponibleKg());
        assertThat(c.resume()).endsWith("22500 kg disponibles");

        String inconnu = fichier("capacite-pressoir-valide.xml").replace("pressoirRef=\"2\"", "pressoirRef=\"9\"");
        assertThrows(XmlInvalideException.class, () -> interop.recevoirCapacite(inconnu, ADMIN));
    }

    @Test
    @DisplayName("Pressoir simulé : 500 kg libérés par heure de trituration, sans dépasser 30 000 kg")
    void trituration() {
        HorlogeReglable horloge = new HorlogeReglable(m.horloge.instant());
        SimulateurPressoir systeme = new SimulateurPressoir(m.xml, horloge);
        Pressoir nord = relire(m.pressoirs, 1L);
        double avant = nord.getCapaciteDisponibleKg();

        assertEquals(avant, capaciteAnnoncee(systeme.emettre(nord)));       // premier envoi : confirmation
        horloge.avancer(Duration.ofHours(2));
        assertEquals(Math.min(30000, avant + 1000), capaciteAnnoncee(systeme.emettre(nord)));
    }

    private double capaciteAnnoncee(String document) {
        return m.xml.deserialiser(document, DocumentCapacitePressoir.class, "capacite-pressoir.xsd")
                .getCapaciteDisponibleKg();
    }

    // ------------------------------------------------------------ rapport et cycle complet

    @Test
    @DisplayName("Rapport des rendements : valide (XSD) et mêmes chiffres que le tableau de bord")
    void rapportRendements() {
        String texte = interop.rapportRendements();
        assertThat(texte).contains("campagne=\"2026-2027\"").contains("<totalRecolteKg>10900.00</totalRecolteKg>");
        DocumentRapportRendements relu = m.xml.deserialiser(texte, DocumentRapportRendements.class,
                "rapport-rendements.xsd");
        Indicateurs i = m.gIndicateurs.calculer();
        assertEquals(i.rendements().size(), relu.getVergers().size());
        assertEquals(i.totalRecolteKg(), relu.getSynthese().getTotalRecolteKg().doubleValue());
    }

    @Test
    @DisplayName("Cycle automatique : 3 échanges acceptés, documents rangés dans le dossier « echanges » de BaseX")
    void cycleComplet() {
        assertThat(interop.executerCycle()).extracting(EtatEchange::document)
                .containsExactly("meteo", "capacite", "rendements");
        assertThat(interop.etat()).allMatch(EtatEchange::accepte);
        String documents = m.base.executer("string-join(db:list('oliveconnect', 'echanges'), ' ')");
        assertThat(documents).contains("echanges/meteo.xml", "echanges/capacite-pressoir-1.xml",
                "echanges/capacite-pressoir-3.xml", "echanges/rapport-rendements.xml");
    }

    /** Horloge qu'on peut avancer à la main (pour simuler deux heures de trituration). */
    private static class HorlogeReglable extends Clock {
        private Instant instant;

        HorlogeReglable(Instant depart) { this.instant = depart; }

        void avancer(Duration duree) { instant = instant.plus(duree); }

        @Override public ZoneId getZone() { return ZoneId.of("Africa/Tunis"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instant; }
    }
}
