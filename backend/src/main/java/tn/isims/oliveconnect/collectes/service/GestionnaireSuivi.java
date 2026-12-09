package tn.isims.oliveconnect.collectes.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltes;
import tn.isims.oliveconnect.collectes.depot.DepotSuivisTournee;
import tn.isims.oliveconnect.collectes.depot.DepotTournees;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.SuiviTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.Formats;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.ResponsablePressoir;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.ressources.modele.StatutAffectation;
import tn.isims.oliveconnect.ressources.service.GestionnaireAffectations;
import tn.isims.oliveconnect.vergers.depot.DepotVergers;
import tn.isims.oliveconnect.vergers.modele.StatutVerger;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Classe de contrôle GestionnaireSuivi (rapport) — fiche 2.4.13 « Mettre à jour l'avancement ».
 * Étapes sur le terrain : démarrage → verger terminé → départ vers le pressoir → fin de tournée.
 * Chaque changement est tracé dans SuiviTournee (UML : consulterHistorique).
 */
@Service
public class GestionnaireSuivi {

    private final DepotTournees tournees;
    private final DepotSuivisTournee suivisTournee;
    private final DepotRecoltes recoltes;
    private final DepotVergers vergers;
    private final DepotUtilisateurs utilisateurs;
    private final GestionnaireAffectations affectations;
    private final GestionnaireNotifications notifications;
    private final Clock horloge;

    public GestionnaireSuivi(DepotTournees tournees, DepotSuivisTournee suivisTournee, DepotRecoltes recoltes,
                             DepotVergers vergers, DepotUtilisateurs utilisateurs,
                             GestionnaireAffectations affectations, GestionnaireNotifications notifications,
                             Clock horloge) {
        this.tournees = tournees;
        this.suivisTournee = suivisTournee;
        this.recoltes = recoltes;
        this.vergers = vergers;
        this.utilisateurs = utilisateurs;
        this.affectations = affectations;
        this.notifications = notifications;
        this.horloge = horloge;
    }

    // ------------------------------------------------------------ consulter

    /** Les tournées d'un chef d'équipe, par date. */
    public List<Tournee> mesTournees(Long chefEquipeId) {
        return tournees.rechercherParChefEquipe(chefEquipeId).stream()
                .sorted(Comparator.comparing(Tournee::getDate))
                .toList();
    }

    /** UML : consulterHistorique(tournee). */
    public List<SuiviTournee> historique(Long tourneeId) {
        return suivisTournee.consulterHistorique(tourneeId);
    }

    // ------------------------------------------------------------ étapes de la tournée

    /** Démarrage : tournée, récoltes et affectations passent « En cours ». */
    public Tournee demarrer(Long tourneeId, Long chefEquipeId) {
        Tournee t = tourneeDuChef(tourneeId, chefEquipeId);
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        suivisTournee.enregistrer(t.demarrer(maintenant));
        tournees.enregistrer(t);
        recoltes.rechercherParTournee(tourneeId).stream()
                .filter(r -> r.getStatut() == StatutRecolte.PLANIFIEE)
                .forEach(r -> {
                    r.demarrer();
                    recoltes.enregistrer(r);
                });
        affectations.demarrer(tourneeId);
        notifierAgriculteurs(tourneeId, "La tournée n°" + tourneeId + " a démarré : l'équipe arrive sur vos vergers.");
        notifications.notifierProfil("ResponsableCollecte", "La tournée n°" + tourneeId + " a démarré.");
        return t;
    }

    /**
     * Avancement d'un verger. E1 : quantités positives et capacité des bennes respectée ;
     * A1 : verger non récolté → motif obligatoire, responsable de collecte informé.
     */
    public Recolte saisirAvancement(Long recolteId, Long chefEquipeId, DonneesAvancement d) {
        Recolte r = recoltes.trouverParId(recolteId).orElseThrow(() -> new ObjetIntrouvableException("Récolte", recolteId));
        if (r.getTourneeId() == null) {
            throw new RegleMetierException("Cette récolte n'est dans aucune tournée.");
        }
        Tournee t = tourneeDuChef(r.getTourneeId(), chefEquipeId);
        if (t.getStatut() != StatutTournee.EN_COURS) {
            throw new RegleMetierException("Démarrez d'abord la tournée.");
        }
        if (r.getStatut() != StatutRecolte.EN_COURS) {
            throw new RegleMetierException("Ce verger n'est plus en cours de récolte (statut « " + r.getStatut() + " »).");
        }
        if (d.statutVerger() == null) {
            throw new RegleMetierException("Choisissez le statut du verger.");
        }
        Verger v = vergers.trouverParId(r.getVergerId()).orElseThrow();
        LocalDateTime maintenant = LocalDateTime.now(horloge);

        if (d.statutVerger() == StatutVerger.NON_RECOLTE) {
            r.marquerNonRecoltee(d.motif(), maintenant);
            notifications.notifierProfil("ResponsableCollecte", "Tournée n°" + t.getId() + " : " + v.getNom()
                    + " n'a pas pu être récolté (" + d.motif() + ").");
            notifications.notifier(v.getAgriculteurId(), "Votre verger " + v.getNom()
                    + " n'a pas pu être récolté (" + d.motif() + "). Il sera replanifié.");
        } else {
            double autres = recoltes.rechercherParTournee(t.getId()).stream()
                    .filter(x -> !x.getId().equals(r.getId()))
                    .mapToDouble(Recolte::getQuantiteRecoltee).sum();
            double capacite = affectations.capaciteBennes(t.getId());
            if (autres + d.quantiteRecoltee() > capacite) {
                throw new RegleMetierException("Dépasse la capacité des bennes (" + Formats.kg(capacite) + " au total).");
            }
            r.enregistrerAvancement(d.quantiteRecoltee(), d.nbBennes(), maintenant);
            if (d.statutVerger() == StatutVerger.RECOLTE) {
                r.marquerRecoltee(maintenant);
                suivisTournee.enregistrer(t.enregistrerEtape("Verger terminé : " + v.getNom(), maintenant));
                tournees.enregistrer(t);
            }
            notifications.notifier(v.getAgriculteurId(), "Avancement sur " + v.getNom() + " : "
                    + Formats.kg(d.quantiteRecoltee()) + " récoltés ("
                    + (d.statutVerger() == StatutVerger.RECOLTE ? "terminé" : r.getAvancement() + " %") + ").");
        }
        v.modifierStatut(d.statutVerger(), maintenant);
        vergers.enregistrer(v);
        return recoltes.enregistrer(r);
    }

