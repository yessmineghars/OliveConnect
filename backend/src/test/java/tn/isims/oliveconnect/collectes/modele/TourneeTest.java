package tn.isims.oliveconnect.collectes.modele;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/** Tests du cycle de vie d'une tournée (fig. 3.12) et de son historique SuiviTournee. */
class TourneeTest {

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 12, 15, 7, 30);

    private Tournee nouvelleTournee() {
        return new Tournee(LocalDate.of(2026, 12, 15), 1, 2500, 3L, 2L, 1L);
    }

    @Test
    @DisplayName("Une tournée naît « Planifiée » ; créneau 3 refusé")
    void creation() {
        assertEquals(StatutTournee.PLANIFIEE, nouvelleTournee().getStatut());
        assertThrows(RegleMetierException.class,
                () -> new Tournee(LocalDate.of(2026, 12, 15), 3, 0, 3L, 2L, 1L));
    }

    @Test
    @DisplayName("Chaque changement de statut produit une ligne d'historique")
    void historique() {
        Tournee t = nouvelleTournee();
        SuiviTournee suivi = t.demarrer(MAINTENANT);
        assertEquals(StatutTournee.PLANIFIEE, suivi.getAncienStatut());
        assertEquals(StatutTournee.EN_COURS, suivi.getNouveauStatut());
        assertEquals(MAINTENANT, suivi.getDateMiseAJour());
    }

    @Test
    @DisplayName("Étape intermédiaire : seulement sur une tournée en cours, le statut ne change pas")
    void etape() {
        Tournee t = nouvelleTournee();
        assertThrows(RegleMetierException.class, () -> t.enregistrerEtape("Verger terminé", MAINTENANT));
        t.demarrer(MAINTENANT);
        SuiviTournee suivi = t.enregistrerEtape("Départ vers le pressoir", MAINTENANT);
        assertEquals(StatutTournee.EN_COURS, t.getStatut());
        assertEquals("Départ vers le pressoir", suivi.getEtape());
        assertEquals("Départ vers le pressoir", t.getEtapeCourante());
    }

    @Test
    @DisplayName("Une tournée en cours ne peut être ni annulée ni modifiée")
    void enCours() {
        Tournee t = nouvelleTournee();
        t.demarrer(MAINTENANT);
        assertThrows(TransitionInterditeException.class, () -> t.annuler(MAINTENANT));
        assertThrows(RegleMetierException.class, () -> t.modifier(LocalDate.of(2026, 12, 16), 2));
    }

    @Test
    @DisplayName("Terminée et Annulée sont des états finaux")
    void etatsFinaux() {
        Tournee t = nouvelleTournee();
        t.demarrer(MAINTENANT);
        t.terminer(MAINTENANT);
        assertTrue(t.getStatut().estFinal());
        assertThrows(TransitionInterditeException.class, () -> t.demarrer(MAINTENANT));
        assertTrue(StatutTournee.ANNULEE.estFinal());
    }
}
