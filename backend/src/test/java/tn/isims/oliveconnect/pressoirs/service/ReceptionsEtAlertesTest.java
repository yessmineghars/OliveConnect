package tn.isims.oliveconnect.pressoirs.service;

import static org.junit.jupiter.api.Assertions.*;
import static tn.isims.oliveconnect.Montage.relire;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.Montage;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.collectes.modele.TypeRecolte;
import tn.isims.oliveconnect.collectes.service.DonneesAvancement;
import tn.isims.oliveconnect.collectes.service.DonneesTournee;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.ConflitException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ChefEquipe;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.comptes.modele.ResponsablePressoir;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Tracteur;
import tn.isims.oliveconnect.signalements.modele.DecisionAlerte;
import tn.isims.oliveconnect.signalements.modele.Signalement;
import tn.isims.oliveconnect.signalements.modele.StatutSignalement;
import tn.isims.oliveconnect.signalements.service.DonneesDecision;
import tn.isims.oliveconnect.signalements.service.DonneesSignalement;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;
import tn.isims.oliveconnect.vergers.modele.StatutVerger;
import tn.isims.oliveconnect.vergers.modele.Verger;

/** Tests de GestionnaireReceptions (fiche 2.4.15) et GestionnaireSignalements (fiches 2.4.5 et 2.4.12). */
class ReceptionsEtAlertesTest {

    private static final Long AGRI = 1L, COLLECTE = 3L, CHEF = 4L, RESP_NORD = 6L, RESP_SUD = 9L;
    private Montage m;
    private Verger verger;
    private Pressoir nord;
    private Benne b1, b2;

    @BeforeEach
    void preparer() {
        m = new Montage();
        m.compte(AGRI, new Agriculteur("Trabelsi", "Mohamed", "agri1", "x", "m@exemple.tn", "1"));
        m.compte(COLLECTE, new ResponsableCollecte("Karray", "Sami", "collecte", "x", "s@exemple.tn", "1"));
        m.compte(CHEF, new ChefEquipe("Jemli", "Hedi", "chef", "x", "h@exemple.tn", "1"));
        nord = m.pressoirs.enregistrer(new Pressoir("Pressoir Nord", "Sakiet Ezzit", 18000));
        Pressoir sud = m.pressoirs.enregistrer(new Pressoir("Pressoir Sud", "Thyna", 12000));
        m.compte(RESP_NORD, new ResponsablePressoir("Ellouze", "Nabil", "pressoir", "x", "n@exemple.tn", "1", nord.getId()));
        m.compte(RESP_SUD, new ResponsablePressoir("Sud", "Resp", "pressoir2", "x", "r@exemple.tn", "1", sud.getId()));

        verger = new Verger("Verger Agareb 1", "Agareb", 12, 1200, "Chemlali", 34.742, 10.528, AGRI);
        verger.setNiveauMaturite(NiveauMat.MATURE);       // avant d'enregistrer : la base garde ce qu'on lui donne
        m.vergers.enregistrer(verger);
        m.ressources.enregistrer(new Ouvrier("Ali Chaabane", "Cueilleur", "1"));
        m.ressources.enregistrer(new Tracteur("Tracteur T1", 101, "New Holland"));
        b1 = (Benne) m.ressources.enregistrer(new Benne("Benne B1", 201, 5000));
        b2 = (Benne) m.ressources.enregistrer(new Benne("Benne B2", 202, 5000));
    }

