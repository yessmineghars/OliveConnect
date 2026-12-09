package tn.isims.oliveconnect.collectes.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.collectes.depot.DepotDemandesModification;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltes;
import tn.isims.oliveconnect.collectes.depot.DepotTournees;
import tn.isims.oliveconnect.collectes.modele.DemandeModification;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.TypeDemandeModification;
import tn.isims.oliveconnect.collectes.modele.TypeRecolte;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.ConflitException;
import tn.isims.oliveconnect.commun.Formats;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.vergers.modele.Verger;
import tn.isims.oliveconnect.vergers.service.GestionnaireVergers;

/**
 * Classe de contrôle GestionnaireRecoltes (rapport) — côté agriculteur :
 * déclarer une récolte (fiche 2.4.4), la suivre, demander sa modification ou son annulation (fiche 2.4.6).
 */
@Service
public class GestionnaireRecoltes {

    private final DepotRecoltes recoltes;
    private final DepotTournees tournees;
    private final DepotDemandesModification demandesModification;
    private final GestionnaireVergers gestionnaireVergers;
    private final GestionnaireNotifications notifications;
    private final Clock horloge;

    public GestionnaireRecoltes(DepotRecoltes recoltes, DepotTournees tournees,
                                DepotDemandesModification demandesModification, GestionnaireVergers gestionnaireVergers,
                                GestionnaireNotifications notifications, Clock horloge) {
        this.recoltes = recoltes;
        this.tournees = tournees;
        this.demandesModification = demandesModification;
        this.gestionnaireVergers = gestionnaireVergers;
        this.notifications = notifications;
        this.horloge = horloge;
    }

    // ------------------------------------------------------------ déclarer (2.4.4)

    /**
     * Déclare une récolte. Règles :
     * le verger appartient à l'agriculteur ; urgente = dès aujourd'hui ; date non passée ;
     * E2 : pas deux demandes en attente pour le même verger à la même date.
     */
    public Recolte declarer(Long agriculteurId, DonneesDeclaration d) {
        Verger verger = gestionnaireVergers.vergerDeLAgriculteur(d.vergerId(), agriculteurId);
        LocalDate aujourdhui = LocalDate.now(horloge);
        boolean urgente = d.type() == TypeRecolte.URGENTE;
        LocalDate date = urgente ? aujourdhui : d.dateSouhaitee();
        if (date == null) {
            throw new RegleMetierException("La date souhaitée est obligatoire.");
        }
        if (date.isBefore(aujourdhui)) {
            throw new RegleMetierException("La date souhaitée ne peut pas être antérieure à aujourd'hui.");
        }
        Optional<Recolte> doublon = recoltes.rechercherParVerger(verger.getId()).stream()
                .filter(r -> r.getStatut() == StatutRecolte.EN_ATTENTE && date.equals(r.getDateSouhaitee()))
                .findFirst();
        if (doublon.isPresent()) {
            throw new ConflitException("Une demande est déjà en attente pour " + verger.getNom()
                    + " le " + Formats.date(date) + ".", doublon.get().getId());
        }

        Recolte r = new Recolte(verger.getId(), agriculteurId, d.type(), d.variete(), d.quantiteEstimee(),
                date, d.motifUrgence(), LocalDateTime.now(horloge));
        recoltes.enregistrer(r);
        notifications.notifierProfil("ResponsableCollecte", urgente
                ? "Nouvelle récolte URGENTE déclarée : " + verger.getNom() + " (" + d.motifUrgence() + ")."
                : "Nouvelle demande de récolte : " + verger.getNom() + ", souhaitée le " + Formats.date(date) + ".");
        return r;
    }

    // ------------------------------------------------------------ suivre

    /** Toutes les récoltes, ou celles d'un statut (ex. VALIDEE pour la planification). */
    public List<Recolte> lister(StatutRecolte statut) {
        return statut == null ? recoltes.lister() : recoltes.rechercherParStatut(statut);
    }

