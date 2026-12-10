package tn.isims.oliveconnect.collectes.service;

import static org.junit.jupiter.api.Assertions.*;
import static tn.isims.oliveconnect.Montage.relire;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.Montage;
import tn.isims.oliveconnect.collectes.depot.DepotTourneesBaseX;
import tn.isims.oliveconnect.collectes.modele.DemandeModification;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.collectes.modele.TypeRecolte;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.ConflitException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.vergers.modele.Verger;
import tn.isims.oliveconnect.vergers.service.DonneesVerger;
import tn.isims.oliveconnect.vergers.service.GestionnaireVergers;

/**
 * Tests des classes de contrôle GestionnaireVergers, GestionnaireRecoltes et GestionnaireDemandes.
 * Les objets sont assemblés par le Montage de test (sans Spring, horloge figée au 09/12/2026 à 10 h).
 */
class GestionnairesRecoltesTest {

    private static final Long AGRI = 1L;          // agriculteur qui possède le verger
    private static final Long AUTRE_AGRI = 2L;
    private static final Long COLLECTE = 3L;      // responsable de collecte
    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 9);

    private Montage m;
    private DepotTourneesBaseX tournees;
    private GestionnaireNotifications notifications;
    private GestionnaireVergers gVergers;
    private GestionnaireRecoltes gRecoltes;
    private GestionnaireDemandes gDemandes;
    private Verger verger;

    @BeforeEach
    void assembler() {
        m = new Montage();
        m.compte(COLLECTE, new ResponsableCollecte("Karray", "Sami", "collecte", "x", "s@exemple.tn", "1"));
        tournees = m.tournees;
        notifications = m.notifications;
        gVergers = m.gVergers;
        gRecoltes = m.gRecoltes;
        gDemandes = m.gDemandes;
        verger = gVergers.ajouter(AGRI, new DonneesVerger("Verger Agareb 1", "Agareb", 12, 1200, "Chemlali", 34.74, 10.52));
    }

    /** Met une récolte dans une tournée (à la main) et l'enregistre. */
    private Recolte planifier(Long recolteId, Long tourneeId) {
        Recolte r = relire(m.recoltes, recolteId);
        r.planifier(tourneeId);
        return m.recoltes.enregistrer(r);
    }

    private Recolte declarerNormale(LocalDate date) {
        return gRecoltes.declarer(AGRI, new DonneesDeclaration(verger.getId(), TypeRecolte.NORMALE, "Chemlali",
                3000, date, null));
    }

    // ------------------------------------------------------------ vergers

    @Test
    @DisplayName("Verger : un agriculteur ne peut pas modifier le verger d'un autre")
    void vergerDUnAutre() {
        DonneesVerger d = new DonneesVerger("Pirate", "Sfax", 1, 10, "Chemlali", 0, 0);
        assertThrows(AccesRefuseException.class, () -> gVergers.modifier(verger.getId(), AUTRE_AGRI, d));
    }

    @Test
    @DisplayName("Verger : suppression refusée tant qu'une récolte est en traitement")
    void suppressionRefusee() {
        declarerNormale(AUJOURDHUI.plusDays(3));
        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> gVergers.supprimer(verger.getId(), AGRI));
        assertTrue(e.getMessage().startsWith("Suppression refusée"));
    }

    // ------------------------------------------------------------ déclarer

    @Test
    @DisplayName("Déclarer : récolte « En attente » et le responsable de collecte est notifié")
    void declarer() {
        Recolte r = declarerNormale(AUJOURDHUI.plusDays(3));
        assertEquals(StatutRecolte.EN_ATTENTE, r.getStatut());
        assertEquals(1, notifications.nombreNonLues(COLLECTE));
    }

    @Test
    @DisplayName("Déclarer : date passée refusée ; urgente = date du jour")
    void dates() {
        assertThrows(RegleMetierException.class, () -> declarerNormale(AUJOURDHUI.minusDays(1)));
        Recolte urgente = gRecoltes.declarer(AGRI, new DonneesDeclaration(verger.getId(), TypeRecolte.URGENTE,
                "Chemlali", 500, null, "Pluie annoncée"));
        assertEquals(AUJOURDHUI, urgente.getDateSouhaitee());
        assertTrue(urgente.isPrioritaire());
    }

    @Test
    @DisplayName("Déclarer E2 : doublon (même verger, même date, en attente) → conflit avec le numéro existant")
    void doublon() {
        Recolte premiere = declarerNormale(AUJOURDHUI.plusDays(3));
        ConflitException e = assertThrows(ConflitException.class, () -> declarerNormale(AUJOURDHUI.plusDays(3)));
        assertEquals(premiere.getId(), e.getIdExistant());
    }

    @Test
    @DisplayName("Déclarer : impossible sur le verger d'un autre agriculteur")
    void declarerVergerDUnAutre() {
        assertThrows(AccesRefuseException.class, () -> gRecoltes.declarer(AUTRE_AGRI, new DonneesDeclaration(
                verger.getId(), TypeRecolte.NORMALE, "Chemlali", 100, AUJOURDHUI.plusDays(2), null)));
    }

    // ------------------------------------------------------------ examiner (responsable de collecte)

    @Test
    @DisplayName("Demandes : les urgentes en premier")
    void ordreDesDemandes() {
        declarerNormale(AUJOURDHUI.plusDays(1));
        gRecoltes.declarer(AGRI, new DonneesDeclaration(verger.getId(), TypeRecolte.URGENTE, "Chemlali", 500, null, "Pluie"));
        assertTrue(gDemandes.demandesEnAttente().get(0).isPrioritaire());
    }

    @Test
    @DisplayName("Accepter puis re-traiter la même demande : « déjà traitée » (E2)")
    void dejaTraitee() {
        Recolte r = declarerNormale(AUJOURDHUI.plusDays(3));
        gDemandes.accepter(r.getId());
        assertEquals(StatutRecolte.VALIDEE, relire(m.recoltes, r.getId()).getStatut());
        assertEquals(1, notifications.nombreNonLues(AGRI));
        assertThrows(RegleMetierException.class, () -> gDemandes.refuser(r.getId(), "Trop tard"));
    }

    // ------------------------------------------------------------ modification / annulation

    @Test
    @DisplayName("Annulation acceptée : la récolte passe « Annulée » ; plus aucune nouvelle demande possible")
    void annulation() {
        Recolte r = declarerNormale(AUJOURDHUI.plusDays(3));
        DemandeModification dm = gRecoltes.demanderAnnulation(r.getId(), AGRI, "Olives vendues");
        assertThrows(RegleMetierException.class,
                () -> gRecoltes.demanderAnnulation(r.getId(), AGRI, "Encore"));   // une seule demande à la fois
        gDemandes.accepterDemandeModification(dm.getId());
        Recolte relue = relire(m.recoltes, r.getId());
        assertEquals(StatutRecolte.ANNULEE, relue.getStatut());
        assertTrue(gRecoltes.raisonRefusDemande(relue).isPresent());
    }

    @Test
    @DisplayName("Modification de date sur une récolte planifiée : elle sort de la tournée (redevient « Validée »)")
    void modificationDate() {
        Recolte r = declarerNormale(AUJOURDHUI.plusDays(3));
        gDemandes.accepter(r.getId());
        Tournee t = tournees.enregistrer(new Tournee(AUJOURDHUI.plusDays(3), 1, 3000, 4L, COLLECTE, 1L));
        planifier(r.getId(), t.getId());

        DemandeModification dm = gRecoltes.demanderModification(r.getId(), AGRI, AUJOURDHUI.plusDays(6), 2500.0, "Pluie");
        gDemandes.accepterDemandeModification(dm.getId());
        Recolte relue = relire(m.recoltes, r.getId());
        assertEquals(StatutRecolte.VALIDEE, relue.getStatut());
        assertNull(relue.getTourneeId());
        assertEquals(2500, relue.getQuantiteEstimee());
        assertEquals(0, relire(tournees, t.getId()).getPoidsEstimeKg());   // la tournée ne contient plus cette récolte
    }

    @Test
    @DisplayName("E1 : la tournée démarre avant la décision → la demande est refusée automatiquement")
    void tourneeDemarreeEntreTemps() {
        Recolte r = declarerNormale(AUJOURDHUI.plusDays(3));
        gDemandes.accepter(r.getId());
        Tournee t = tournees.enregistrer(new Tournee(AUJOURDHUI, 1, 3000, 4L, COLLECTE, 1L));
        Recolte planifiee = planifier(r.getId(), t.getId());
        DemandeModification dm = gRecoltes.demanderAnnulation(r.getId(), AGRI, "Changement d'avis");

        t.demarrer(null);                                  // la tournée démarre entre-temps
        tournees.enregistrer(t);
        planifiee.demarrer();
        m.recoltes.enregistrer(planifiee);
        gDemandes.accepterDemandeModification(dm.getId());
        assertEquals(StatutDemande.REFUSEE, relire(m.demandesModification, dm.getId()).getStatut());
        assertEquals(StatutRecolte.EN_COURS, relire(m.recoltes, r.getId()).getStatut());
    }

    // ------------------------------------------------------------ étape 10 : scénarios des fiches 2.4.x encore sans test

    @Test
    @DisplayName("2.4.3 E1 : superficie négative ou localisation absente → refusé avec un message explicite")
    void vergerInvalide() {
        assertThrows(RegleMetierException.class, () -> gVergers.ajouter(AGRI,
                new DonneesVerger("Verger test", "Agareb", -2, 10, "Chemlali", 34.7, 10.5)));
        RegleMetierException e = assertThrows(RegleMetierException.class, () -> gVergers.ajouter(AGRI,
                new DonneesVerger("Verger test", " ", 2, 10, "Chemlali", 34.7, 10.5)));
        assertEquals("La localisation du verger est obligatoire.", e.getMessage());
    }

    @Test
    @DisplayName("2.4.8 E2 : récolte annulée entre-temps → le responsable ne peut plus l'accepter")
    void annuleeEntreTemps() {
        Recolte r = declarerNormale(AUJOURDHUI.plusDays(3));
        DemandeModification dm = gRecoltes.demanderAnnulation(r.getId(), AGRI, "Olives vendues");
        gDemandes.accepterDemandeModification(dm.getId());
        assertThrows(RegleMetierException.class, () -> gDemandes.accepter(r.getId()));
        assertEquals(StatutRecolte.ANNULEE, relire(m.recoltes, r.getId()).getStatut());
    }
}