    /** Une tournée vers le Pressoir Nord, démarrée, avec 6 000 kg récoltés. */
    private Tournee tourneeEnRoute() {
        Recolte r = new Recolte(verger.getId(), AGRI, TypeRecolte.NORMALE, "Chemlali", 6000, Montage.AUJOURDHUI, null,
                LocalDateTime.of(2026, 12, 1, 9, 0));
        r.valider(LocalDateTime.of(2026, 12, 2, 9, 0));
        m.recoltes.enregistrer(r);
        Tournee t = m.gDemandes.planifier(COLLECTE, new DonneesTournee(Montage.AUJOURDHUI, 1, CHEF, nord.getId(),
                List.of(r.getId()), List.of(1L, 2L, 3L, 4L), false, false));
        m.gSuivi.demarrer(t.getId(), CHEF);
        m.gSuivi.saisirAvancement(r.getId(), CHEF, new DonneesAvancement(2, 6000, StatutVerger.RECOLTE, null));
        return t;
    }

    private DonneesReception reception(Tournee t, Benne b, double poids, boolean conforme, String commentaire) {
        return new DonneesReception(t.getId(), b.getId(), poids, "Extra", "Sain", 1, conforme, commentaire, null);
    }

    // ------------------------------------------------------------ réceptions

    @Test
    @DisplayName("Réception : capacité du pressoir diminuée ; dernière benne reçue → tournée « Terminée »")
    void receptionComplete() {
        Tournee t = tourneeEnRoute();
        assertEquals(1, m.gReceptions.tourneesAttendues(RESP_NORD).size());
        m.gReceptions.receptionner(RESP_NORD, reception(t, b1, 3500, true, null));
        assertEquals(14500, relire(m.pressoirs, nord.getId()).getCapaciteDisponible());
        assertEquals(StatutTournee.EN_COURS, relire(m.tournees, t.getId()).getStatut());
        m.gReceptions.receptionner(RESP_NORD, reception(t, b2, 2500, true, null));
        assertEquals(StatutTournee.TERMINEE, relire(m.tournees, t.getId()).getStatut());
        assertEquals(StatutRecolte.RECOLTEE, m.recoltes.lister().get(0).getStatut());
        assertTrue(m.gReceptions.tourneesAttendues(RESP_NORD).isEmpty());
    }

    @Test
    @DisplayName("Réception : benne déjà reçue (conflit), poids incohérent, pressoir d'un autre responsable")
    void receptionErreurs() {
        Tournee t = tourneeEnRoute();
        m.gReceptions.receptionner(RESP_NORD, reception(t, b1, 3500, true, null));
        assertThrows(ConflitException.class, () -> m.gReceptions.receptionner(RESP_NORD, reception(t, b1, 100, true, null)));
        assertThrows(RegleMetierException.class, () -> m.gReceptions.receptionner(RESP_NORD, reception(t, b2, 9000, true, null)));
        assertThrows(AccesRefuseException.class, () -> m.gReceptions.receptionner(RESP_SUD, reception(t, b2, 2500, true, null)));
    }

    @Test
    @DisplayName("A2 : réception non conforme → commentaire obligatoire et responsable de collecte prévenu")
    void nonConforme() {
        Tournee t = tourneeEnRoute();
        long avant = m.notifications.nombreNonLues(COLLECTE);
        assertThrows(RegleMetierException.class, () -> m.gReceptions.receptionner(RESP_NORD, reception(t, b1, 3500, false, "")));
        m.gReceptions.receptionner(RESP_NORD, reception(t, b1, 3500, false, "Olives abîmées"));
        assertEquals(avant + 1, m.notifications.nombreNonLues(COLLECTE));
    }

    // ------------------------------------------------------------ alertes

    private DonneesSignalement alerte(double lat, double lng, boolean completer) {
        return new DonneesSignalement(verger.getId(), "Ravageurs", "Moyenne", "Mouche de l'olive", lat, lng,
                null, completer);
    }

    @Test
    @DisplayName("Signaler E1 : position à plus de 3 km du verger refusée")
    void positionHorsVerger() {
        assertThrows(RegleMetierException.class, () -> m.gSignalements.signaler(AGRI, alerte(34.95, 10.528, false)));
        Signalement s = m.gSignalements.signaler(AGRI, alerte(34.750, 10.530, false));
        assertEquals(StatutSignalement.NOUVELLE, s.getStatut());
    }

