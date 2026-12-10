package tn.isims.oliveconnect.collectes.service;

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
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.ConfirmationRequiseException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ChefEquipe;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.comptes.modele.ResponsablePressoir;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.StatutAffectation;
import tn.isims.oliveconnect.ressources.modele.StatutRessource;
import tn.isims.oliveconnect.ressources.modele.Tracteur;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;
import tn.isims.oliveconnect.vergers.modele.StatutVerger;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Tests de la planification (GestionnaireDemandes, fiches 2.4.8 / 2.4.9 / 2.4.11)
 * et du suivi sur le terrain (GestionnaireSuivi, fiche 2.4.13).
 * Météo simulée de décembre 2026 : pluie de 12 mm le 13, temps sec le 10 et le 14.
 */
class PlanificationEtSuiviTest {

    private static final Long AGRI = 1L, COLLECTE = 3L, CHEF = 4L, AUTRE_CHEF = 8L, PRESSOIR_RESP = 6L;
    private static final LocalDate JOUR_SEC = LocalDate.of(2026, 12, 10);
    private static final LocalDate JOUR_PLUIE = LocalDate.of(2026, 12, 13);

    private Montage m;
    private Recolte recolteA, recolteB;            // 3000 kg et 4000 kg, « Validées », vergers mûrs
    private Ressource ouvrier, tracteur, benne1, benne2;
    private Pressoir nord, centre;

    @BeforeEach
    void preparer() {
        m = new Montage();
        m.compte(AGRI, new Agriculteur("Trabelsi", "Mohamed", "agri1", "x", "m@exemple.tn", "1"));
        m.compte(COLLECTE, new ResponsableCollecte("Karray", "Sami", "collecte", "x", "s@exemple.tn", "1"));
        m.compte(CHEF, new ChefEquipe("Jemli", "Hedi", "chef", "x", "h@exemple.tn", "1"));
        m.compte(AUTRE_CHEF, new ChefEquipe("Autre", "Chef", "chef2", "x", "c@exemple.tn", "1"));

        nord = m.pressoirs.enregistrer(new Pressoir("Pressoir Nord", "Sakiet Ezzit", 8000));
        centre = m.pressoirs.enregistrer(new Pressoir("Pressoir Centre", "El Ain", 25000));
        m.compte(PRESSOIR_RESP, new ResponsablePressoir("Ellouze", "Nabil", "pressoir", "x", "n@exemple.tn", "1", nord.getId()));

        recolteA = recolteValidee(vergerMur("Verger A"), 3000);
        recolteB = recolteValidee(vergerMur("Verger B"), 4000);

        ouvrier = m.ressources.enregistrer(new Ouvrier("Ali Chaabane", "Cueilleur", "1"));
        tracteur = m.ressources.enregistrer(new Tracteur("Tracteur T1", 101, "New Holland"));
        benne1 = m.ressources.enregistrer(new Benne("Benne B1", 201, 5000));
        benne2 = m.ressources.enregistrer(new Benne("Benne B2", 202, 5000));
    }

    /** Version actuelle d'un objet, relue dans la base (les champs du test gardent l'état du début). */
    private Recolte lue(Recolte r) { return relire(m.recoltes, r.getId()); }
    private Tournee lue(Tournee t) { return relire(m.tournees, t.getId()); }
    private Ressource lue(Ressource r) { return relire(m.ressources, r.getId()); }

    private Verger vergerMur(String nom) {
        Verger v = new Verger(nom, "Agareb", 5, 500, "Chemlali", 34.7, 10.5, AGRI);
        v.setNiveauMaturite(NiveauMat.MATURE);          // avant d'enregistrer : la base garde ce qu'on lui donne
        return m.vergers.enregistrer(v);
    }

    private Recolte recolteValidee(Verger v, double kg) {
        Recolte r = new Recolte(v.getId(), AGRI, TypeRecolte.NORMALE, "Chemlali", kg, JOUR_SEC, null,
                LocalDateTime.of(2026, 12, 1, 9, 0));
        r.valider(LocalDateTime.of(2026, 12, 2, 9, 0));
        return m.recoltes.enregistrer(r);
    }

