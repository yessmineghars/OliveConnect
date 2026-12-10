package tn.isims.oliveconnect.ressources.service;

import static org.junit.jupiter.api.Assertions.*;
import static tn.isims.oliveconnect.Montage.relire;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.Montage;
import tn.isims.oliveconnect.commun.ConfirmationRequiseException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.ressources.modele.Affectation;
import tn.isims.oliveconnect.ressources.modele.Materiel;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.StatutAffectation;
import tn.isims.oliveconnect.ressources.modele.StatutRessource;

/** Tests de GestionnaireOuvriers, GestionnaireMateriels et des indisponibilités (fiche 2.4.14). */
class RessourcesServicesTest {

    private static final Long LOGISTIQUE = 5L;
    private Montage m;

    @BeforeEach
    void preparer() {
        m = new Montage();
    }

    private DonneesMateriel benne(String nom, int reference) {
        return new DonneesMateriel("Benne", nom, reference, null, 5000.0, null, null);
    }

    @Test
    @DisplayName("Ouvrier : téléphone à 8 chiffres obligatoire ; un nouvel ouvrier est « Disponible »")
    void ajouterOuvrier() {
        assertThrows(RegleMetierException.class,
                () -> m.gOuvriers.ajouter(LOGISTIQUE, new DonneesOuvrier("Ali", "Cueilleur", "123")));
        Ouvrier o = m.gOuvriers.ajouter(LOGISTIQUE, new DonneesOuvrier("Ali Chaabane", "Cueilleur", "50111222"));
        assertEquals(StatutRessource.DISPONIBLE, o.getStatut());
        assertEquals(LOGISTIQUE, o.getResponsableLogistiqueId());
    }

    @Test
    @DisplayName("Matériel E1 : identifiant unique et capacité de benne > 0")
    void materielE1() {
        m.gMateriels.ajouter(LOGISTIQUE, benne("Benne B1", 201));
        assertThrows(RegleMetierException.class, () -> m.gMateriels.ajouter(LOGISTIQUE, benne("Benne B2", 201)));
        assertThrows(RegleMetierException.class, () -> m.gMateriels.ajouter(LOGISTIQUE,
                new DonneesMateriel("Benne", "Benne B3", 203, null, 0.0, null, null)));
    }

    @Test
    @DisplayName("Fig. 3.15 : suppression seulement « Hors service » (panne → irréparable → supprimer)")
    void suppressionMateriel() {
        Materiel b = m.gMateriels.ajouter(LOGISTIQUE, benne("Benne B1", 201));
        assertThrows(RegleMetierException.class, () -> m.gMateriels.supprimer(b.getId()));
        m.gMateriels.signalerPanne(b.getId(), false);
        m.gMateriels.declarerIrreparable(b.getId());
        m.gMateriels.supprimer(b.getId());
        assertTrue(m.ressources.trouverParId(b.getId()).isEmpty());
    }

    @Test
    @DisplayName("Stock : sortie impossible au-delà du stock ; « stock faible » sous 5")
    void stock() {
        Materiel filets = m.gMateriels.ajouter(LOGISTIQUE,
                new DonneesMateriel("Materiel", "Filets", 301, null, null, "Filet", 6.0));
        assertThrows(RegleMetierException.class, () -> m.gMateriels.mouvementStock(filets.getId(), -10));
        m.gMateriels.mouvementStock(filets.getId(), -2);
        assertTrue(m.gMateriels.stockFaible((Materiel) relire(m.ressources, filets.getId())));
        assertEquals(1, m.gMateriels.approvisionnements().size());
    }

    @Test
    @DisplayName("E2 : panne d'une benne affectée → confirmation, puis retirée de la tournée et collecte prévenue")
    void impactSurLesTournees() {
        Materiel b = m.gMateriels.ajouter(LOGISTIQUE, benne("Benne B1", 201));
        Affectation a = m.gAffectations.affecter(b.getId(), 7L, LocalDate.of(2026, 12, 12));
        assertEquals(StatutRessource.AFFECTE, relire(m.ressources, b.getId()).getStatut());

        assertThrows(ConfirmationRequiseException.class, () -> m.gMateriels.signalerPanne(b.getId(), false));
        m.gMateriels.signalerPanne(b.getId(), true);
        assertEquals(StatutRessource.EN_MAINTENANCE, relire(m.ressources, b.getId()).getStatut());
        assertEquals(StatutAffectation.ANNULEE, relire(m.affectations, a.getId()).getStatut());
    }

    @Test
    @DisplayName("E2 : refus si la ressource est utilisée par une tournée EN COURS")
    void tourneeEnCours() {
        Ouvrier o = m.gOuvriers.ajouter(LOGISTIQUE, new DonneesOuvrier("Ali Chaabane", "Cueilleur", "50111222"));
        m.gAffectations.affecter(o.getId(), 7L, Montage.AUJOURDHUI);
        m.gAffectations.demarrer(7L);
        assertThrows(RegleMetierException.class, () -> m.gOuvriers.supprimer(o.getId(), true));
    }

    @Test
    @DisplayName("Indisponibilité qui couvre aujourd'hui : ouvrier « Indisponible », puis levée → « Disponible »")
    void indisponibilite() {
        Ouvrier o = m.gOuvriers.ajouter(LOGISTIQUE, new DonneesOuvrier("Rim Zouari", "Vibreur", "50555666"));
        var periode = m.gAffectations.declarerIndisponibilite(o.getId(), Montage.AUJOURDHUI,
                Montage.AUJOURDHUI.plusDays(2), "Maladie", false);
        assertEquals(StatutRessource.INDISPONIBLE, relire(m.ressources, o.getId()).getStatut());
        assertEquals("Indisponible", m.gAffectations.raisonIndisponibilite(relire(m.ressources, o.getId()), Montage.AUJOURDHUI, null).orElseThrow());
        m.gAffectations.leverIndisponibilite(periode.getId());
        assertEquals(StatutRessource.DISPONIBLE, relire(m.ressources, o.getId()).getStatut());
    }
}
