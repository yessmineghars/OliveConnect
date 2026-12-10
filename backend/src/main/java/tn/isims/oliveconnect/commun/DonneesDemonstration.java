package tn.isims.oliveconnect.commun;

import static java.time.LocalDate.parse;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltes;
import tn.isims.oliveconnect.collectes.depot.DepotSuivisTournee;
import tn.isims.oliveconnect.collectes.depot.DepotTournees;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.SuiviTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.collectes.modele.TypeRecolte;
import tn.isims.oliveconnect.comptes.depot.DepotDemandesInscription;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ChefEquipe;
import tn.isims.oliveconnect.comptes.modele.DemandeInscription;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.comptes.modele.ResponsableLogistique;
import tn.isims.oliveconnect.comptes.modele.ResponsablePressoir;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.notifications.depot.DepotNotifications;
import tn.isims.oliveconnect.notifications.modele.Notification;
import tn.isims.oliveconnect.performances.depot.DepotParametres;
import tn.isims.oliveconnect.performances.modele.Parametres;
import tn.isims.oliveconnect.pressoirs.depot.DepotPressoirs;
import tn.isims.oliveconnect.pressoirs.depot.DepotReceptions;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;
import tn.isims.oliveconnect.ressources.depot.DepotAffectations;
import tn.isims.oliveconnect.ressources.depot.DepotDisponibilites;
import tn.isims.oliveconnect.ressources.depot.DepotRessources;
import tn.isims.oliveconnect.ressources.modele.Affectation;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Disponibilite;
import tn.isims.oliveconnect.ressources.modele.Materiel;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.StatutAffectation;
import tn.isims.oliveconnect.ressources.modele.StatutRessource;
import tn.isims.oliveconnect.ressources.modele.Tracteur;
import tn.isims.oliveconnect.signalements.depot.DepotSignalements;
import tn.isims.oliveconnect.signalements.depot.DepotSuivisSignalement;
import tn.isims.oliveconnect.signalements.modele.Signalement;
import tn.isims.oliveconnect.signalements.modele.SuiviSignalement;
import tn.isims.oliveconnect.vergers.depot.DepotVergers;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;
import tn.isims.oliveconnect.vergers.modele.StatutVerger;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Données FICTIVES de démonstration, rangées dans les dépôts au démarrage du serveur.
 * Ce sont les mêmes que dans frontend/js/donnees-factices.js (mêmes identifiants),
 * pour que le front retrouve ses données à l'étape 5.
 * Les objets sont « relus » avec le constructeur vide et les accesseurs, comme le fera BaseX :
 * c'est pourquoi on peut leur donner directement un statut intermédiaire (ex. EN_COURS).
 */
@Component
@Order(1)   // avant le premier échange XML automatique (GestionnaireInteroperabilite, ordre 2)
public class DonneesDemonstration implements ApplicationRunner {

    /** Mot de passe commun aux comptes de démonstration (chiffré avec BCrypt à l'étape 4d). */
    public static final String MOT_DE_PASSE_DEMO = "olive2026";

    private final DepotUtilisateurs utilisateurs;
    private final DepotDemandesInscription demandesInscription;
    private final DepotVergers vergers;
    private final DepotPressoirs pressoirs;
    private final DepotRecoltes recoltes;
    private final DepotTournees tournees;
    private final DepotSuivisTournee suivisTournee;
    private final DepotRessources ressources;
    private final DepotAffectations affectations;
    private final DepotDisponibilites disponibilites;
    private final DepotReceptions receptions;
    private final DepotSignalements signalements;
    private final DepotSuivisSignalement suivisSignalement;
    private final DepotParametres parametres;
    private final DepotNotifications notifications;
    /** « olive2026 » chiffré une seule fois avec BCrypt (le calcul est volontairement lent). */
    private final String motDePasseDemoChiffre;

