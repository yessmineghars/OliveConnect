package tn.isims.oliveconnect.collectes.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.collectes.depot.DepotDemandesModification;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltes;
import tn.isims.oliveconnect.collectes.depot.DepotSuivisTournee;
import tn.isims.oliveconnect.collectes.depot.DepotTournees;
import tn.isims.oliveconnect.collectes.modele.DemandeModification;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.collectes.modele.TypeDemandeModification;
import tn.isims.oliveconnect.commun.ConfirmationRequiseException;
import tn.isims.oliveconnect.commun.Formats;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.ChefEquipe;
import tn.isims.oliveconnect.echangesxml.meteo.PrevisionMeteo;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireInteroperabilite;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.performances.depot.DepotParametres;
import tn.isims.oliveconnect.performances.modele.Parametres;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.pressoirs.service.GestionnairePressoirs;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.StatutAffectation;
import tn.isims.oliveconnect.ressources.modele.Tracteur;
import tn.isims.oliveconnect.ressources.service.GestionnaireAffectations;
import tn.isims.oliveconnect.vergers.modele.Verger;
import tn.isims.oliveconnect.vergers.service.GestionnaireVergers;

/**
 * Classe de contrôle GestionnaireDemandes (rapport) — côté responsable de collecte :
 * examiner les demandes de récolte (fiche 2.4.10) et les demandes de modification / d'annulation ;
 * planifier, modifier et annuler les tournées (fiches 2.4.8, 2.4.9, 2.4.11).
 */
@Service
public class GestionnaireDemandes {

    private final DepotRecoltes recoltes;
    private final DepotTournees tournees;
    private final DepotDemandesModification demandesModification;
    private final GestionnaireRecoltes gestionnaireRecoltes;
    private final GestionnaireVergers gestionnaireVergers;
    private final GestionnaireNotifications notifications;
    private final DepotSuivisTournee suivisTournee;
    private final DepotUtilisateurs utilisateurs;
    private final DepotParametres parametres;
    private final GestionnaireAffectations affectations;
    private final GestionnairePressoirs pressoirs;
    /** Étape 9 : prévisions reçues de la station météo (document XML rangé dans la base). */
    private final GestionnaireInteroperabilite meteo;
    private final Clock horloge;

    public GestionnaireDemandes(DepotRecoltes recoltes, DepotTournees tournees,
                                DepotDemandesModification demandesModification,
                                GestionnaireRecoltes gestionnaireRecoltes, GestionnaireVergers gestionnaireVergers,
                                GestionnaireNotifications notifications, DepotSuivisTournee suivisTournee,
                                DepotUtilisateurs utilisateurs, DepotParametres parametres,
                                GestionnaireAffectations affectations, GestionnairePressoirs pressoirs,
                                GestionnaireInteroperabilite meteo, Clock horloge) {
        this.recoltes = recoltes;
        this.tournees = tournees;
        this.demandesModification = demandesModification;
        this.gestionnaireRecoltes = gestionnaireRecoltes;
        this.gestionnaireVergers = gestionnaireVergers;
        this.notifications = notifications;
        this.suivisTournee = suivisTournee;
        this.utilisateurs = utilisateurs;
        this.parametres = parametres;
        this.affectations = affectations;
        this.pressoirs = pressoirs;
        this.meteo = meteo;
        this.horloge = horloge;
    }

    // ------------------------------------------------------------ demandes de récolte (2.4.10)

    /** Demandes en attente : les urgentes (prioritaires) d'abord, puis par date souhaitée. */
    public List<Recolte> demandesEnAttente() {
        return recoltes.rechercherParStatut(StatutRecolte.EN_ATTENTE).stream()
                .sorted(Comparator.comparing(Recolte::isPrioritaire).reversed()
                        .thenComparing(Recolte::getDateSouhaitee))
                .toList();
    }

    public Recolte accepter(Long recolteId) {
        Recolte r = toujoursEnAttente(recolteId);
        r.valider(LocalDateTime.now(horloge));
        recoltes.enregistrer(r);
        notifications.notifier(r.getAgriculteurId(), "Votre demande de récolte (" + nomVerger(r)
                + ") a été acceptée. Elle sera intégrée à une tournée.");
        return r;
    }

