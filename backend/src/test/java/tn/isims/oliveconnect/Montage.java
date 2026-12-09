package tn.isims.oliveconnect;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.isims.oliveconnect.collectes.depot.DepotDemandesModificationMemoire;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltesMemoire;
import tn.isims.oliveconnect.collectes.depot.DepotSuivisTourneeMemoire;
import tn.isims.oliveconnect.collectes.depot.DepotTourneesMemoire;
import tn.isims.oliveconnect.collectes.service.GestionnaireDemandes;
import tn.isims.oliveconnect.collectes.service.GestionnaireRecoltes;
import tn.isims.oliveconnect.collectes.service.GestionnaireSuivi;
import tn.isims.oliveconnect.comptes.depot.DepotDemandesInscriptionMemoire;
import tn.isims.oliveconnect.comptes.depot.DepotJournalComptesMemoire;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateursMemoire;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.comptes.service.GestionnaireComptes;
import tn.isims.oliveconnect.echangesxml.meteo.SimulateurMeteo;
import tn.isims.oliveconnect.notifications.depot.DepotNotificationsMemoire;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.performances.depot.DepotParametresMemoire;
import tn.isims.oliveconnect.performances.modele.Parametres;
import tn.isims.oliveconnect.performances.service.GestionnaireParametres;
import tn.isims.oliveconnect.pressoirs.depot.DepotPressoirsMemoire;
import tn.isims.oliveconnect.pressoirs.depot.DepotReceptionsMemoire;
import tn.isims.oliveconnect.pressoirs.service.GestionnairePressoirs;
import tn.isims.oliveconnect.pressoirs.service.GestionnaireReceptions;
import tn.isims.oliveconnect.ressources.depot.DepotAffectationsMemoire;
import tn.isims.oliveconnect.ressources.depot.DepotDisponibilitesMemoire;
import tn.isims.oliveconnect.ressources.depot.DepotRessourcesMemoire;
import tn.isims.oliveconnect.ressources.service.GestionnaireAffectations;
import tn.isims.oliveconnect.ressources.service.GestionnaireMateriels;
import tn.isims.oliveconnect.ressources.service.GestionnaireOuvriers;
import tn.isims.oliveconnect.signalements.depot.DepotSignalementsMemoire;
import tn.isims.oliveconnect.signalements.depot.DepotSuivisSignalementMemoire;
import tn.isims.oliveconnect.signalements.service.GestionnaireSignalements;
import tn.isims.oliveconnect.vergers.depot.DepotVergersMemoire;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;
import tn.isims.oliveconnect.vergers.service.GestionnaireVergers;

/**
 * Montage de test : tous les dépôts (vides, en mémoire) et tous les services, assemblés à la main,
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
    public final DepotUtilisateursMemoire utilisateurs = new DepotUtilisateursMemoire();
    public final DepotVergersMemoire vergers = new DepotVergersMemoire();
    public final DepotRecoltesMemoire recoltes = new DepotRecoltesMemoire();
    public final DepotTourneesMemoire tournees = new DepotTourneesMemoire();
    public final DepotSuivisTourneeMemoire suivisTournee = new DepotSuivisTourneeMemoire();
    public final DepotDemandesModificationMemoire demandesModification = new DepotDemandesModificationMemoire();
    public final DepotRessourcesMemoire ressources = new DepotRessourcesMemoire();
    public final DepotAffectationsMemoire affectations = new DepotAffectationsMemoire();
    public final DepotDisponibilitesMemoire disponibilites = new DepotDisponibilitesMemoire();
    public final DepotPressoirsMemoire pressoirs = new DepotPressoirsMemoire();
    public final DepotNotificationsMemoire depotNotifications = new DepotNotificationsMemoire();
    public final DepotParametresMemoire parametres = new DepotParametresMemoire();
    public final DepotDemandesInscriptionMemoire demandesInscription = new DepotDemandesInscriptionMemoire();
    public final DepotJournalComptesMemoire journal = new DepotJournalComptesMemoire();
    public final DepotReceptionsMemoire receptions = new DepotReceptionsMemoire();
    public final DepotSignalementsMemoire signalements = new DepotSignalementsMemoire();
    public final DepotSuivisSignalementMemoire suivisSignalement = new DepotSuivisSignalementMemoire();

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
        gDemandes = new GestionnaireDemandes(recoltes, tournees, demandesModification, gRecoltes, gVergers,
                notifications, suivisTournee, utilisateurs, parametres, gAffectations, gPressoirs,
                new SimulateurMeteo(), horloge);
        gSuivi = new GestionnaireSuivi(tournees, suivisTournee, recoltes, vergers, utilisateurs, gAffectations,
                notifications, horloge);
        gReceptions = new GestionnaireReceptions(receptions, tournees, utilisateurs, gPressoirs, gAffectations, gSuivi,
                notifications, horloge);
        gSignalements = new GestionnaireSignalements(signalements, suivisSignalement, recoltes, utilisateurs, gVergers,
                notifications, horloge);
    }

    /** Ajoute un compte avec un identifiant choisi. */
    public <U extends Utilisateur> U compte(Long id, U u) {
        u.setId(id);
        utilisateurs.enregistrer(u);
        return u;
    }
}