    /** Spring fournit automatiquement chaque dépôt (injection par le constructeur). */
    public DonneesDemonstration(DepotUtilisateurs utilisateurs, DepotDemandesInscription demandesInscription,
                                DepotVergers vergers, DepotPressoirs pressoirs, DepotRecoltes recoltes,
                                DepotTournees tournees, DepotSuivisTournee suivisTournee, DepotRessources ressources,
                                DepotAffectations affectations, DepotDisponibilites disponibilites,
                                DepotReceptions receptions, DepotSignalements signalements,
                                DepotSuivisSignalement suivisSignalement, DepotParametres parametres,
                                DepotNotifications notifications, PasswordEncoder chiffreur) {
        this.motDePasseDemoChiffre = chiffreur.encode(MOT_DE_PASSE_DEMO);
        this.utilisateurs = utilisateurs;
        this.demandesInscription = demandesInscription;
        this.vergers = vergers;
        this.pressoirs = pressoirs;
        this.recoltes = recoltes;
        this.tournees = tournees;
        this.suivisTournee = suivisTournee;
        this.ressources = ressources;
        this.affectations = affectations;
        this.disponibilites = disponibilites;
        this.receptions = receptions;
        this.signalements = signalements;
        this.suivisSignalement = suivisSignalement;
        this.parametres = parametres;
        this.notifications = notifications;
    }

    /** Appelée par Spring Boot une fois le serveur prêt. */
    @Override
    public void run(ApplicationArguments arguments) {
        if (!utilisateurs.lister().isEmpty()) {
            return;                       // déjà rempli : on ne double pas les données
        }
        chargerComptes();
        chargerVergersEtPressoirs();
        chargerCollectes();
        chargerRessources();
        chargerSignalementsEtNotifications();
    }

    // ---------------------------------------------------------------- comptes

    private void chargerComptes() {
        compte(1L, new Agriculteur("Trabelsi", "Mohamed", "agri1", MOT_DE_PASSE_DEMO, "m.trabelsi@exemple.tn", "98123456"));
        compte(2L, new Agriculteur("Ben Salah", "Fatma", "agri2", MOT_DE_PASSE_DEMO, "f.bensalah@exemple.tn", "97234567"));
        compte(3L, new ResponsableCollecte("Karray", "Sami", "collecte", MOT_DE_PASSE_DEMO, "s.karray@exemple.tn", "96345678"));
        compte(4L, new ChefEquipe("Jemli", "Hedi", "chef", MOT_DE_PASSE_DEMO, "h.jemli@exemple.tn", "95456789"));
        compte(5L, new ResponsableLogistique("Masmoudi", "Leila", "logistique", MOT_DE_PASSE_DEMO, "l.masmoudi@exemple.tn", "94567890"));
        compte(6L, new ResponsablePressoir("Ellouze", "Nabil", "pressoir", MOT_DE_PASSE_DEMO, "n.ellouze@exemple.tn", "93678901", 1L));
        compte(7L, new Administrateur("Gharbi", "Amel", "admin", MOT_DE_PASSE_DEMO, "a.gharbi@exemple.tn", "92789012"));

        DemandeInscription demande = new DemandeInscription("Hammami", "Youssef", "09876543", "99111222",
                "y.hammami@exemple.tn", "Route de Mahdia km 8, Sfax", 2, "Jebiniana", parse("2026-12-06"));
        demande.setId(1L);
        demande.setMotDePasse(motDePasseDemoChiffre);
        demandesInscription.enregistrer(demande);

        Parametres p = new Parametres(NiveauMat.EN_MATURATION, 5,
                List.of("Chemlali", "Chetoui", "Oueslati", "Zalmati", "Zarrazi", "Autre"));
        p.setId(1L);
        parametres.enregistrer(p);
    }

    private void compte(Long id, Utilisateur u) {
        u.setId(id);
        u.setMotDePasse(motDePasseDemoChiffre);   // jamais en clair dans la base
        utilisateurs.enregistrer(u);
    }

    // ---------------------------------------------------------------- vergers et pressoirs

