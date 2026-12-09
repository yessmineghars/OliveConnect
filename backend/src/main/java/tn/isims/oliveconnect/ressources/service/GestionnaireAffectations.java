package tn.isims.oliveconnect.ressources.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.commun.ConfirmationRequiseException;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.ressources.depot.DepotAffectations;
import tn.isims.oliveconnect.ressources.depot.DepotDisponibilites;
import tn.isims.oliveconnect.ressources.depot.DepotRessources;
import tn.isims.oliveconnect.ressources.modele.Affectation;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Disponibilite;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.StatutAffectation;
import tn.isims.oliveconnect.ressources.modele.StatutRessource;

/**
 * ⚠ Classe de contrôle ajoutée : « include » Affecter les ressources (fiche 2.4.8).
 * Disponibilité d'une ressource à une date, création et fin des affectations (diagramme 3.13),
 * indisponibilités temporaires et leur impact sur les tournées (fiche 2.4.14, A2 et E2).
 */
@Service
public class GestionnaireAffectations {

    private final DepotRessources ressources;
    private final DepotAffectations affectations;
    private final DepotDisponibilites disponibilites;
    private final GestionnaireNotifications notifications;
    private final Clock horloge;

    public GestionnaireAffectations(DepotRessources ressources, DepotAffectations affectations,
                                    DepotDisponibilites disponibilites, GestionnaireNotifications notifications,
                                    Clock horloge) {
        this.ressources = ressources;
        this.affectations = affectations;
        this.disponibilites = disponibilites;
        this.notifications = notifications;
        this.horloge = horloge;
    }

    /** Toutes les ressources (ouvriers et matériels). */
    public List<Ressource> lister() {
        return ressources.lister();
    }

    public Ressource ressource(Long id) {
        return ressources.trouverParId(id).orElseThrow(() -> new ObjetIntrouvableException("Ressource", id));
    }

    /**
     * Pourquoi la ressource n'est pas libre ce jour-là, ou « vide » si elle l'est.
     * tourneeIgnoree : la tournée qu'on modifie (ses propres affectations ne comptent pas).
     */
    public Optional<String> raisonIndisponibilite(Ressource r, LocalDate jour, Long tourneeIgnoree) {
        StatutRessource statut = r.getStatut();
        if (statut == StatutRessource.EN_MAINTENANCE) {
            return Optional.of("En maintenance");
        }
        if (statut == StatutRessource.HORS_SERVICE) {
            return Optional.of("Hors service");
        }
        if (statut == StatutRessource.INDISPONIBLE) {
            return Optional.of("Indisponible");
        }
        Optional<Disponibilite> periode = disponibilites.rechercherParRessource(r.getId()).stream()
                .filter(d -> d.couvre(jour)).findFirst();
        if (periode.isPresent()) {
            return Optional.of("Indisponible : " + periode.get().getMotif());
        }
        return affectations.rechercherParRessource(r.getId()).stream()
                .filter(a -> a.estActive() && a.couvre(jour) && !Objects.equals(a.getTourneeId(), tourneeIgnoree))
                .findFirst()
                .map(a -> "Déjà affecté à la tournée n°" + a.getTourneeId());
    }

    /** Toutes les ressources avec leur état ce jour-là (pour le formulaire de planification). */
    public List<EtatRessource> etatDesRessources(LocalDate jour, Long tourneeIgnoree) {
        return ressources.lister().stream()
                .map(r -> new EtatRessource(r, raisonIndisponibilite(r, jour, tourneeIgnoree).orElse(null)))
                .toList();
    }

    /** Crée une affectation « Planifiée » ; une ressource disponible passe « Affecté ». */
    public Affectation affecter(Long ressourceId, Long tourneeId, LocalDate jour) {
        Ressource r = ressource(ressourceId);
        Affectation a = affectations.enregistrer(new Affectation(ressourceId, tourneeId, jour, jour));
        if (r.getStatut() == StatutRessource.DISPONIBLE) {
            r.affecter();
            ressources.enregistrer(r);
        }
        return a;
    }

