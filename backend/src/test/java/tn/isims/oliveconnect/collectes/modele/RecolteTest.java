package tn.isims.oliveconnect.collectes.modele;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/** Tests du cycle de vie d'une récolte (diagramme d'états-transitions fig. 3.11). */
class RecolteTest {

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 12, 9, 10, 0);

    /** Petite fabrique : une récolte normale de 1 000 kg. */
    private Recolte nouvelleRecolte() {
        return new Recolte(1L, 1L, TypeRecolte.NORMALE, "Chemlali", 1000,
                LocalDate.of(2026, 12, 15), null, MAINTENANT);
    }

    @Test
    @DisplayName("Une récolte déclarée commence « En attente »")
    void declarationEnAttente() {
        assertEquals(StatutRecolte.EN_ATTENTE, nouvelleRecolte().getStatut());
    }

    @Test
    @DisplayName("Quantité nulle ou négative : refusée")
    void quantiteInvalide() {
        assertThrows(RegleMetierException.class, () -> new Recolte(1L, 1L, TypeRecolte.NORMALE, "Chemlali", 0,
                LocalDate.of(2026, 12, 15), null, MAINTENANT));
    }

    @Test
    @DisplayName("Récolte urgente : motif obligatoire, puis marquée prioritaire")
    void urgente() {
        assertThrows(RegleMetierException.class, () -> new Recolte(1L, 1L, TypeRecolte.URGENTE, "Chemlali", 500,
                LocalDate.of(2026, 12, 10), " ", MAINTENANT));
        Recolte r = new Recolte(1L, 1L, TypeRecolte.URGENTE, "Chemlali", 500,
                LocalDate.of(2026, 12, 10), "Pluie annoncée", MAINTENANT);
        assertTrue(r.isPrioritaire());
    }

    @Test
    @DisplayName("Parcours complet : En attente → Validée → Planifiée → En cours → Récoltée")
    void parcoursNormal() {
        Recolte r = nouvelleRecolte();
        r.valider(MAINTENANT);
        r.planifier(7L);
        assertEquals(7L, r.getTourneeId());
        r.demarrer();
        r.enregistrerAvancement(600, 2, MAINTENANT);
        assertEquals(60, r.getAvancement());
        r.cloturer();
        assertEquals(StatutRecolte.RECOLTEE, r.getStatut());
        assertEquals(100, r.getAvancement());
        assertTrue(r.getStatut().estFinal());
    }

    @Test
    @DisplayName("Refus : motif obligatoire ; ensuite la récolte ne peut plus évoluer")
    void refus() {
        Recolte r = nouvelleRecolte();
        assertThrows(RegleMetierException.class, () -> r.refuser("", MAINTENANT));
        r.refuser("Maturité insuffisante", MAINTENANT);
        assertEquals(StatutRecolte.REFUSEE, r.getStatut());
        assertThrows(TransitionInterditeException.class, () -> r.valider(MAINTENANT));
    }

    @Test
    @DisplayName("Transition absente du diagramme : En attente → En cours est interdite")
    void transitionInterdite() {
        Recolte r = nouvelleRecolte();
        assertThrows(TransitionInterditeException.class, r::demarrer);
        assertEquals(StatutRecolte.EN_ATTENTE, r.getStatut());   // le statut n'a pas changé
    }

    @Test
    @DisplayName("Verger non récolté : la fin de tournée remet la récolte « Validée » (⚠ ajout)")
    void nonRecoltee() {
        Recolte r = nouvelleRecolte();
        r.valider(MAINTENANT);
        r.planifier(7L);
        r.demarrer();
        assertThrows(RegleMetierException.class, () -> r.marquerNonRecoltee("", MAINTENANT));
        r.marquerNonRecoltee("Accès impossible", MAINTENANT);
        r.cloturer();
        assertEquals(StatutRecolte.VALIDEE, r.getStatut());
        assertNull(r.getTourneeId());
    }

    @Test
    @DisplayName("Annulation possible avant le démarrage, impossible après (⚠ ANNULEE)")
    void annulation() {
        Recolte avant = nouvelleRecolte();
        avant.valider(MAINTENANT);
        avant.planifier(7L);
        assertTrue(avant.estModifiable());
        avant.annuler();
        assertEquals(StatutRecolte.ANNULEE, avant.getStatut());

        Recolte apres = nouvelleRecolte();
        apres.valider(MAINTENANT);
        apres.planifier(7L);
        apres.demarrer();
        assertFalse(apres.estModifiable());
        assertThrows(TransitionInterditeException.class, apres::annuler);
    }

    @Test
    @DisplayName("Avancement : quantités négatives refusées")
    void avancementNegatif() {
        Recolte r = nouvelleRecolte();
        r.valider(MAINTENANT);
        r.planifier(7L);
        r.demarrer();
        assertThrows(RegleMetierException.class, () -> r.enregistrerAvancement(-5, 1, MAINTENANT));
    }
}
