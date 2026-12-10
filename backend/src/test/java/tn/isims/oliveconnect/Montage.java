package tn.isims.oliveconnect;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.isims.oliveconnect.collectes.depot.DepotDemandesModificationBaseX;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltesBaseX;
import tn.isims.oliveconnect.collectes.depot.DepotSuivisTourneeBaseX;
import tn.isims.oliveconnect.collectes.depot.DepotTourneesBaseX;
import tn.isims.oliveconnect.collectes.service.GestionnaireDemandes;
import tn.isims.oliveconnect.collectes.service.GestionnaireRecoltes;
import tn.isims.oliveconnect.collectes.service.GestionnaireSuivi;
import tn.isims.oliveconnect.comptes.depot.DepotDemandesInscriptionBaseX;
import tn.isims.oliveconnect.comptes.depot.DepotJournalComptesBaseX;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateursBaseX;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.commun.Identifiable;
import tn.isims.oliveconnect.comptes.service.GestionnaireComptes;
import tn.isims.oliveconnect.echangesxml.meteo.SimulateurMeteo;
import tn.isims.oliveconnect.echangesxml.pressoir.SimulateurPressoir;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireInteroperabilite;
import tn.isims.oliveconnect.echangesxml.service.ServiceXml;
import tn.isims.oliveconnect.performances.service.GestionnaireIndicateurs;
import tn.isims.oliveconnect.notifications.depot.DepotNotificationsBaseX;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.performances.depot.DepotParametresBaseX;
import tn.isims.oliveconnect.performances.modele.Parametres;
import tn.isims.oliveconnect.performances.service.GestionnaireParametres;
import tn.isims.oliveconnect.pressoirs.depot.DepotPressoirsBaseX;
import tn.isims.oliveconnect.pressoirs.depot.DepotReceptionsBaseX;
import tn.isims.oliveconnect.pressoirs.service.GestionnairePressoirs;
import tn.isims.oliveconnect.pressoirs.service.GestionnaireReceptions;
import tn.isims.oliveconnect.ressources.depot.DepotAffectationsBaseX;
import tn.isims.oliveconnect.ressources.depot.DepotDisponibilitesBaseX;
import tn.isims.oliveconnect.ressources.depot.DepotRessourcesBaseX;
import tn.isims.oliveconnect.ressources.service.GestionnaireAffectations;
import tn.isims.oliveconnect.ressources.service.GestionnaireMateriels;
import tn.isims.oliveconnect.ressources.service.GestionnaireOuvriers;
import tn.isims.oliveconnect.signalements.depot.DepotSignalementsBaseX;
import tn.isims.oliveconnect.signalements.depot.DepotSuivisSignalementBaseX;
import tn.isims.oliveconnect.signalements.service.GestionnaireSignalements;
import tn.isims.oliveconnect.vergers.depot.DepotVergersBaseX;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;
import tn.isims.oliveconnect.vergers.service.GestionnaireVergers;

/**
 * Montage de test : tous les dépôts (vides, dans une base BaseX en mémoire) et tous les services, assemblés à la main,
 * avec une horloge figée au mercredi 09/12/2026 à 10 h (heure de Tunis).
 * C'est ce que Spring fait automatiquement dans l'application ; ici on le fait nous-mêmes, sans Spring.
 */
public class Montage {

