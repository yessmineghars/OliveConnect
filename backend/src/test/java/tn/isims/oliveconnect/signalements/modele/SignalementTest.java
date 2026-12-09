package tn.isims.oliveconnect.signalements.modele;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/** Tests du cycle de vie d'une alerte (⚠ StatutSignalement, diagramme à ajouter au rapport). */
class SignalementTest {

    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 12, 9, 9, 0);

    private Signalement nouvelleAlerte() {
        return new Signalement(1L, 1L, MAINTENANT, "Pluie", "Fortes pluies annoncées", "Élevée",
                34.74, 10.76, null);
    }

    @Test
    @DisplayName("Une alerte naît « Nouvelle » et ouverte ; description obligatoire")
    void creation() {
        assertEquals(StatutSignalement.NOUVELLE, nouvelleAlerte().getStatut());
        assertTrue(nouvelleAlerte().estOuverte());
        assertThrows(RegleMetierException.class, () -> new Signalement(1L, 1L, MAINTENANT, "Pluie", "",
                "Faible", 0, 0, null));
    }

    @Test
    @DisplayName("Prise en charge puis traitement : historique et état final")
    void traitement() {
        Signalement s = nouvelleAlerte();
        SuiviSignalement suivi = s.prendreEnCharge(2L, "Sami Ben Ali", MAINTENANT);
        assertEquals(StatutSignalement.EN_COURS, suivi.getNouveauStatut());
        s.traiter("RECOLTE_URGENTE", "Récolte avancée au 10/12", false, MAINTENANT);
        assertEquals(StatutSignalement.TRAITEE, s.getStatut());
        assertFalse(s.estOuverte());
    }

    @Test
    @DisplayName("E1 : déjà prise en charge par un autre responsable")
    void dejaPriseEnCharge() {
        Signalement s = nouvelleAlerte();
        s.prendreEnCharge(2L, "Sami Ben Ali", MAINTENANT);
        assertThrows(RegleMetierException.class, () -> s.prendreEnCharge(9L, "Autre", MAINTENANT));
    }

    @Test
    @DisplayName("E2 : décision et commentaire obligatoires ; une alerte rejetée ne se rouvre pas")
    void rejet() {
        Signalement s = nouvelleAlerte();
        assertThrows(RegleMetierException.class, () -> s.traiter("REJET", "", true, MAINTENANT));
        s.traiter("REJET", "Doublon", true, MAINTENANT);
        assertEquals(StatutSignalement.REJETEE, s.getStatut());
        assertThrows(TransitionInterditeException.class, () -> s.prendreEnCharge(2L, "Sami", MAINTENANT));
    }
}