    private void chargerVergersEtPressoirs() {
        verger(1L, "Verger Sakiet Ezzit 1", "Sakiet Ezzit", 34.805, 10.765, 4.5, 450, "Chemlali", NiveauMat.MATURE, StatutVerger.NON_RECOLTE, 1L);
        verger(2L, "Verger El Ain 2", "El Ain", 34.770, 10.705, 2.0, 200, "Chemlali", NiveauMat.EN_MATURATION, StatutVerger.NON_RECOLTE, 2L);
        verger(3L, "Verger Thyna 4", "Thyna", 34.672, 10.690, 6.0, 600, "Chetoui", NiveauMat.IMMATURE, StatutVerger.NON_RECOLTE, 2L);
        verger(4L, "Verger Agareb 1", "Agareb", 34.742, 10.528, 12.0, 1200, "Chemlali", NiveauMat.MATURE, StatutVerger.PARTIELLEMENT_RECOLTE, 1L);
        verger(5L, "Verger Bir Ali 3", "Bir Ali Ben Khalifa", 34.735, 10.100, 20.0, 2000, "Chemlali", NiveauMat.SURMATURE, StatutVerger.NON_RECOLTE, 2L);
        verger(6L, "Verger Menzel Chaker 2", "Menzel Chaker", 34.960, 10.370, 8.0, 800, "Oueslati", NiveauMat.EN_MATURATION, StatutVerger.NON_RECOLTE, 2L);
        verger(7L, "Verger Sakiet Eddaier", "Sakiet Eddaier", 34.810, 10.840, 3.0, 300, "Chetoui", NiveauMat.MATURE, StatutVerger.RECOLTE, 1L);
        verger(8L, "Verger Gremda 5", "Gremda", 34.835, 10.690, 1.5, 150, "Oueslati", NiveauMat.IMMATURE, StatutVerger.NON_RECOLTE, 2L);
        verger(9L, "Verger El Hencha 1", "El Hencha", 35.000, 10.640, 15.0, 1500, "Chemlali", NiveauMat.MATURE, StatutVerger.PARTIELLEMENT_RECOLTE, 2L);
        verger(10L, "Verger Mahrès 2", "Mahrès", 34.530, 10.500, 9.0, 900, "Zalmati", NiveauMat.EN_MATURATION, StatutVerger.NON_RECOLTE, 1L);
        verger(11L, "Verger Jebiniana 3", "Jebiniana", 35.035, 10.905, 5.5, 550, "Chemlali", NiveauMat.SURMATURE, StatutVerger.RECOLTE, 2L);
        verger(12L, "Verger Skhira 1", "Skhira", 34.300, 10.070, 18.0, 1800, "Zalmati", NiveauMat.IMMATURE, StatutVerger.NON_RECOLTE, 2L);
        verger(13L, "Verger Agareb 4", "Agareb", 34.760, 10.560, 7.0, 700, "Chetoui", NiveauMat.EN_MATURATION, StatutVerger.NON_RECOLTE, 1L);
        verger(14L, "Verger Ghraiba 2", "Ghraiba", 34.505, 10.215, 25.0, 2500, "Chemlali", NiveauMat.MATURE, StatutVerger.NON_RECOLTE, 2L);

        pressoir(1L, "Pressoir Nord", "Sakiet Ezzit", 18000);
        pressoir(2L, "Pressoir Centre", "El Ain", 25000);
        pressoir(3L, "Pressoir Sud", "Thyna", 12000);
    }

    private void verger(Long id, String nom, String localisation, double lat, double lng, double surface, int arbres,
                        String variete, NiveauMat maturite, StatutVerger statut, Long agriculteurId) {
        Verger v = new Verger(nom, localisation, surface, arbres, variete, lat, lng, agriculteurId);
        v.setId(id);
        v.setNiveauMaturite(maturite);
        v.setStatut(statut);
        vergers.enregistrer(v);
    }

    private void pressoir(Long id, String nom, String localisation, double capacite) {
        Pressoir p = new Pressoir(nom, localisation, capacite);
        p.setId(id);
        pressoirs.enregistrer(p);
    }

    // ---------------------------------------------------------------- récoltes et tournées

    private void chargerCollectes() {
        tournee(1L, "2026-12-08", 13000, StatutTournee.EN_COURS);
        tournee(2L, "2026-12-03", 5500, StatutTournee.TERMINEE);
        suiviTournee(1L, 2L, "2026-12-03T07:30", StatutTournee.PLANIFIEE, StatutTournee.EN_COURS);
        suiviTournee(2L, 2L, "2026-12-03T16:10", StatutTournee.EN_COURS, StatutTournee.TERMINEE);
        suiviTournee(3L, 1L, "2026-12-08T07:15", StatutTournee.PLANIFIEE, StatutTournee.EN_COURS);

        recolte(1L, 1L, TypeRecolte.NORMALE, "Chemlali", 3000, 0, "2026-12-12", "", 0, StatutRecolte.EN_ATTENTE, null, "2026-12-07");
        recolte(2L, 5L, TypeRecolte.URGENTE, "Chemlali", 9000, 0, "2026-12-10", "Maturité avancée", 0, StatutRecolte.EN_ATTENTE, null, "2026-12-08");
        recolte(3L, 4L, TypeRecolte.NORMALE, "Chemlali", 6000, 2500, "2026-12-08", "", 40, StatutRecolte.EN_COURS, 1L, "2026-12-01");
        recolte(4L, 9L, TypeRecolte.NORMALE, "Chemlali", 7000, 3000, "2026-12-08", "", 45, StatutRecolte.EN_COURS, 1L, "2026-12-02");
        recolte(5L, 14L, TypeRecolte.NORMALE, "Chemlali", 8000, 0, "2026-12-14", "", 0, StatutRecolte.VALIDEE, null, "2026-12-05");
        recolte(6L, 7L, TypeRecolte.NORMALE, "Chetoui", 2000, 2100, "2026-12-03", "", 100, StatutRecolte.RECOLTEE, 2L, "2026-11-28");
        recolte(7L, 11L, TypeRecolte.NORMALE, "Chemlali", 3500, 3300, "2026-12-03", "", 100, StatutRecolte.RECOLTEE, 2L, "2026-11-27");
    }