    @Test
    @DisplayName("Signaler E2 : alerte du même type déjà ouverte → conflit, ou complément si accepté")
    void alerteDejaOuverte() {
        Signalement s = m.gSignalements.signaler(AGRI, alerte(34.742, 10.528, false));
        ConflitException e = assertThrows(ConflitException.class, () -> m.gSignalements.signaler(AGRI, alerte(34.742, 10.528, false)));
        assertEquals(s.getId(), e.getIdExistant());
        m.gSignalements.signaler(AGRI, alerte(34.742, 10.528, true));
        assertEquals(1, m.gSignalements.historique(s.getId()).size());
    }

    @Test
    @DisplayName("Traiter A1 : décision « récolte urgente » → récolte urgente déjà validée, alerte « Traitée »")
    void recolteUrgente() {
        Signalement s = m.gSignalements.signaler(AGRI, alerte(34.742, 10.528, false));
        assertThrows(RegleMetierException.class, () -> m.gSignalements.decider(s.getId(), COLLECTE,
                new DonneesDecision(DecisionAlerte.RECOLTE_URGENTE, "Vite", null, true)));
        m.gSignalements.decider(s.getId(), COLLECTE, new DonneesDecision(DecisionAlerte.RECOLTE_URGENTE, "Vite", 800.0, true));
        assertEquals(StatutSignalement.TRAITEE, m.gSignalements.consulter(s.getId()).getStatut());
        Recolte urgente = m.recoltes.lister().get(0);
        assertEquals(StatutRecolte.VALIDEE, urgente.getStatut());
        assertTrue(urgente.isPrioritaire());
        assertEquals(LocalDate.of(2026, 12, 9), urgente.getDateSouhaitee());
    }

    @Test
    @DisplayName("Traiter A2 : précisions demandées → l'alerte reste « En cours » ; un autre responsable est refusé")
    void precision() {
        Signalement s = m.gSignalements.signaler(AGRI, alerte(34.742, 10.528, false));
        m.gSignalements.decider(s.getId(), COLLECTE, new DonneesDecision(DecisionAlerte.PRECISION, "Photo ?", null, false));
        assertEquals(StatutSignalement.EN_COURS, m.gSignalements.consulter(s.getId()).getStatut());
        assertThrows(RegleMetierException.class, () -> m.gSignalements.decider(s.getId(), 99L,
                new DonneesDecision(DecisionAlerte.REJET, "Doublon", null, false)));
    }

    // ------------------------------------------------------------ étape 10 : scénarios des fiches 2.4.x encore sans test

    @Test
    @DisplayName("2.4.15 A1 : benne qui ne fait pas partie de la tournée → réception refusée")
    void benneHorsTournee() {
        Tournee t = tourneeEnRoute();
        Benne autre = (Benne) m.ressources.enregistrer(new Benne("Benne B9", 209, 5000));
        RegleMetierException e = assertThrows(RegleMetierException.class,
                () -> m.gReceptions.receptionner(RESP_NORD, reception(t, autre, 1000, true, null)));
        assertEquals("Cette benne ne fait pas partie de la tournée.", e.getMessage());
    }

    @Test
    @DisplayName("2.4.12 A3 : décision sans notification → l'agriculteur n'est pas prévenu")
    void decisionSansNotification() {
        Signalement s = m.gSignalements.signaler(AGRI, alerte(34.742, 10.528, false));
        long avant = m.notifications.nombreNonLues(AGRI);
        m.gSignalements.decider(s.getId(), COLLECTE, new DonneesDecision(DecisionAlerte.INTERVENTION, "Traitement fait", null, false));
        assertEquals(StatutSignalement.TRAITEE, m.gSignalements.consulter(s.getId()).getStatut());
        assertEquals(avant, m.notifications.nombreNonLues(AGRI));
    }
}