    /** E1 : le motif est obligatoire (contrôlé par Recolte.refuser). */
    public Recolte refuser(Long recolteId, String motif) {
        Recolte r = toujoursEnAttente(recolteId);
        r.refuser(motif, LocalDateTime.now(horloge));
        recoltes.enregistrer(r);
        notifications.notifier(r.getAgriculteurId(), "Votre demande de récolte (" + nomVerger(r)
                + ") a été refusée : " + motif);
        return r;
    }

    /** E2 : la demande a pu changer entre-temps (déjà traitée par un collègue, annulée…). */
    private Recolte toujoursEnAttente(Long recolteId) {
        Recolte r = gestionnaireRecoltes.consulter(recolteId);
        if (r.getStatut() != StatutRecolte.EN_ATTENTE) {
            throw new RegleMetierException("Demande déjà traitée : elle est maintenant « " + r.getStatut() + " ».");
        }
        return r;
    }

    // ------------------------------------------------------------ demandes de modification / d'annulation

    public List<DemandeModification> demandesModificationEnAttente() {
        return demandesModification.rechercherParStatut(StatutDemande.EN_ATTENTE);
    }

    /**
     * Accepte une demande de modification ou d'annulation.
     * La règle de l'énoncé est revérifiée : si la tournée a démarré entre-temps,
     * la demande est refusée automatiquement (elle est renvoyée avec le statut REFUSEE).
     */
    public DemandeModification accepterDemandeModification(Long demandeId) {
        DemandeModification dm = demandeModification(demandeId);
        Recolte r = gestionnaireRecoltes.consulter(dm.getRecolteId());
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        Long tourneeId = r.getTourneeId();

        if (!r.estModifiable() || (tourneeId != null && tourneeDemarree(tourneeId))) {
            dm.refuser("Tournée déjà démarrée ou récolte terminée.", maintenant);
            demandesModification.enregistrer(dm);
            notifications.notifier(dm.getAgriculteurId(), "Votre demande sur " + nomVerger(r)
                    + " ne peut plus être acceptée : la tournée a démarré.");
            return dm;
        }

        String message;
        if (dm.getType() == TypeDemandeModification.ANNULATION) {
            r.annuler();
            message = "Votre demande d'annulation (" + nomVerger(r) + ") a été acceptée : la récolte est annulée.";
        } else {
            if (dm.getNouvelleQuantite() != null) {
                r.setQuantiteEstimee(dm.getNouvelleQuantite());
            }
            if (dm.getNouvelleDate() != null) {
                r.setDateSouhaitee(dm.getNouvelleDate());
                // Nouvelle date sur une récolte planifiée : elle sort de sa tournée et doit être replanifiée
                Tournee t = tourneeId == null ? null : tournees.trouverParId(tourneeId).orElse(null);
                if (r.getStatut() == StatutRecolte.PLANIFIEE && t != null && !dm.getNouvelleDate().equals(t.getDate())) {
                    r.retirerDeTournee();
                }
            }
            message = "Votre demande de modification (" + nomVerger(r) + ") a été acceptée.";
        }
        recoltes.enregistrer(r);
        recalculerPoidsTournee(tourneeId);
        dm.accepter(maintenant);
        demandesModification.enregistrer(dm);
        notifications.notifier(dm.getAgriculteurId(), message);
        return dm;
    }

    public DemandeModification refuserDemandeModification(Long demandeId, String motif) {
        DemandeModification dm = demandeModification(demandeId);
        dm.refuser(motif, LocalDateTime.now(horloge));
        demandesModification.enregistrer(dm);
        Recolte r = gestionnaireRecoltes.consulter(dm.getRecolteId());
        notifications.notifier(dm.getAgriculteurId(), "Votre demande sur " + nomVerger(r) + " a été refusée : " + motif);
        return dm;
    }

    // ------------------------------------------------------------ vérifier (2.4.11)

