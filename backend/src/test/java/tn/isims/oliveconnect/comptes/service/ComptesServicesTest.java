package tn.isims.oliveconnect.comptes.service;

import static org.junit.jupiter.api.Assertions.*;
import static tn.isims.oliveconnect.Montage.relire;

import tn.isims.oliveconnect.commun.StatutDemande;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.Montage;
import tn.isims.oliveconnect.commun.ConflitException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ChefEquipe;
import tn.isims.oliveconnect.comptes.modele.DemandeInscription;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.pressoirs.service.DonneesPressoir;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;

/** Tests de GestionnaireComptes (fiches 2.4.1 et 2.4.16), des pressoirs et des paramètres (administrateur). */
class ComptesServicesTest {

    private static final Long ADMIN = 7L;
    private Montage m;

    @BeforeEach
    void preparer() {
        m = new Montage();
        m.compte(ADMIN, new Administrateur("Gharbi", "Amel", "admin", "x", "a.gharbi@exemple.tn", "92789012"));
        m.compte(1L, new Agriculteur("Trabelsi", "Mohamed", "agri1", "x", "m.trabelsi@exemple.tn", "98123456"));
    }

    private DonneesCompte compte(String login, String email, String profil) {
        return new DonneesCompte("Hedi", "Jemli", login, email, "95456789", profil, null, "olive2026");
    }

    @Test
    @DisplayName("Créer : login et e-mail uniques (E1), mot de passe fort ; le journal garde la trace")
    void creer() {
        assertThrows(RegleMetierException.class, () -> m.gComptes.creerCompte(ADMIN, compte("agri1", "x@exemple.tn", "ChefEquipe")));
        assertThrows(RegleMetierException.class, () -> m.gComptes.creerCompte(ADMIN, compte("chef", "m.trabelsi@exemple.tn", "ChefEquipe")));
        assertThrows(RegleMetierException.class, () -> m.gComptes.creerCompte(ADMIN,
                new DonneesCompte("Hedi", "Jemli", "chef", "h@exemple.tn", "95456789", "ChefEquipe", null, "court")));
        Utilisateur u = m.gComptes.creerCompte(ADMIN, compte("chef", "h@exemple.tn", "ChefEquipe"));
        assertInstanceOf(ChefEquipe.class, u);
        assertEquals(1, m.gComptes.journal().size());
    }

    @Test
    @DisplayName("Changer de profil = nouvel objet de la bonne sous-classe, même identifiant")
    void changerProfil() {
        Utilisateur u = m.gComptes.creerCompte(ADMIN, compte("chef", "h@exemple.tn", "ChefEquipe"));
        Utilisateur modifie = m.gComptes.modifierCompte(ADMIN, u.getId(), compte("chef", "h@exemple.tn", "ResponsableLogistique"));
        assertEquals("ResponsableLogistique", modifie.getProfil());
        assertEquals(u.getId(), modifie.getId());
        assertTrue(m.chiffreur.matches("olive2026", modifie.getMotDePasse()));   // mot de passe conservé (empreinte)
    }

    @Test
    @DisplayName("E2 : le dernier administrateur actif ne peut être ni désactivé ni changé de profil")
    void dernierAdmin() {
        assertThrows(RegleMetierException.class, () -> m.gComptes.basculerActif(ADMIN, ADMIN));
        assertThrows(RegleMetierException.class, () -> m.gComptes.modifierCompte(ADMIN, ADMIN,
                new DonneesCompte("Amel", "Gharbi", "admin", "a.gharbi@exemple.tn", "92789012", "ChefEquipe", null, null)));
        m.gComptes.basculerActif(ADMIN, 1L);                      // un agriculteur : possible
        assertFalse(m.gComptes.consulter(1L).isActif());
    }

    @Test
    @DisplayName("Inscription : dépôt (admins prévenus), validation → compte Agriculteur « m.trabelsi2 » avec le mot de passe choisi")
    void inscription() {
        m.compte(2L, new Agriculteur("Trabelsi", "Moez", "m.trabelsi", "x", "moez@exemple.tn", "98000000"));
        DemandeInscription d = m.gComptes.deposerInscription(new DonneesInscription("Trabelsi", "Mounir", "12345678",
                "98111222", "mounir@exemple.tn", "Route de Tunis, Sfax", 2, "Agareb", "MonOlive2026"));
        assertEquals(1, m.notifications.nombreNonLues(ADMIN));
        CompteCree cree = m.gComptes.validerInscription(ADMIN, d.getId());
        assertEquals("m.trabelsi2", cree.login());                // « m.trabelsi » est déjà pris
        assertInstanceOf(Agriculteur.class, cree.compte());
        assertNotEquals("MonOlive2026", cree.compte().getMotDePasse());                // jamais stocké en clair
        assertTrue(m.chiffreur.matches("MonOlive2026", cree.compte().getMotDePasse())); // mais c'est bien celui choisi
        assertNull(relire(m.demandesInscription, d.getId()).getMotDePasse());   // effacé de la demande
        assertThrows(RegleMetierException.class, () -> m.gComptes.validerInscription(ADMIN, d.getId()));
    }