    /** Étape « Départ vers le pressoir » : le responsable du pressoir de destination est prévenu. */
    public Tournee departPressoir(Long tourneeId, Long chefEquipeId) {
        Tournee t = tourneeDuChef(tourneeId, chefEquipeId);
        suivisTournee.enregistrer(t.enregistrerEtape("Départ vers le pressoir", LocalDateTime.now(horloge)));
        tournees.enregistrer(t);
        double charge = recoltes.rechercherParTournee(tourneeId).stream().mapToDouble(Recolte::getQuantiteRecoltee).sum();
        utilisateurs.rechercherParProfil("ResponsablePressoir").stream()
                .filter(u -> Objects.equals(((ResponsablePressoir) u).getPressoirId(), t.getPressoirId()))
                .forEach(u -> notifications.notifier(u.getId(), "La tournée n°" + tourneeId
                        + " arrive au pressoir (" + Formats.kg(charge) + " environ)."));
        notifierAgriculteurs(tourneeId, "Tournée n°" + tourneeId + " : départ des olives vers le pressoir.");
        return t;
    }

    /**
     * Fin de tournée (par le chef d'équipe, ou automatiquement quand le pressoir a tout réceptionné : chefEquipeId = null).
     * Récolte avec une quantité → « Récoltée » ; sans quantité → « Validée », à replanifier (⚠ transition ajoutée).
     * Affectations « Terminées », ressources libérées.
     */
    public Tournee terminer(Long tourneeId, Long chefEquipeId) {
        Tournee t = tourneeDuChef(tourneeId, chefEquipeId);
        notifierAgriculteurs(tourneeId, "La tournée n°" + tourneeId + " est terminée. Consultez le bilan dans « Mes tournées ».");
        suivisTournee.enregistrer(t.terminer(LocalDateTime.now(horloge)));
        tournees.enregistrer(t);
        recoltes.rechercherParTournee(tourneeId).stream()
                .filter(r -> r.getStatut() == StatutRecolte.EN_COURS)
                .forEach(r -> {
                    r.cloturer();
                    recoltes.enregistrer(r);
                });
        affectations.liberer(tourneeId, StatutAffectation.TERMINEE);
        notifications.notifierProfil("ResponsableCollecte", "La tournée n°" + tourneeId + " est terminée.");
        return t;
    }

    // ------------------------------------------------------------ outils

    /**
     * La tournée doit être dirigée par ce chef (chefEquipeId null = appel interne)
     * et E2 : ne pas être terminée ou annulée.
     */
    private Tournee tourneeDuChef(Long tourneeId, Long chefEquipeId) {
        Tournee t = tournees.trouverParId(tourneeId).orElseThrow(() -> new ObjetIntrouvableException("Tournée", tourneeId));
        if (chefEquipeId != null && !chefEquipeId.equals(t.getChefEquipeId())) {
            throw new AccesRefuseException("Cette tournée est dirigée par un autre chef d'équipe.");
        }
        if (t.getStatut().estFinal()) {
            throw new RegleMetierException("Mise à jour refusée : la tournée est « " + t.getStatut() + " ».");
        }
        return t;
    }

    /** Prévient chaque agriculteur dont un verger est dans la tournée (une seule fois chacun). */
    private void notifierAgriculteurs(Long tourneeId, String message) {
        recoltes.rechercherParTournee(tourneeId).stream()
                .map(Recolte::getAgriculteurId)
                .distinct()
                .forEach(id -> notifications.notifier(id, message));
    }
}