    /** Formulaire complet : récoltes A et B, toutes les ressources, pressoir Centre. */
    private DonneesTournee formulaire(LocalDate date, Long pressoirId, List<Long> ressourceIds, boolean confirmer) {
        return new DonneesTournee(date, 1, CHEF, pressoirId, List.of(recolteA.getId(), recolteB.getId()),
                ressourceIds, true, confirmer);
    }

    private List<Long> toutesLesRessources() {
        return List.of(ouvrier.getId(), tracteur.getId(), benne1.getId(), benne2.getId());
    }

    private Tournee planifierNormalement() {
        return m.gDemandes.planifier(COLLECTE, formulaire(JOUR_SEC, centre.getId(), toutesLesRessources(), false));
    }

    // ------------------------------------------------------------ planifier

    @Test
    @DisplayName("Planifier : tournée « Planifiée », récoltes « Planifiées », ressources « Affecté », chef et agriculteur notifiés")
    void planifier() {
        Tournee t = planifierNormalement();
        assertEquals(StatutTournee.PLANIFIEE, lue(t).getStatut());
        assertEquals(7000, lue(t).getPoidsEstimeKg());
        assertEquals(StatutRecolte.PLANIFIEE, lue(recolteA).getStatut());
        assertEquals(t.getId(), lue(recolteB).getTourneeId());
        assertEquals(StatutRessource.AFFECTE, lue(benne1).getStatut());
        assertEquals(4, m.affectations.rechercherParTournee(t.getId()).size());
        assertEquals(1, m.notifications.nombreNonLues(CHEF));
        assertEquals(2, m.notifications.nombreNonLues(AGRI));      // une notification par récolte
    }

    @Test
    @DisplayName("Erreur bloquante : pas de tracteur, et bennes trop petites")
    void ressourcesInsuffisantes() {
        RegleMetierException e = assertThrows(RegleMetierException.class, () -> m.gDemandes.planifier(COLLECTE,
                formulaire(JOUR_SEC, centre.getId(), List.of(ouvrier.getId(), benne1.getId()), false)));
        assertTrue(e.getMessage().contains("tracteur"));
        assertTrue(e.getMessage().contains("bennes insuffisante"));
        assertEquals(StatutRecolte.VALIDEE, lue(recolteA).getStatut());   // rien n'a changé
    }

    @Test
    @DisplayName("E2 : pressoir Nord trop petit (8 000 kg pour 7 000 + autre tournée) → le pressoir Centre est proposé")
    void pressoirSature() {
        Tournee premiere = planifierNormalement();                     // 7 000 kg vers le Centre
        premiere.setPressoirId(nord.getId());                          // … en fait vers le Nord : il reste 1 000 kg
        m.tournees.enregistrer(premiere);
        VerificationPlanification v = m.gDemandes.verifierPlanification(List.of(recolteA.getId()), JOUR_SEC,
                nord.getId(), List.of(), null);
        assertEquals(1000, v.capaciteRestantePressoir());
        assertEquals(centre.getId(), v.pressoirPropose());
    }

    @Test
    @DisplayName("Une ressource déjà affectée le même jour n'est pas libre")
    void ressourceDejaPrise() {
        planifierNormalement();
        assertEquals("Déjà affecté à la tournée n°1",
                m.gAffectations.raisonIndisponibilite(benne1, JOUR_SEC, null).orElseThrow());
        assertTrue(m.gAffectations.raisonIndisponibilite(benne1, JOUR_SEC.plusDays(1), null).isEmpty());
    }

    @Test
    @DisplayName("A1 : pluie annoncée le 13/12 → confirmation demandée, date proposée le 14/12 ; confirmé → planifié")
    void meteoDefavorable() {
        ConfirmationRequiseException e = assertThrows(ConfirmationRequiseException.class, () -> m.gDemandes.planifier(
                COLLECTE, formulaire(JOUR_PLUIE, centre.getId(), toutesLesRessources(), false)));
        assertTrue(e.getMessage().contains("Pluie prévue (12 mm)"));
        assertTrue(e.getMessage().contains("14/12/2026"));
        Tournee t = m.gDemandes.planifier(COLLECTE, formulaire(JOUR_PLUIE, centre.getId(), toutesLesRessources(), true));
        assertEquals(JOUR_PLUIE, lue(t).getDate());
    }