    /** Modification d'une tournée : ses affectations planifiées sont retirées avant d'être recréées. */
    public void retirerAffectationsPlanifiees(Long tourneeId) {
        affectations.rechercherParTournee(tourneeId).stream()
                .filter(a -> a.getStatut() == StatutAffectation.PLANIFIEE)
                .forEach(a -> {
                    affectations.supprimer(a.getId());
                    libererSiPlusAffectee(a.getRessourceId());
                });
    }

    /** Démarrage de la tournée : ses affectations passent « En cours ». */
    public void demarrer(Long tourneeId) {
        affectations.rechercherParTournee(tourneeId).stream()
                .filter(a -> a.getStatut() == StatutAffectation.PLANIFIEE)
                .forEach(a -> {
                    a.demarrer();
                    affectations.enregistrer(a);
                });
    }

    /**
     * Fin (TERMINEE) ou annulation (ANNULEE) de la tournée : ses affectations actives se terminent,
     * et chaque ressource qui n'a plus aucune affectation active redevient « Disponible » (liberer).
     */
    public void liberer(Long tourneeId, StatutAffectation fin) {
        affectations.rechercherParTournee(tourneeId).stream().filter(Affectation::estActive).forEach(a -> {
            if (fin == StatutAffectation.TERMINEE && a.getStatut() == StatutAffectation.EN_COURS) {
                a.terminer();
            } else {
                a.annuler();
            }
            affectations.enregistrer(a);
            libererSiPlusAffectee(a.getRessourceId());
        });
    }

    private void libererSiPlusAffectee(Long ressourceId) {
        Ressource r = ressource(ressourceId);
        boolean encoreAffectee = affectations.rechercherParRessource(ressourceId).stream().anyMatch(Affectation::estActive);
        if (r.getStatut() == StatutRessource.AFFECTE && !encoreAffectee) {
            r.liberer();
            ressources.enregistrer(r);
        }
    }

    /** Les ressources affectées à une tournée (affectations non annulées). */
    public List<Ressource> ressourcesDeLaTournee(Long tourneeId) {
        return affectations.rechercherParTournee(tourneeId).stream()
                .filter(a -> a.getStatut() != StatutAffectation.ANNULEE)
                .map(a -> ressource(a.getRessourceId()))
                .toList();
    }

    /** Capacité totale des bennes d'une tournée (contrôle E1 de la saisie d'avancement). */
    public double capaciteBennes(Long tourneeId) {
        return ressourcesDeLaTournee(tourneeId).stream()
                .filter(r -> r instanceof Benne)
                .mapToDouble(r -> ((Benne) r).getCapaciteKg())
                .sum();
    }

    // ------------------------------------------------------------ indisponibilités et impact (2.4.14)

    /** Toutes les affectations (calendrier des ressources). */
    public List<Affectation> toutesLesAffectations() {
        return affectations.lister();
    }

    /** Toutes les périodes d'indisponibilité (calendrier des ressources). */
    public List<Disponibilite> toutesLesIndisponibilites() {
        return disponibilites.lister();
    }

    /** Historique des affectations d'une ressource (la plus récente d'abord). */
    public List<Affectation> affectationsDe(Long ressourceId) {
        return affectations.rechercherParRessource(ressourceId).stream()
                .sorted((a, b) -> b.getDateDebut().compareTo(a.getDateDebut()))
                .toList();
    }

    public List<Disponibilite> indisponibilitesDe(Long ressourceId) {
        return disponibilites.rechercherParRessource(ressourceId);
    }

    /** E2 : affectations actives de la ressource qui touchent la période [debut ; fin]. */
    public List<Affectation> affectationsTouchees(Long ressourceId, LocalDate debut, LocalDate fin) {
        return affectations.rechercherParRessource(ressourceId).stream()
                .filter(Affectation::estActive)
                .filter(a -> !a.getDateDebut().isAfter(fin) && !a.getDateFin().isBefore(debut))
                .toList();
    }

