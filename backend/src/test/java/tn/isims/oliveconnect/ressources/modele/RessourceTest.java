package tn.isims.oliveconnect.ressources.modele;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.TransitionInterditeException;

/**
 * Tests des cycles de vie Ouvrier (fig. 3.14), Matériel (fig. 3.15) et Affectation (fig. 3.13).
 * Ils montrent le polymorphisme : le même setStatut suit un diagramme différent selon la sous-classe.
 */
class RessourceTest {

    @Test
    @DisplayName("Ouvrier : Disponible → Affecté → Indisponible → Disponible")
    void cycleOuvrier() {
        Ouvrier o = new Ouvrier("Ali Chaabane", "Cueilleur", "20000000");
        assertEquals(StatutRessource.DISPONIBLE, o.getStatut());
        o.affecter();
        o.declarerIndisponibilite();
        o.finIndisponibilite();
        assertEquals(StatutRessource.DISPONIBLE, o.getStatut());
    }

    @Test
    @DisplayName("Ouvrier : jamais « En maintenance » (transition réservée au matériel)")
    void ouvrierPasEnMaintenance() {
        Ouvrier o = new Ouvrier("Ali Chaabane", "Cueilleur", "20000000");
        assertThrows(TransitionInterditeException.class, () -> o.setStatut(StatutRessource.EN_MAINTENANCE));
    }

    @Test
    @DisplayName("Matériel : panne → maintenance → hors service, puis supprimable")
    void cycleMateriel() {
        Tracteur t = new Tracteur("Tracteur T1", 101, "New Holland");
        assertFalse(t.estSupprimable());
        t.affecter();
        t.signalerPanne();
        t.declarerIrreparable();
        assertTrue(t.estSupprimable());
        assertThrows(TransitionInterditeException.class, t::finMaintenance);   // Hors service = état final
    }

    @Test
    @DisplayName("Matériel : Disponible → Hors service directement est interdit")
    void horsServiceDirectInterdit() {
        Benne b = new Benne("Benne B1", 201, 1000);
        assertThrows(TransitionInterditeException.class, b::declarerIrreparable);
        assertThrows(TransitionInterditeException.class, () -> b.setStatut(StatutRessource.INDISPONIBLE));
    }

    @Test
    @DisplayName("Stock : une sortie ne peut pas rendre la quantité négative")
    void stock() {
        Materiel filets = new Materiel("Filets", 301, "Filet", 10);
        filets.mouvementStock(-4);
        assertEquals(6, filets.getQuantite());
        assertThrows(RegleMetierException.class, () -> filets.mouvementStock(-7));
    }

    @Test
    @DisplayName("Benne : capacité positive obligatoire")
    void capaciteBenne() {
        assertThrows(RegleMetierException.class, () -> new Benne("Benne B9", 209, 0));
    }

    @Test
    @DisplayName("Affectation : Planifiée → En cours → Terminée ; plus d'annulation après la fin")
    void cycleAffectation() {
        Affectation a = new Affectation(1L, 7L, LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15));
        assertTrue(a.estActive());
        a.demarrer();
        a.terminer();
        assertFalse(a.estActive());
        assertThrows(TransitionInterditeException.class, a::annuler);
    }

    @Test
    @DisplayName("Indisponibilité : la fin doit être après le début ; couvre() teste un jour")
    void disponibilite() {
        assertThrows(RegleMetierException.class, () -> new Disponibilite(1L,
                LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 18), "Panne"));
        Disponibilite d = new Disponibilite(1L, LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 20), "Panne");
        assertTrue(d.couvre(LocalDate.of(2026, 12, 19)));
        assertFalse(d.couvre(LocalDate.of(2026, 12, 21)));
    }
}
