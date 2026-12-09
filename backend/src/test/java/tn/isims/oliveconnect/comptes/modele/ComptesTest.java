package tn.isims.oliveconnect.comptes.modele;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/** Tests des comptes : héritage Utilisateur et demande d'inscription. */
class ComptesTest {

    @Test
    @DisplayName("Le profil d'un utilisateur est le nom de sa sous-classe")
    void profil() {
        Utilisateur u = new ChefEquipe("Trabelsi", "Karim", "ktrabelsi", "secret", "k@exemple.tn", "22000000");
        assertEquals("ChefEquipe", u.getProfil());
        assertTrue(u.isActif());
        u.desactiver();
        assertFalse(u.isActif());
    }

    @Test
    @DisplayName("Inscription : CIN à 8 chiffres obligatoire")
    void cin() {
        assertThrows(RegleMetierException.class, () -> new DemandeInscription("Ben Salah", "Mohamed", "1234",
                "21000000", "m@exemple.tn", "Sfax", 2, "Agareb", LocalDate.of(2026, 12, 9)));
    }

    @Test
    @DisplayName("Inscription : une demande acceptée ne peut plus être refusée")
    void decisionUnique() {
        DemandeInscription d = new DemandeInscription("Ben Salah", "Mohamed", "12345678",
                "21000000", "m@exemple.tn", "Sfax", 2, "Agareb", LocalDate.of(2026, 12, 9));
        d.accepter(10L, LocalDateTime.of(2026, 12, 10, 9, 0));
        assertEquals(StatutDemande.ACCEPTEE, d.getStatut());
        assertThrows(TransitionInterditeException.class, () -> d.refuser("Erreur", LocalDateTime.now()));
    }
}