    public static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 9);

    public final Clock horloge = Clock.fixed(
            ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, ZoneId.of("Africa/Tunis")).toInstant(), ZoneId.of("Africa/Tunis"));

    // Dépôts
    /** BCrypt « force 4 » : moins sûr mais beaucoup plus rapide, suffisant pour les tests. */
    public final PasswordEncoder chiffreur = new BCryptPasswordEncoder(4);
    /** Base BaseX temporaire, en mémoire : chaque montage a la sienne, vide (rien n'est écrit sur le disque). */
    public final BaseOliveConnect base = BaseOliveConnect.enMemoire();
    public final DepotUtilisateursBaseX utilisateurs = new DepotUtilisateursBaseX(base);
    public final DepotVergersBaseX vergers = new DepotVergersBaseX(base);
    public final DepotRecoltesBaseX recoltes = new DepotRecoltesBaseX(base);
    public final DepotTourneesBaseX tournees = new DepotTourneesBaseX(base);
    public final DepotSuivisTourneeBaseX suivisTournee = new DepotSuivisTourneeBaseX(base);
    public final DepotDemandesModificationBaseX demandesModification = new DepotDemandesModificationBaseX(base);
    public final DepotRessourcesBaseX ressources = new DepotRessourcesBaseX(base);
    public final DepotAffectationsBaseX affectations = new DepotAffectationsBaseX(base);
    public final DepotDisponibilitesBaseX disponibilites = new DepotDisponibilitesBaseX(base);
    public final DepotPressoirsBaseX pressoirs = new DepotPressoirsBaseX(base);
    public final DepotNotificationsBaseX depotNotifications = new DepotNotificationsBaseX(base);
    public final DepotParametresBaseX parametres = new DepotParametresBaseX(base);
    public final DepotDemandesInscriptionBaseX demandesInscription = new DepotDemandesInscriptionBaseX(base);
    public final DepotJournalComptesBaseX journal = new DepotJournalComptesBaseX(base);
    public final DepotReceptionsBaseX receptions = new DepotReceptionsBaseX(base);
    public final DepotSignalementsBaseX signalements = new DepotSignalementsBaseX(base);
    public final DepotSuivisSignalementBaseX suivisSignalement = new DepotSuivisSignalementBaseX(base);

    // Services (classes de contrôle)
    public final GestionnaireNotifications notifications;
    public final GestionnaireVergers gVergers;
    public final GestionnaireRecoltes gRecoltes;
    public final GestionnaireAffectations gAffectations;
    public final GestionnairePressoirs gPressoirs;
    public final GestionnaireDemandes gDemandes;
    public final GestionnaireSuivi gSuivi;
    public final GestionnaireComptes gComptes;
    public final GestionnaireParametres gParametres;
    public final GestionnaireOuvriers gOuvriers;
    public final GestionnaireMateriels gMateriels;
    public final GestionnaireReceptions gReceptions;
    public final GestionnaireSignalements gSignalements;
    // Étape 9 : interopérabilité simulée
    public final ServiceXml xml = new ServiceXml();
    public final SimulateurMeteo station;
    public final SimulateurPressoir systemePressoir;
    public final GestionnaireIndicateurs gIndicateurs;
    public final GestionnaireInteroperabilite gInteroperabilite;

    public Montage() {
        Parametres p = new Parametres(NiveauMat.EN_MATURATION, 5, List.of("Chemlali", "Chetoui"));
        p.setId(1L);
        parametres.enregistrer(p);

        notifications = new GestionnaireNotifications(depotNotifications, utilisateurs, horloge);
        gVergers = new GestionnaireVergers(vergers, recoltes, horloge);
        gRecoltes = new GestionnaireRecoltes(recoltes, tournees, demandesModification, gVergers, notifications, horloge);
        gComptes = new GestionnaireComptes(utilisateurs, demandesInscription, journal, pressoirs, notifications, horloge, chiffreur);
        gParametres = new GestionnaireParametres(parametres, gComptes);
        gAffectations = new GestionnaireAffectations(ressources, affectations, disponibilites, notifications, horloge);
        gOuvriers = new GestionnaireOuvriers(ressources, gAffectations, horloge);
        gMateriels = new GestionnaireMateriels(ressources, gAffectations, horloge);
        gPressoirs = new GestionnairePressoirs(pressoirs, tournees, utilisateurs, gComptes);
        station = new SimulateurMeteo(vergers, xml, horloge);
        systemePressoir = new SimulateurPressoir(xml, horloge);
        gIndicateurs = new GestionnaireIndicateurs(recoltes, tournees, vergers, receptions, ressources);
        gInteroperabilite = new GestionnaireInteroperabilite(station, systemePressoir, xml, base, vergers, gPressoirs,
                gIndicateurs, gComptes, horloge);
        gInteroperabilite.recevoirMeteo(station.emettre(), null);   // premier bulletin : les prévisions du 09/12 au 23/12
        gDemandes = new GestionnaireDemandes(recoltes, tournees, demandesModification, gRecoltes, gVergers,
                notifications, suivisTournee, utilisateurs, parametres, gAffectations, gPressoirs,
                gInteroperabilite, horloge);
        gSuivi = new GestionnaireSuivi(tournees, suivisTournee, recoltes, vergers, utilisateurs, gAffectations,
                notifications, horloge);
        gReceptions = new GestionnaireReceptions(receptions, tournees, utilisateurs, gPressoirs, gAffectations, gSuivi,
                notifications, horloge);
        gSignalements = new GestionnaireSignalements(signalements, suivisSignalement, recoltes, utilisateurs, gVergers,
                notifications, horloge);
    }

    /**
     * Relit un objet dans la base (étape 8). Un objet Java gardé dans un test est une COPIE :
     * après un appel de service, c'est la version rangée dans BaseX qui compte.
     */
    public static <T extends Identifiable> T relire(Depot<T> depot, Long id) {
        return depot.trouverParId(id).orElseThrow();
    }

    /** Ajoute un compte avec un identifiant choisi. */
    public <U extends Utilisateur> U compte(Long id, U u) {
        u.setId(id);
        utilisateurs.enregistrer(u);
        return u;
    }
}