    @Test
    @DisplayName("Maturité insuffisante → avertissement")
    void maturiteInsuffisante() {
        Verger verger = relire(m.vergers, recolteA.getVergerId());
        verger.setNiveauMaturite(NiveauMat.IMMATURE);
        m.vergers.enregistrer(verger);
        VerificationPlanification v = m.gDemandes.verifierPlanification(List.of(recolteA.getId()), JOUR_SEC,
                centre.getId(), toutesLesRessources(), null);
        assertFalse(v.maturite().get(0).suffisante());
        assertFalse(v.avertissements().isEmpty());
    }

    // ------------------------------------------------------------ modifier / annuler

    @Test
    @DisplayName("Modifier : la récolte retirée redevient « Validée » ; plus de modification après le démarrage (E1)")
    void modifier() {
        Tournee t = planifierNormalement();
        DonneesTournee sansB = new DonneesTournee(JOUR_SEC.plusDays(1), 2, CHEF, centre.getId(),
                List.of(recolteA.getId()), toutesLesRessources(), false, false);
        m.gDemandes.modifierTournee(t.getId(), sansB);
        assertEquals(StatutRecolte.VALIDEE, lue(recolteB).getStatut());
        assertEquals(3000, lue(t).getPoidsEstimeKg());
        assertEquals(2, lue(t).getCreneau());

        m.gSuivi.demarrer(t.getId(), CHEF);
        assertThrows(RegleMetierException.class, () -> m.gDemandes.modifierTournee(t.getId(), sansB));
    }

    @Test
    @DisplayName("Annuler : tournée « Annulée », récoltes « Validées », ressources libérées, historique gardé")
    void annuler() {
        Tournee t = planifierNormalement();
        m.gDemandes.annulerTournee(t.getId());
        assertEquals(StatutTournee.ANNULEE, lue(t).getStatut());
        assertEquals(StatutRecolte.VALIDEE, lue(recolteA).getStatut());
        assertNull(lue(recolteA).getTourneeId());
        assertEquals(StatutRessource.DISPONIBLE, lue(tracteur).getStatut());
        assertEquals(StatutAffectation.ANNULEE, m.affectations.rechercherParTournee(t.getId()).get(0).getStatut());
        assertEquals(1, m.gSuivi.historique(t.getId()).size());
    }

    // ------------------------------------------------------------ suivi sur le terrain

    @Test
    @DisplayName("Suivi complet : démarrer, verger terminé, verger non récolté, départ, fin de tournée")
    void suiviComplet() {
        Tournee t = planifierNormalement();
        m.gSuivi.demarrer(t.getId(), CHEF);
        assertEquals(StatutRecolte.EN_COURS, lue(recolteA).getStatut());
        assertEquals(StatutAffectation.EN_COURS, m.affectations.rechercherParTournee(t.getId()).get(0).getStatut());

        // Verger A terminé
        m.gSuivi.saisirAvancement(recolteA.getId(), CHEF, new DonneesAvancement(1, 3100, StatutVerger.RECOLTE, null));
        assertEquals(StatutRecolte.RECOLTEE, lue(recolteA).getStatut());
        // Verger B : non récolté, motif obligatoire
        assertThrows(RegleMetierException.class, () -> m.gSuivi.saisirAvancement(recolteB.getId(), CHEF,
                new DonneesAvancement(0, 0, StatutVerger.NON_RECOLTE, " ")));
        m.gSuivi.saisirAvancement(recolteB.getId(), CHEF, new DonneesAvancement(0, 0, StatutVerger.NON_RECOLTE, "Accès impossible"));

        m.gSuivi.departPressoir(t.getId(), CHEF);
        m.gSuivi.terminer(t.getId(), CHEF);

        assertEquals(StatutTournee.TERMINEE, lue(t).getStatut());
        assertEquals(StatutRecolte.VALIDEE, lue(recolteB).getStatut());     // à replanifier (⚠ EN_COURS → VALIDEE)
        assertNull(lue(recolteB).getTourneeId());
        assertEquals(StatutRessource.DISPONIBLE, lue(benne1).getStatut());
        // Historique : démarrage, verger terminé, départ vers le pressoir, fin
        assertEquals(4, m.gSuivi.historique(t.getId()).size());
    }

