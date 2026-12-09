package tn.isims.oliveconnect.pressoirs.modele;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.ressources.modele.Benne;

/** Tests des contrôles de la réception au pressoir (fiche 2.4.15). */
class ReceptionOlivesTest {

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 12, 15, 16, 0);
    private final Benne benne = new Benne("Benne B1", 201, 1000);

    @Test
    @DisplayName("Poids supérieur à la capacité de la benne : incohérent")
    void poidsIncoherent() {
        assertThrows(RegleMetierException.class, () -> new ReceptionOlives(7L, benne, 1L, 6L, MAINTENANT,
                1200, "Extra", "Bon", 1, true, null));
    }

    @Test
    @DisplayName("Non conforme sans commentaire : refusé ; avec commentaire : accepté")
    void nonConforme() {
        assertThrows(RegleMetierException.class, () -> new ReceptionOlives(7L, benne, 1L, 6L, MAINTENANT,
                800, "Seconde", "Moyen", 8, false, ""));
        ReceptionOlives r = new ReceptionOlives(7L, benne, 1L, 6L, MAINTENANT,
                800, "Seconde", "Moyen", 8, false, "Trop de feuilles");
        assertFalse(r.isConforme());
    }

    @Test
    @DisplayName("Pressoir : capacité négative refusée")
    void capacitePressoir() {
        Pressoir p = new Pressoir("Pressoir Nord", "Sfax", 5000);
        assertThrows(RegleMetierException.class, () -> p.mettreAJourCapacite(-1));
        assertEquals(5000, p.getCapaciteDisponible());
    }
}