    private void tournee(Long id, String date, double poids, StatutTournee statut) {
        Tournee t = new Tournee();
        t.setId(id);
        t.setDate(parse(date));
        t.setCreneau(1);
        t.setPoidsEstimeKg(poids);
        t.setChefEquipeId(4L);
        t.setResponsableCollecteId(3L);
        t.setPressoirId(1L);
        t.setStatut(statut, null);        // première affectation : aucune vérification
        tournees.enregistrer(t);
    }

    private void suiviTournee(Long id, Long tourneeId, String date, StatutTournee ancien, StatutTournee nouveau) {
        SuiviTournee s = new SuiviTournee(tourneeId, LocalDateTime.parse(date), ancien, nouveau, null);
        s.setId(id);
        suivisTournee.enregistrer(s);
    }

    private void recolte(Long id, Long vergerId, TypeRecolte type, String variete, double estimee, double recoltee,
                         String dateSouhaitee, String motifUrgence, int avancement, StatutRecolte statut,
                         Long tourneeId, String dateDeclaration) {
        Recolte r = new Recolte();
        r.setId(id);
        r.setVergerId(vergerId);
        r.setAgriculteurId(vergers.trouverParId(vergerId).orElseThrow().getAgriculteurId());
        r.setType(type);
        r.setVariete(variete);
        r.setQuantiteEstimee(estimee);
        r.setQuantiteRecoltee(recoltee);
        r.setDateSouhaitee(parse(dateSouhaitee));
        r.setMotifUrgence(motifUrgence);
        r.setPrioritaire(type == TypeRecolte.URGENTE);
        r.setAvancement(avancement);
        r.setStatut(statut);
        r.setTourneeId(tourneeId);
        r.setDateDeclaration(parse(dateDeclaration).atStartOfDay());
        recoltes.enregistrer(r);
    }

    // ---------------------------------------------------------------- ressources

    private void chargerRessources() {
        ressource(1L, new Ouvrier("Ali Chaabane", "Cueilleur", "50111222"), StatutRessource.AFFECTE);
        ressource(2L, new Ouvrier("Mounir Feki", "Cueilleur", "50222333"), StatutRessource.AFFECTE);
        ressource(3L, new Ouvrier("Salma Driss", "Conductrice", "50333444"), StatutRessource.DISPONIBLE);
        ressource(4L, new Ouvrier("Karim Bouaziz", "Cueilleur", "50444555"), StatutRessource.DISPONIBLE);
        ressource(5L, new Ouvrier("Rim Zouari", "Opératrice vibreur", "50555666"), StatutRessource.INDISPONIBLE);
        ressource(6L, new Tracteur("Tracteur T1", 101, "New Holland TD5"), StatutRessource.AFFECTE);
        ressource(7L, new Tracteur("Tracteur T2", 102, "Massey Ferguson 375"), StatutRessource.DISPONIBLE);
        ressource(8L, new Tracteur("Tracteur T3", 103, "John Deere 5075E"), StatutRessource.EN_MAINTENANCE);
        ressource(9L, new Benne("Benne B1", 201, 7000), StatutRessource.AFFECTE);
        ressource(10L, new Benne("Benne B2", 202, 7000), StatutRessource.AFFECTE);
        ressource(11L, new Benne("Benne B3", 203, 5000), StatutRessource.DISPONIBLE);
        ressource(12L, new Benne("Benne B4", 204, 5000), StatutRessource.DISPONIBLE);
        ressource(13L, new Materiel("Filets de récolte", 301, "Filet", 40), StatutRessource.DISPONIBLE);
        ressource(14L, new Materiel("Vibreurs portatifs", 302, "Vibreur", 6), StatutRessource.DISPONIBLE);
        for (Ressource r : ressources.lister()) {
            r.setResponsableLogistiqueId(5L);
        }

        affectation(1L, 1L, 1L, "2026-12-08", StatutAffectation.EN_COURS);
        affectation(2L, 2L, 1L, "2026-12-08", StatutAffectation.EN_COURS);
        affectation(3L, 6L, 1L, "2026-12-08", StatutAffectation.EN_COURS);
        affectation(4L, 9L, 1L, "2026-12-08", StatutAffectation.EN_COURS);
        affectation(5L, 10L, 1L, "2026-12-08", StatutAffectation.EN_COURS);
        affectation(6L, 1L, 2L, "2026-12-03", StatutAffectation.TERMINEE);
        affectation(7L, 9L, 2L, "2026-12-03", StatutAffectation.TERMINEE);

        indisponibilite(1L, 5L, "2026-12-07", "2026-12-11", "Absence (maladie)");
        indisponibilite(2L, 8L, "2026-12-05", "2026-12-15", "Panne de l'embrayage");

        Benne b1 = (Benne) ressources.trouverParId(9L).orElseThrow();
        ReceptionOlives reception = new ReceptionOlives(2L, b1, 1L, 6L, LocalDateTime.parse("2026-12-03T17:05"),
                5350, "Extra", "Sain", 1, true, "");
        reception.setId(1L);
        receptions.enregistrer(reception);
    }