    @Test
    @DisplayName("Avancement E1 : la capacité des bennes (10 000 kg) ne peut pas être dépassée")
    void capaciteBennesDepassee() {
        Tournee t = planifierNormalement();
        m.gSuivi.demarrer(t.getId(), CHEF);
        m.gSuivi.saisirAvancement(recolteA.getId(), CHEF, new DonneesAvancement(1, 6000, StatutVerger.PARTIELLEMENT_RECOLTE, null));
        assertThrows(RegleMetierException.class, () -> m.gSuivi.saisirAvancement(recolteB.getId(), CHEF,
                new DonneesAvancement(1, 4500, StatutVerger.PARTIELLEMENT_RECOLTE, null)));
    }

    @Test
    @DisplayName("Un autre chef d'équipe ne peut pas démarrer la tournée ; une tournée terminée est figée (E2)")
    void droitsEtTourneeFigee() {
        Tournee t = planifierNormalement();
        assertThrows(AccesRefuseException.class, () -> m.gSuivi.demarrer(t.getId(), AUTRE_CHEF));
        m.gSuivi.demarrer(t.getId(), CHEF);
        m.gSuivi.terminer(t.getId(), CHEF);
        assertThrows(RegleMetierException.class, () -> m.gSuivi.departPressoir(t.getId(), CHEF));
    }

    @Test
    @DisplayName("Départ vers le pressoir : seul le responsable du pressoir de destination est prévenu")
    void departPressoir() {
        Tournee t = m.gDemandes.planifier(COLLECTE, new DonneesTournee(JOUR_SEC, 1, CHEF, nord.getId(),
                List.of(recolteA.getId()), toutesLesRessources(), false, false));
        m.gSuivi.demarrer(t.getId(), CHEF);
        m.gSuivi.departPressoir(t.getId(), CHEF);
        assertEquals(1, m.notifications.nombreNonLues(PRESSOIR_RESP));
        assertEquals("Départ vers le pressoir", lue(t).getEtapeCourante());
    }

    // ------------------------------------------------------------ étape 10 : scénarios des fiches 2.4.x encore sans test

    @Test
    @DisplayName("2.4.10 A3 : sans notification, les agriculteurs ne sont pas prévenus (le chef d'équipe l'est toujours)")
    void sansNotification() {
        m.gDemandes.planifier(COLLECTE, new DonneesTournee(JOUR_SEC, 1, CHEF, centre.getId(),
                List.of(recolteA.getId(), recolteB.getId()), toutesLesRessources(), false, false));
        assertEquals(0, m.notifications.nombreNonLues(AGRI));
        assertEquals(1, m.notifications.nombreNonLues(CHEF));
    }

    @Test
    @DisplayName("2.4.10 E3 : aucune récolte acceptée choisie → planification refusée")
    void aucuneRecolte() {
        assertThrows(RegleMetierException.class, () -> m.gDemandes.planifier(COLLECTE, new DonneesTournee(JOUR_SEC, 1,
                CHEF, centre.getId(), List.of(), toutesLesRessources(), true, false)));
    }

    @Test
    @DisplayName("2.4.10 E1 / 2.4.11 : aucune prévision reçue pour ce jour → pas d'avertissement météo")
    void sansPrevision() {
        VerificationPlanification v = m.gDemandes.verifierPlanification(List.of(recolteA.getId()),
                LocalDate.of(2027, 1, 20), centre.getId(), toutesLesRessources(), null);
        assertNull(v.meteo());
        assertTrue(v.meteoFavorable());
    }
}