    /**
     * E2 : la ressource disparaît (panne, absence, suppression) sur une période.
     * Refusé si une tournée EN COURS l'utilise ; sinon, après confirmation, elle est retirée des tournées
     * planifiées (affectations « Annulées ») et le responsable de collecte doit réaffecter.
     */
    public void retirerDesTournees(Ressource r, LocalDate debut, LocalDate fin, boolean confirmer) {
        List<Affectation> touchees = affectationsTouchees(r.getId(), debut, fin);
        if (touchees.isEmpty()) {
            return;
        }
        if (touchees.stream().anyMatch(a -> a.getStatut() == StatutAffectation.EN_COURS)) {
            throw new RegleMetierException(r.getNom() + " est utilisé par une tournée en cours.");
        }
        List<Long> tourneeIds = touchees.stream().map(Affectation::getTourneeId).distinct().toList();
        if (!confirmer) {
            throw new ConfirmationRequiseException(List.of(r.getNom() + " est affecté à : "
                    + tourneeIds.stream().map(id -> "tournée n°" + id).collect(Collectors.joining(", "))
                    + ". La ressource sera retirée de ces tournées."));
        }
        touchees.forEach(a -> {
            a.annuler();
            affectations.enregistrer(a);
        });
        tourneeIds.forEach(id -> notifications.notifierProfil("ResponsableCollecte", r.getNom()
                + " n'est plus disponible pour la tournée n°" + id + " : merci de réaffecter une ressource."));
    }

    /** A2 : déclarer une indisponibilité temporaire (panne, absence). */
    public Disponibilite declarerIndisponibilite(Long ressourceId, LocalDate debut, LocalDate fin, String motif,
                                                 boolean confirmer) {
        if (debut == null || fin == null) {
            throw new RegleMetierException("Indiquez le début et la fin de la période.");
        }
        if (debut.isBefore(LocalDate.now(horloge))) {
            throw new RegleMetierException("La date de début ne peut pas être passée.");
        }
        Ressource r = ressource(ressourceId);
        Disponibilite d = new Disponibilite(ressourceId, debut, fin, motif);   // contrôle fin ≥ début et motif
        retirerDesTournees(r, debut, fin, confirmer);
        disponibilites.enregistrer(d);
        majStatutSelonIndisponibilite(r);
        return d;
    }

    /** Lever une indisponibilité : la ressource redevient planifiable sur cette période. */
    public void leverIndisponibilite(Long disponibiliteId) {
        Disponibilite d = disponibilites.trouverParId(disponibiliteId)
                .orElseThrow(() -> new ObjetIntrouvableException("Indisponibilité", disponibiliteId));
        disponibilites.supprimer(disponibiliteId);
        majStatutSelonIndisponibilite(ressource(d.getRessourceId()));
    }

    /** Supprime les périodes d'une ressource retirée du référentiel. */
    public void supprimerIndisponibilites(Long ressourceId) {
        disponibilites.rechercherParRessource(ressourceId).forEach(d -> disponibilites.supprimer(d.getId()));
    }

    /**
     * Le statut suit les périodes qui couvrent aujourd'hui, en respectant les diagrammes :
     * un ouvrier passe « Indisponible » (fig. 3.14), un matériel « En maintenance » (fig. 3.15).
     */
    public void majStatutSelonIndisponibilite(Ressource r) {
        LocalDate aujourdhui = LocalDate.now(horloge);
        boolean couvert = disponibilites.rechercherParRessource(r.getId()).stream().anyMatch(d -> d.couvre(aujourdhui));
        StatutRessource bloque = r instanceof Ouvrier ? StatutRessource.INDISPONIBLE : StatutRessource.EN_MAINTENANCE;
        StatutRessource statut = r.getStatut();
        if (couvert && (statut == StatutRessource.DISPONIBLE || statut == StatutRessource.AFFECTE)) {
            r.setStatut(bloque);
        } else if (!couvert && statut == bloque) {
            r.setStatut(StatutRessource.DISPONIBLE);
            if (affectations.rechercherParRessource(r.getId()).stream().anyMatch(Affectation::estActive)) {
                r.affecter();
            }
        }
        ressources.enregistrer(r);
    }
}