    /**
     * « include » Vérifier la maturité, la météo et la capacité du pressoir, plus les ressources.
     * Ne modifie rien : l'écran l'appelle à chaque changement pour afficher les contrôles.
     */
    public VerificationPlanification verifierPlanification(List<Long> recolteIds, LocalDate date, Long pressoirId,
                                                           List<Long> ressourceIds, Long tourneeIgnoree) {
        Parametres p = parametres.lire();
        List<Recolte> choisies = recolteIds.stream().map(gestionnaireRecoltes::consulter).toList();
        double total = choisies.stream().mapToDouble(Recolte::getQuantiteEstimee).sum();
        List<String> erreurs = new ArrayList<>();
        List<String> avertissements = new ArrayList<>();

        // Récoltes : au moins une, et chacune « Validée » (ou déjà dans la tournée qu'on modifie)
        if (choisies.isEmpty()) {
            erreurs.add("Cochez au moins une récolte.");
        }
        for (Recolte r : choisies) {
            boolean dejaDansCetteTournee = r.getStatut() == StatutRecolte.PLANIFIEE
                    && tourneeIgnoree != null && tourneeIgnoree.equals(r.getTourneeId());
            if (r.getStatut() != StatutRecolte.VALIDEE && !dejaDansCetteTournee) {
                erreurs.add("La récolte n°" + r.getId() + " (" + nomVerger(r) + ") n'est pas « Validée ».");
            }
        }

        // Maturité (avertissement)
        List<ControleMaturite> maturite = choisies.stream().map(r -> {
            Verger v = gestionnaireVergers.consulter(r.getVergerId());
            return new ControleMaturite(v.getNom(), v.getNiveauMaturite(), p.maturiteSuffisante(v.getNiveauMaturite()));
        }).toList();
        if (maturite.stream().anyMatch(m -> !m.suffisante())) {
            avertissements.add("Certains vergers n'ont pas la maturité minimale.");
        }

        // Météo (avertissement A1, avec une autre date proposée)
        PrevisionMeteo prevision = date == null ? null : meteo.prevoir(date);
        boolean favorable = prevision == null || prevision.pluieMm() <= p.getPluieMaxMm();
        LocalDate autreDate = favorable ? null : prochaineDateFavorable(date, p.getPluieMaxMm());
        if (!favorable) {
            avertissements.add("Météo : " + prevision.libelle() + "."
                    + (autreDate == null ? "" : " Date proposée : " + Formats.date(autreDate) + "."));
        }

        // Ressources (fiche 2.4.8) : libres ce jour-là, au moins un ouvrier, un tracteur, des bennes suffisantes
        List<Ressource> res = ressourceIds.stream().map(affectations::ressource).toList();
        if (date != null) {
            res.forEach(r -> affectations.raisonIndisponibilite(r, date, tourneeIgnoree)
                    .ifPresent(raison -> erreurs.add(r.getNom() + " : " + raison + ".")));
        }
        long nbOuvriers = res.stream().filter(r -> r instanceof Ouvrier).count();
        long nbTracteurs = res.stream().filter(r -> r instanceof Tracteur).count();
        double capaciteBennes = res.stream().filter(r -> r instanceof Benne).mapToDouble(r -> ((Benne) r).getCapaciteKg()).sum();
        if (nbOuvriers == 0) {
            erreurs.add("Affectez au moins un ouvrier.");
        }
        if (nbTracteurs == 0) {
            erreurs.add("Affectez au moins un tracteur.");
        }
        if (capaciteBennes == 0 || capaciteBennes < total) {
            erreurs.add("Capacité des bennes insuffisante (" + Formats.kg(capaciteBennes) + " pour " + Formats.kg(total) + ").");
        }

        // Pressoir (E2 : capacité insuffisante → un autre pressoir est proposé)
        Double capacite = null;
        Long pressoirPropose = null;
        if (pressoirId != null && date != null) {
            capacite = pressoirs.capaciteRestante(pressoirId, date, tourneeIgnoree);
            if (capacite < total) {
                pressoirPropose = pressoirs.proposerAutre(pressoirId, date, total, tourneeIgnoree).map(Pressoir::getId).orElse(null);
                erreurs.add("Capacité du pressoir insuffisante (reste " + Formats.kg(capacite) + ")"
                        + (pressoirPropose == null ? "." : " : proposition " + pressoirs.consulter(pressoirPropose).getNom() + "."));
            }
        }
        return new VerificationPlanification(total, maturite, prevision, favorable, autreDate, capacite, pressoirPropose,
                nbOuvriers, nbTracteurs, capaciteBennes, erreurs, avertissements);
    }

