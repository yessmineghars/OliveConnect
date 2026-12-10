package tn.isims.oliveconnect.commun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateursBaseX;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ChefEquipe;
import tn.isims.oliveconnect.ressources.depot.DepotRessourcesBaseX;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.Tracteur;
import tn.isims.oliveconnect.vergers.depot.DepotVergersBaseX;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Étape 8 : tests de la base XML native BaseX (dépôts DepotXBaseX).
 * Sans Spring : chaque test crée sa propre base (en mémoire, ou dans un dossier temporaire).
 */
class BaseXTest {

    private static Verger verger(String nom, Long agriculteurId) {
        return new Verger(nom, "Agareb", 4.5, 450, "Chemlali", 34.74, 10.52, agriculteurId);
    }

    @Test
    @DisplayName("Aller-retour : un verger enregistré est relu à l'identique (numéro donné automatiquement)")
    void allerRetour() {
        DepotVergersBaseX vergers = new DepotVergersBaseX(BaseOliveConnect.enMemoire());
        Verger v = verger("Verger Agareb 1", 1L);
        v.setNiveauMaturite(NiveauMat.MATURE);
        vergers.enregistrer(v);
        assertEquals(1L, v.getId());

        Verger relu = vergers.trouverParId(1L).orElseThrow();
        assertNotSame(v, relu);                                  // une copie relue dans la base…
        assertEquals("Verger Agareb 1", relu.getNom());         // … avec les mêmes valeurs
        assertEquals(NiveauMat.MATURE, relu.getNiveauMaturite());
        assertEquals(1L, relu.getAgriculteurId());
        assertTrue(vergers.trouverParId(99L).isEmpty());
    }

    @Test
    @DisplayName("Mise à jour et suppression : db:put remplace le document, db:delete l'enlève")
    void miseAJourEtSuppression() {
        DepotVergersBaseX vergers = new DepotVergersBaseX(BaseOliveConnect.enMemoire());
        Verger v = vergers.enregistrer(verger("Ancien nom", 1L));
        v.setNom("Nouveau nom");
        vergers.enregistrer(v);
        assertEquals(1, vergers.lister().size());               // pas de doublon
        assertEquals("Nouveau nom", vergers.trouverParId(v.getId()).orElseThrow().getNom());

        vergers.supprimer(v.getId());
        assertTrue(vergers.lister().isEmpty());
    }

    @Test
    @DisplayName("Héritage : un tracteur et un ouvrier sont relus avec leur vraie classe")
    void heritage() {
        DepotRessourcesBaseX ressources = new DepotRessourcesBaseX(BaseOliveConnect.enMemoire());
        ressources.enregistrer(new Ouvrier("Ali Chaabane", "Cueilleur", "50111222"));
        ressources.enregistrer(new Tracteur("Tracteur T1", 101, "New Holland"));

        Ressource r = ressources.trouverParId(2L).orElseThrow();
        assertInstanceOf(Tracteur.class, r);
        assertEquals("New Holland", ((Tracteur) r).getModele());
        assertEquals(1, ressources.listerOuvriers().size());     // XQuery : self::oc:ouvrier
        assertEquals(1, ressources.listerMateriels().size());
    }

    @Test
    @DisplayName("Persistance : les données sont toujours là après fermeture et réouverture de la base")
    void persistance(@TempDir Path dossier) {
        BaseOliveConnect base = new BaseOliveConnect(dossier.toString(), false);
        new DepotVergersBaseX(base).enregistrer(verger("Verger gardé", 1L));
        base.fermer();                                           // comme un arrêt du serveur

        BaseOliveConnect rouverte = new BaseOliveConnect(dossier.toString(), false);
        DepotVergersBaseX vergers = new DepotVergersBaseX(rouverte);
        assertEquals("Verger gardé", vergers.trouverParId(1L).orElseThrow().getNom());
        assertEquals(2L, vergers.enregistrer(verger("Verger suivant", 1L)).getId());   // la numérotation continue
        rouverte.fermer();
    }

    @Test
    @DisplayName("Recherches XQuery : par référence (@agriculteurRef), par login sans tenir compte des majuscules, par profil")
    void recherchesXQuery() {
        BaseOliveConnect base = BaseOliveConnect.enMemoire();
        DepotVergersBaseX vergers = new DepotVergersBaseX(base);
        vergers.enregistrer(verger("A", 1L));
        vergers.enregistrer(verger("B", 2L));
        vergers.enregistrer(verger("C", 1L));
        assertThat(vergers.rechercherParAgriculteur(1L)).extracting(Verger::getNom).containsExactly("A", "C");

        DepotUtilisateursBaseX utilisateurs = new DepotUtilisateursBaseX(base);
        utilisateurs.enregistrer(new Agriculteur("Trabelsi", "Mohamed", "agri1", "empreinte", "m@exemple.tn", "1"));
        utilisateurs.enregistrer(new ChefEquipe("Jemli", "Hedi", "chef", "empreinte", "h@exemple.tn", "1"));
        assertEquals("Trabelsi", utilisateurs.trouverParLogin("AGRI1").orElseThrow().getNom());
        assertEquals("empreinte", utilisateurs.trouverParLogin("agri1").orElseThrow().getMotDePasse());   // empreinte BCrypt gardée
        assertEquals(1, utilisateurs.rechercherParProfil("ChefEquipe").size());
    }

    @Test
    @DisplayName("Sécurité : une valeur piégée reste une simple valeur (variable XQuery, pas d'injection)")
    void pasDInjection() {
        DepotUtilisateursBaseX utilisateurs = new DepotUtilisateursBaseX(BaseOliveConnect.enMemoire());
        utilisateurs.enregistrer(new Agriculteur("Trabelsi", "Mohamed", "agri1", "x", "m@exemple.tn", "1"));
        assertTrue(utilisateurs.trouverParLogin("' or '1'='1").isEmpty());
        assertTrue(utilisateurs.trouverParLogin("agri1\"] or true() or [\"").isEmpty());
    }

    @Test
    @DisplayName("Le XML rangé dans la base est celui des échanges (même espace de noms, mêmes attributs …Ref)")
    void xmlRange() {
        BaseOliveConnect base = BaseOliveConnect.enMemoire();
        new DepotVergersBaseX(base).enregistrer(verger("Verger Agareb 1", 2L));
        String xml = base.executer("db:get('oliveconnect', 'vergers/1.xml')");
        assertThat(xml).startsWith("<verger xmlns=\"http://www.isims.tn/oliveconnect\" id=\"1\" agriculteurRef=\"2\">")
                .contains("<nom>Verger Agareb 1</nom>");
    }
}
