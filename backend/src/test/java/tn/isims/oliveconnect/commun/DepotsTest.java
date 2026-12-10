package tn.isims.oliveconnect.commun;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltes;
import tn.isims.oliveconnect.collectes.depot.DepotSuivisTournee;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.performances.depot.DepotParametres;
import tn.isims.oliveconnect.ressources.depot.DepotRessources;
import tn.isims.oliveconnect.vergers.depot.DepotVergers;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Tests des dépôts (BaseX depuis l'étape 8) et des données de démonstration.
 * @SpringBootTest démarre l'application : Spring crée les dépôts et charge les données.
 */
@SpringBootTest(properties = "oliveconnect.base.en-memoire=true")   // base BaseX temporaire (étape 8)
class DepotsTest {

    @Autowired private DepotUtilisateurs utilisateurs;
    @Autowired private DepotVergers vergers;
    @Autowired private DepotRecoltes recoltes;
    @Autowired private DepotSuivisTournee suivisTournee;
    @Autowired private DepotRessources ressources;
    @Autowired private DepotParametres parametres;

    @Test
    @DisplayName("Les données de démonstration sont chargées (mêmes nombres que le front)")
    void donneesChargees() {
        assertEquals(7, utilisateurs.lister().size());
        assertEquals(14, vergers.lister().size());
        assertEquals(7, recoltes.lister().size());
        assertEquals(14, ressources.lister().size());
        assertEquals(5, parametres.lire().getPluieMaxMm());
    }

    @Test
    @DisplayName("Recherches : par login, par statut, par agriculteur, historique, ouvriers")
    void recherches() {
        assertEquals("ResponsableCollecte", utilisateurs.trouverParLogin("collecte").orElseThrow().getProfil());
        assertTrue(utilisateurs.trouverParLogin("inconnu").isEmpty());
        assertEquals(2, recoltes.rechercherParStatut(StatutRecolte.EN_ATTENTE).size());
        assertEquals(5, vergers.rechercherParAgriculteur(1L).size());
        assertEquals(2, suivisTournee.consulterHistorique(2L).size());
        assertEquals(5, ressources.listerOuvriers().size());
        assertEquals(9, ressources.listerMateriels().size());
    }

    @Test
    @DisplayName("Un nouvel objet reçoit l'identifiant suivant ; supprimer l'enlève")
    void identifiantSuivant() {
        Verger v = new Verger("Verger test", "Sfax", 1, 10, "Chemlali", 34.7, 10.7, 1L);
        vergers.enregistrer(v);
        assertEquals(15L, v.getId());                     // après les 14 vergers de démonstration
        assertTrue(vergers.trouverParId(15L).isPresent());
        vergers.supprimer(15L);
        assertTrue(vergers.trouverParId(15L).isEmpty());
    }
}