    /** Prochaine date (dans les 14 jours) où la pluie prévue reste sous le seuil. */
    public LocalDate prochaineDateFavorable(LocalDate apres, int pluieMaxMm) {
        for (int i = 1; i <= 14; i++) {
            LocalDate jour = apres.plusDays(i);
            PrevisionMeteo prevision = meteo.prevoir(jour);
            if (prevision != null && prevision.pluieMm() <= pluieMaxMm) {   // null : pas encore de prévision
                return jour;
            }
        }
        return null;
    }

    // ------------------------------------------------------------ planifier, modifier, annuler (2.4.8, 2.4.9)

    /** Tournées planifiées ou en cours, de la plus proche à la plus lointaine. */
    public List<Tournee> tourneesAVenir() {
        return tournees.lister().stream()
                .filter(t -> !t.getStatut().estFinal())
                .sorted(Comparator.comparing(Tournee::getDate).thenComparing(Tournee::getCreneau))
                .toList();
    }

    /** Tournées terminées ou annulées, la plus récente d'abord. */
    public List<Tournee> historiqueTournees() {
        return tournees.lister().stream()
                .filter(t -> t.getStatut().estFinal())
                .sorted(Comparator.comparing(Tournee::getDate).reversed())
                .toList();
    }

    public Tournee consulterTournee(Long id) {
        return tournees.trouverParId(id).orElseThrow(() -> new ObjetIntrouvableException("Tournée", id));
    }

    /** UML : creer(date, creneau, statut). La tournée naît « Planifiée », ses récoltes passent « Planifiées ». */
    public Tournee planifier(Long responsableCollecteId, DonneesTournee d) {
        controlerFormulaire(d);
        VerificationPlanification v = verifierPlanification(d.recolteIds(), d.date(), d.pressoirId(), d.ressourceIds(), null);
        exigerValidite(v, d.confirmer());

        Tournee t = tournees.enregistrer(new Tournee(d.date(), d.creneau(), v.totalKg(), d.chefEquipeId(),
                responsableCollecteId, d.pressoirId()));
        rattacher(t, d);
        notifications.notifier(d.chefEquipeId(), "Nouvelle tournée n°" + t.getId() + " à diriger " + quand(t) + ".");
        if (d.notifierAgriculteurs()) {              // « extend » Envoyer des notifications
            recoltes.rechercherParTournee(t.getId()).forEach(r -> notifications.notifier(r.getAgriculteurId(),
                    "Collecte prévue sur " + nomVerger(r) + " " + quand(t) + " (tournée n°" + t.getId() + ")."));
        }
        return t;
    }

    /** UML : modifier(date, creneau) — E1 : seulement une tournée encore « Planifiée ». */
    public Tournee modifierTournee(Long id, DonneesTournee d) {
        Tournee t = tourneeModifiable(id);
        controlerFormulaire(d);
        VerificationPlanification v = verifierPlanification(d.recolteIds(), d.date(), d.pressoirId(), d.ressourceIds(), id);
        exigerValidite(v, d.confirmer());

        t.modifier(d.date(), d.creneau());
        t.setChefEquipeId(d.chefEquipeId());
        t.setPressoirId(d.pressoirId());
        t.setPoidsEstimeKg(v.totalKg());
        tournees.enregistrer(t);
        // Récoltes retirées de la tournée : de nouveau « Validées », à replanifier
        recoltes.rechercherParTournee(id).stream()
                .filter(r -> !d.recolteIds().contains(r.getId()))
                .forEach(r -> {
                    r.retirerDeTournee();
                    recoltes.enregistrer(r);
                });
        affectations.retirerAffectationsPlanifiees(id);   // anciennes affectations retirées puis recréées
        rattacher(t, d);

        notifications.notifier(d.chefEquipeId(), "La tournée n°" + id + " a été modifiée : " + quand(t) + ".");
        recoltes.rechercherParTournee(id).forEach(r -> notifications.notifier(r.getAgriculteurId(),
                "Tournée modifiée sur " + nomVerger(r) + " " + quand(t) + " (tournée n°" + id + ")."));
        return t;
    }