    @Test
    @DisplayName("Inscription A1 : demande déjà en attente → conflit avec son numéro ; E2 : e-mail ou CIN déjà liés à un compte")
    void inscriptionEnDouble() {
        m.compte(2L, new Agriculteur("Trabelsi", "Moez", "m.trabelsi", "x", "moez@exemple.tn", "98000000"));
        DonneesInscription mounir = new DonneesInscription("Trabelsi", "Mounir", "12345678", "98111222",
                "mounir@exemple.tn", "Route de Tunis, Sfax", 2, "Agareb", "MonOlive2026");
        DemandeInscription d = m.gComptes.deposerInscription(mounir);

        // A1 : la même personne redépose → on lui indique sa demande en attente
        ConflitException enAttente = assertThrows(ConflitException.class, () -> m.gComptes.deposerInscription(mounir));
        assertEquals(d.getId(), enAttente.getIdExistant());
        assertTrue(enAttente.getMessage().contains("09/12/2026"));

        // E2 : e-mail déjà utilisé par un compte
        assertThrows(ConflitException.class, () -> m.gComptes.deposerInscription(new DonneesInscription("Trabelsi", "Moez",
                "87654321", "98000000", "moez@exemple.tn", "Route de Tunis, Sfax", 1, "Agareb", "MonOlive2026")));

        // E2 : CIN d'une demande acceptée (donc d'un compte)
        m.gComptes.validerInscription(ADMIN, d.getId());
        assertThrows(ConflitException.class, () -> m.gComptes.deposerInscription(new DonneesInscription("Trabelsi", "Mounir",
                "12345678", "98111222", "autre@exemple.tn", "Route de Tunis, Sfax", 2, "Agareb", "MonOlive2026")));
    }

    @Test
    @DisplayName("Login sans accents : « Élodie Ben Salah » → « e.bensalah »")
    void loginSansAccents() {
        assertEquals("e.bensalah", m.gComptes.genererLogin("Élodie", "Ben Salah"));
    }

    @Test
    @DisplayName("Pressoir : suppression refusée s'il a un responsable actif ; paramètres et variétés journalisés")
    void referentiels() {
        Pressoir p = m.gPressoirs.ajouter(ADMIN, new DonneesPressoir("Pressoir Est", "Sfax", 10000));
        m.gComptes.creerCompte(ADMIN, new DonneesCompte("Nabil", "Ellouze", "pressoir", "n@exemple.tn", "93678901",
                "ResponsablePressoir", p.getId(), "olive2026"));
        assertThrows(RegleMetierException.class, () -> m.gPressoirs.supprimer(ADMIN, p.getId()));

        m.gParametres.modifierSeuils(ADMIN, NiveauMat.MATURE, 3);
        assertThrows(RegleMetierException.class, () -> m.gParametres.ajouterVariete(ADMIN, "chemlali"));
        m.gParametres.ajouterVariete(ADMIN, "Zarrazi");
        assertTrue(m.gParametres.lire().getVarietes().contains("Zarrazi"));
        assertEquals(4, m.gComptes.journal().size());
    }

    // ------------------------------------------------------------ étape 10 : scénarios des fiches 2.4.x encore sans test

    private static DonneesInscription inscription(String email, String motDePasse) {
        return new DonneesInscription("Trabelsi", "Mounir", "12345678", "98111222", email, "Route de Tunis, Sfax",
                2, "Agareb", motDePasse);
    }

    @Test
    @DisplayName("2.4.1 E1 : e-mail mal formé ou mot de passe trop faible → refusé avec un message explicite")
    void inscriptionInvalide() {
        assertEquals("Adresse e-mail invalide.", assertThrows(RegleMetierException.class,
                () -> m.gComptes.deposerInscription(inscription("mounir@", "MonOlive2026"))).getMessage());
        assertTrue(assertThrows(RegleMetierException.class,
                () -> m.gComptes.deposerInscription(inscription("mounir@exemple.tn", "olive"))).getMessage()
                .startsWith("Mot de passe trop faible"));
        assertTrue(m.demandesInscription.lister().isEmpty());        // rien n'est enregistré
    }

    @Test
    @DisplayName("2.4.16 A3 : refus d'une inscription → motif obligatoire, demande « Refusée », journal")
    void refusInscription() {
        DemandeInscription d = m.gComptes.deposerInscription(inscription("mounir@exemple.tn", "MonOlive2026"));
        assertThrows(RegleMetierException.class, () -> m.gComptes.refuserInscription(ADMIN, d.getId(), " "));
        m.gComptes.refuserInscription(ADMIN, d.getId(), "Vergers hors de la zone de la coopérative");
        DemandeInscription relue = relire(m.demandesInscription, d.getId());
        assertEquals(StatutDemande.REFUSEE, relue.getStatut());
        assertEquals("Vergers hors de la zone de la coopérative", relue.getMotifRefus());
        assertTrue(m.gComptes.journal().stream().anyMatch(j -> j.getOperation().equals("Refus d'une inscription")));
    }
}