    /** Les récoltes regroupées dans une tournée. */
    public List<Recolte> recoltesDeLaTournee(Long tourneeId) {
        return recoltes.rechercherParTournee(tourneeId);
    }

    public List<Recolte> mesRecoltes(Long agriculteurId) {
        return recoltes.rechercherParAgriculteur(agriculteurId);
    }

    public Recolte consulter(Long id) {
        return recoltes.trouverParId(id).orElseThrow(() -> new ObjetIntrouvableException("Récolte", id));
    }

    /** Une récolte qui doit avoir été déclarée par cet agriculteur. */
    public Recolte recolteDeLAgriculteur(Long id, Long agriculteurId) {
        Recolte r = consulter(id);
        if (!r.getAgriculteurId().equals(agriculteurId)) {
            throw new AccesRefuseException("Cette récolte ne vous appartient pas.");
        }
        return r;
    }

    /** Historique des demandes de modification / d'annulation d'une récolte. */
    public List<DemandeModification> demandesDeLaRecolte(Long recolteId, Long agriculteurId) {
        recolteDeLAgriculteur(recolteId, agriculteurId);
        return demandesModification.rechercherParRecolte(recolteId);
    }

    // ------------------------------------------------------------ modifier / annuler (2.4.6)

    /**
     * Raison pour laquelle aucune demande n'est plus possible, ou « vide » si c'est encore possible.
     * E1 : plus rien après le démarrage de la tournée ; une seule demande en attente à la fois.
     */
    public Optional<String> raisonRefusDemande(Recolte r) {
        if (r.getStatut().estFinal()) {
            return Optional.of("La récolte est « " + r.getStatut() + " » : plus aucune demande possible.");
        }
        boolean tourneeDemarree = r.getTourneeId() != null && tournees.trouverParId(r.getTourneeId())
                .map(t -> t.getStatut() != StatutTournee.PLANIFIEE).orElse(false);
        if (!r.estModifiable() || tourneeDemarree) {
            return Optional.of("La tournée a déjà démarré : la modification ou l'annulation n'est plus possible.");
        }
        boolean dejaUne = demandesModification.rechercherParRecolte(r.getId()).stream()
                .anyMatch(dm -> dm.getStatut() == StatutDemande.EN_ATTENTE);
        if (dejaUne) {
            return Optional.of("Une demande est déjà en cours d'examen pour cette récolte.");
        }
        return Optional.empty();
    }

    public DemandeModification demanderModification(Long recolteId, Long agriculteurId, LocalDate nouvelleDate,
                                                    Double nouvelleQuantite, String motif) {
        if (nouvelleDate != null && nouvelleDate.isBefore(LocalDate.now(horloge))) {
            throw new RegleMetierException("La date ne peut pas être dans le passé.");
        }
        return enregistrerDemande(recolteId, agriculteurId, TypeDemandeModification.MODIFICATION,
                motif, nouvelleDate, nouvelleQuantite);
    }

    public DemandeModification demanderAnnulation(Long recolteId, Long agriculteurId, String motif) {
        return enregistrerDemande(recolteId, agriculteurId, TypeDemandeModification.ANNULATION, motif, null, null);
    }

    private DemandeModification enregistrerDemande(Long recolteId, Long agriculteurId, TypeDemandeModification type,
                                                   String motif, LocalDate nouvelleDate, Double nouvelleQuantite) {
        Recolte r = recolteDeLAgriculteur(recolteId, agriculteurId);
        raisonRefusDemande(r).ifPresent(raison -> {
            throw new RegleMetierException(raison);
        });
        DemandeModification dm = new DemandeModification(recolteId, agriculteurId, type, motif,
                nouvelleDate, nouvelleQuantite, LocalDateTime.now(horloge));
        demandesModification.enregistrer(dm);
        String nomVerger = gestionnaireVergers.consulter(r.getVergerId()).getNom();
        notifications.notifierProfil("ResponsableCollecte", (type == TypeDemandeModification.ANNULATION
                ? "Demande d'annulation de récolte : " : "Demande de modification de récolte : ") + nomVerger + ".");
        return dm;
    }
}