    /**
     * Une ressource neuve est « Disponible » ; pour la démonstration on la fait passer
     * par une transition autorisée (Affecté, Indisponible ou En maintenance).
     */
    private void ressource(Long id, Ressource r, StatutRessource statut) {
        r.setId(id);
        if (statut != StatutRessource.DISPONIBLE) {
            r.setStatut(statut);
        }
        ressources.enregistrer(r);
    }

    private void affectation(Long id, Long ressourceId, Long tourneeId, String jour, StatutAffectation statut) {
        Affectation a = new Affectation();
        a.setId(id);
        a.setRessourceId(ressourceId);
        a.setTourneeId(tourneeId);
        a.setDateDebut(parse(jour));
        a.setDateFin(parse(jour));
        a.setStatut(statut);              // première affectation : aucune vérification
        affectations.enregistrer(a);
    }

    private void indisponibilite(Long id, Long ressourceId, String debut, String fin, String motif) {
        Disponibilite d = new Disponibilite(ressourceId, parse(debut), parse(fin), motif);
        d.setId(id);
        disponibilites.enregistrer(d);
    }

    // ---------------------------------------------------------------- alertes et notifications

    private void chargerSignalementsEtNotifications() {
        Signalement s1 = new Signalement(5L, 2L, LocalDateTime.parse("2026-12-08T08:20"), "Maturité optimale",
                "Les olives noircissent rapidement, risque de surmaturité.", "Élevée", 34.736, 10.101, null);
        s1.setId(1L);
        signalements.enregistrer(s1);

        Signalement s2 = new Signalement(13L, 1L, LocalDateTime.parse("2026-12-06T17:45"), "Ravageurs",
                "Présence de mouche de l'olive sur la parcelle est.", "Moyenne", 34.761, 10.561, null);
        s2.setId(2L);
        SuiviSignalement suivi = s2.prendreEnCharge(3L, "Sami Karray", LocalDateTime.parse("2026-12-07T09:00"));
        suivi.setId(1L);
        suivi.setCommentaire("Pris en charge, visite prévue.");
        signalements.enregistrer(s2);
        suivisSignalement.enregistrer(suivi);

        notification(1L, 1L, "2026-12-07T10:00", "Votre récolte du verger Agareb 1 est planifiée le 08/12/2026 (tournée n°1).");
        notification(2L, 3L, "2026-12-08T08:20", "Nouvelle récolte URGENTE déclarée : Verger Bir Ali 3.");
        notification(3L, 3L, "2026-12-08T08:21", "Nouvelle alerte « Maturité optimale » : Verger Bir Ali 3.");
        notification(4L, 7L, "2026-12-06T12:00", "Nouvelle demande d'inscription : Youssef Hammami.");
    }

    private void notification(Long id, Long destinataireId, String date, String message) {
        Notification n = new Notification(destinataireId, message, LocalDateTime.parse(date));
        n.setId(id);
        notifications.enregistrer(n);
    }
}