    /**
     * A2 « Supprimer une tournée » : d'après le diagramme 3.12, la tournée passe « Annulée »
     * (historique conservé), ses récoltes redeviennent « Validées » et ses ressources sont libérées.
     */
    public Tournee annulerTournee(Long id) {
        Tournee t = tourneeModifiable(id);
        suivisTournee.enregistrer(t.annuler(LocalDateTime.now(horloge)));
        tournees.enregistrer(t);
        recoltes.rechercherParTournee(id).forEach(r -> {
            r.retirerDeTournee();
            recoltes.enregistrer(r);
            notifications.notifier(r.getAgriculteurId(), "La collecte prévue le " + Formats.date(t.getDate())
                    + " sur " + nomVerger(r) + " est annulée ; elle sera replanifiée.");
        });
        affectations.liberer(id, StatutAffectation.ANNULEE);
        notifications.notifier(t.getChefEquipeId(), "La tournée n°" + id + " du " + Formats.date(t.getDate()) + " est annulée.");
        return t;
    }

    /** Récoltes choisies → « Planifiées » ; ressources choisies → affectations. */
    private void rattacher(Tournee t, DonneesTournee d) {
        for (Long recolteId : d.recolteIds()) {
            Recolte r = gestionnaireRecoltes.consulter(recolteId);
            if (!t.getId().equals(r.getTourneeId())) {
                r.planifier(t.getId());
                recoltes.enregistrer(r);
            }
        }
        d.ressourceIds().forEach(ressourceId -> affectations.affecter(ressourceId, t.getId(), d.date()));
    }

    /** Champs obligatoires du formulaire. */
    private void controlerFormulaire(DonneesTournee d) {
        if (d.date() == null) {
            throw new RegleMetierException("Choisissez une date.");
        }
        if (d.date().isBefore(LocalDate.now(horloge))) {
            throw new RegleMetierException("La date ne peut pas être dans le passé.");
        }
        boolean chefValide = d.chefEquipeId() != null && utilisateurs.trouverParId(d.chefEquipeId())
                .map(u -> u instanceof ChefEquipe && u.isActif()).orElse(false);
        if (!chefValide) {
            throw new RegleMetierException("Choisissez le chef d'équipe.");
        }
        if (d.pressoirId() == null) {
            throw new RegleMetierException("Choisissez le pressoir de destination.");
        }
        pressoirs.consulter(d.pressoirId());       // pressoir inexistant → introuvable
    }

    /** Erreurs → planification impossible ; avertissements non confirmés → confirmation demandée (A1). */
    private void exigerValidite(VerificationPlanification v, boolean confirmer) {
        if (v.bloquee()) {
            throw new RegleMetierException("Planification impossible : " + String.join(" ", v.erreurs()));
        }
        if (!v.avertissements().isEmpty() && !confirmer) {
            throw new ConfirmationRequiseException(v.avertissements());
        }
    }

    /** E1 commun à « Modifier » et « Annuler ». */
    private Tournee tourneeModifiable(Long id) {
        Tournee t = consulterTournee(id);
        if (t.getStatut() != StatutTournee.PLANIFIEE) {
            throw new RegleMetierException("La tournée est « " + t.getStatut() + " » : elle ne peut plus être modifiée ni annulée.");
        }
        return t;
    }

    private static String quand(Tournee t) {
        return "le " + Formats.date(t.getDate()) + " (" + (t.getCreneau() == 1 ? "matin" : "après-midi") + ")";
    }

    // ------------------------------------------------------------ outils

    /** Le poids estimé d'une tournée = somme des quantités estimées de ses récoltes. */
    public void recalculerPoidsTournee(Long tourneeId) {
        if (tourneeId == null) {
            return;
        }
        tournees.trouverParId(tourneeId).ifPresent(t -> {
            t.setPoidsEstimeKg(recoltes.rechercherParTournee(tourneeId).stream()
                    .mapToDouble(Recolte::getQuantiteEstimee).sum());
            tournees.enregistrer(t);
        });
    }

    private boolean tourneeDemarree(Long tourneeId) {
        return tournees.trouverParId(tourneeId)
                .map(t -> t.getStatut() != StatutTournee.PLANIFIEE)
                .orElse(false);
    }

    private DemandeModification demandeModification(Long id) {
        return demandesModification.trouverParId(id)
                .orElseThrow(() -> new ObjetIntrouvableException("Demande de modification", id));
    }

    private String nomVerger(Recolte r) {
        return gestionnaireVergers.consulter(r.getVergerId()).getNom();
    }
}
