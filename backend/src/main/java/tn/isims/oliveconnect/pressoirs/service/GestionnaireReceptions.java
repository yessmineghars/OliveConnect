package tn.isims.oliveconnect.pressoirs.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.collectes.depot.DepotTournees;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.collectes.service.GestionnaireSuivi;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.ConflitException;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.ResponsablePressoir;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.pressoirs.depot.DepotReceptions;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.service.GestionnaireAffectations;

/**
 * Classe de contrôle GestionnaireReceptions (rapport) — fiche 2.4.15 « Réceptionner les olives ».
 * Quand toutes les bennes d'une tournée en cours sont reçues, la tournée est terminée
 * (« Réceptionnée » dans la fiche = TERMINEE dans le diagramme 3.12).
 */
@Service
public class GestionnaireReceptions {

    private final DepotReceptions receptions;
    private final DepotTournees tournees;
    private final DepotUtilisateurs utilisateurs;
    private final GestionnairePressoirs pressoirs;
    private final GestionnaireAffectations affectations;
    private final GestionnaireSuivi suivi;
    private final GestionnaireNotifications notifications;
    private final Clock horloge;

    public GestionnaireReceptions(DepotReceptions receptions, DepotTournees tournees, DepotUtilisateurs utilisateurs,
                                  GestionnairePressoirs pressoirs, GestionnaireAffectations affectations,
                                  GestionnaireSuivi suivi, GestionnaireNotifications notifications, Clock horloge) {
        this.receptions = receptions;
        this.tournees = tournees;
        this.utilisateurs = utilisateurs;
        this.pressoirs = pressoirs;
        this.affectations = affectations;
        this.suivi = suivi;
        this.notifications = notifications;
        this.horloge = horloge;
    }

    /** Le pressoir dont l'utilisateur est responsable (sinon : accès refusé). */
    public Pressoir monPressoir(Long responsablePressoirId) {
        return utilisateurs.trouverParId(responsablePressoirId)
                .filter(u -> u instanceof ResponsablePressoir)
                .map(u -> pressoirs.consulter(((ResponsablePressoir) u).getPressoirId()))
                .orElseThrow(() -> new AccesRefuseException("Réservé aux responsables de pressoir."));
    }

    /** Les bennes d'une tournée et leur réception éventuelle. */
    public List<BenneAReceptionner> bennesDeTournee(Long tourneeId) {
        List<ReceptionOlives> recues = receptions.rechercherParTournee(tourneeId);
        return affectations.ressourcesDeLaTournee(tourneeId).stream()
                .filter(r -> r instanceof Benne)
                .map(r -> new BenneAReceptionner((Benne) r, recues.stream()
                        .filter(x -> r.getId().equals(x.getBenneId())).findFirst().orElse(null)))
                .toList();
    }

    /** Tournées attendues : en route vers mon pressoir, ou terminées avec des bennes pas encore reçues. */
    public List<Tournee> tourneesAttendues(Long responsablePressoirId) {
        Long pressoirId = monPressoir(responsablePressoirId).getId();
        return tournees.lister().stream()
                .filter(t -> pressoirId.equals(t.getPressoirId()))
                .filter(t -> t.getStatut() == StatutTournee.EN_COURS || (t.getStatut() == StatutTournee.TERMINEE
                        && bennesDeTournee(t.getId()).stream().anyMatch(b -> !b.recue())))
                .sorted(Comparator.comparing(Tournee::getDate))
                .toList();
    }

    /** Historique des réceptions du pressoir, la plus récente d'abord. */
    public List<ReceptionOlives> historique(Long responsablePressoirId) {
        return receptions.rechercherParPressoir(monPressoir(responsablePressoirId).getId()).stream()
                .sorted(Comparator.comparing(ReceptionOlives::getDateReception).reversed())
                .toList();
    }

    /** Bon de réception. */
    public ReceptionOlives consulter(Long id) {
        return receptions.trouverParId(id).orElseThrow(() -> new ObjetIntrouvableException("Réception", id));
    }

    /**
     * UML : creer(idBenne, idPressoir, poids, qualite). Contrôles : la tournée va vers MON pressoir,
     * la benne fait partie de la tournée et n'est pas déjà reçue, poids cohérent (≤ capacité de la benne),
     * commentaire obligatoire si non conforme (A2 : le responsable de collecte est prévenu).
     */
    public ReceptionOlives receptionner(Long responsablePressoirId, DonneesReception d) {
        Pressoir p = monPressoir(responsablePressoirId);
        Tournee t = tournees.trouverParId(d.tourneeId())
                .orElseThrow(() -> new ObjetIntrouvableException("Tournée", d.tourneeId()));
        if (!p.getId().equals(t.getPressoirId())) {
            throw new AccesRefuseException("Cette tournée n'est pas destinée à votre pressoir.");
        }
        if (t.getStatut() != StatutTournee.EN_COURS && t.getStatut() != StatutTournee.TERMINEE) {
            throw new RegleMetierException("La tournée n'est pas en route vers le pressoir.");
        }
        BenneAReceptionner b = bennesDeTournee(t.getId()).stream()
                .filter(x -> x.benne().getId().equals(d.benneId())).findFirst()
                .orElseThrow(() -> new RegleMetierException("Cette benne ne fait pas partie de la tournée."));
        if (b.recue()) {
            throw new ConflitException("Cette benne a déjà été réceptionnée.", b.reception().getId());
        }

        ReceptionOlives r = new ReceptionOlives(t.getId(), b.benne(), p.getId(), responsablePressoirId,
                LocalDateTime.now(horloge), d.poids(), d.qualite(), d.etatSanitaire(), d.tauxImpuretes(),
                d.conforme(), d.commentaire());
        receptions.enregistrer(r);
        double capacite = d.nouvelleCapaciteKg() != null ? d.nouvelleCapaciteKg()
                : Math.max(0, p.getCapaciteDisponible() - d.poids());
        pressoirs.mettreAJourCapacite(p.getId(), capacite);

        if (!d.conforme()) {
            notifications.notifierProfil("ResponsableCollecte", "Réception NON CONFORME au " + p.getNom()
                    + " (tournée n°" + t.getId() + ", " + b.benne().getNom() + ") : " + d.commentaire());
        }
        // Toutes les bennes reçues : la tournée est terminée (« Réceptionnée »)
        if (t.getStatut() == StatutTournee.EN_COURS && bennesDeTournee(t.getId()).stream().allMatch(BenneAReceptionner::recue)) {
            suivi.terminer(t.getId(), null);
        }
        return r;
    }

    /** Le responsable met à jour la capacité de traitement de son pressoir. */
    public Pressoir mettreAJourCapacite(Long responsablePressoirId, double capaciteKg) {
        return pressoirs.mettreAJourCapacite(monPressoir(responsablePressoirId).getId(), capaciteKg);
    }
}
