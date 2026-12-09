package tn.isims.oliveconnect.signalements.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltes;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.TypeRecolte;
import tn.isims.oliveconnect.commun.ConflitException;
import tn.isims.oliveconnect.commun.Geographie;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.signalements.depot.DepotSignalements;
import tn.isims.oliveconnect.signalements.depot.DepotSuivisSignalement;
import tn.isims.oliveconnect.signalements.modele.DecisionAlerte;
import tn.isims.oliveconnect.signalements.modele.Signalement;
import tn.isims.oliveconnect.signalements.modele.StatutSignalement;
import tn.isims.oliveconnect.signalements.modele.SuiviSignalement;
import tn.isims.oliveconnect.vergers.modele.Verger;
import tn.isims.oliveconnect.vergers.service.GestionnaireVergers;

/**
 * ⚠ Classe de contrôle ajoutée : alertes terrain (UML : Signalement).
 * Fiche 2.4.5 « Signaler une alerte » (agriculteur) et 2.4.12 « Traiter une alerte » (responsable de collecte).
 */
@Service
public class GestionnaireSignalements {

    /** E1 de 2.4.5 : la position doit être à moins de 3 km du verger. */
    public static final double RAYON_VERGER_KM = 3;

    private final DepotSignalements signalements;
    private final DepotSuivisSignalement suivis;
    private final DepotRecoltes recoltes;
    private final DepotUtilisateurs utilisateurs;
    private final GestionnaireVergers gestionnaireVergers;
    private final GestionnaireNotifications notifications;
    private final Clock horloge;

    public GestionnaireSignalements(DepotSignalements signalements, DepotSuivisSignalement suivis,
                                    DepotRecoltes recoltes, DepotUtilisateurs utilisateurs,
                                    GestionnaireVergers gestionnaireVergers, GestionnaireNotifications notifications,
                                    Clock horloge) {
        this.signalements = signalements;
        this.suivis = suivis;
        this.recoltes = recoltes;
        this.utilisateurs = utilisateurs;
        this.gestionnaireVergers = gestionnaireVergers;
        this.notifications = notifications;
        this.horloge = horloge;
    }

    // ------------------------------------------------------------ signaler (2.4.5)

    /**
     * Crée une alerte. E1 : position dans le verger ; A2 : photo facultative (image) ;
     * E2 : une alerte du même type déjà ouverte sur ce verger → conflit, ou complément si l'agriculteur l'accepte.
     */
    public Signalement signaler(Long agriculteurId, DonneesSignalement d) {
        Verger v = gestionnaireVergers.vergerDeLAgriculteur(d.vergerId(), agriculteurId);
        double distance = Geographie.distanceKm(d.latitude(), d.longitude(), v.getLatitude(), v.getLongitude());
        if (distance > RAYON_VERGER_KM) {
            throw new RegleMetierException(String.format("Position hors du verger (à %.1f km).", distance));
        }
        if (d.photo() != null && !d.photo().startsWith("data:image/")) {
            throw new RegleMetierException("Le fichier joint doit être une image.");
        }
        LocalDateTime maintenant = LocalDateTime.now(horloge);

        Optional<Signalement> existante = signalements.lister().stream()
                .filter(s -> s.getVergerId().equals(v.getId()) && s.getType().equals(d.type()) && s.estOuverte())
                .findFirst();
        if (existante.isPresent()) {
            Signalement s = existante.get();
            if (!d.completerSiExistante()) {
                throw new ConflitException("Une alerte « " + d.type() + " » est déjà ouverte pour " + v.getNom()
                        + ". Voulez-vous la compléter ?", s.getId());
            }
            SuiviSignalement complement = new SuiviSignalement(s.getId(), maintenant,
                    "Complément de l'agriculteur : " + d.description(), s.getStatut());
            complement.setPhoto(d.photo());
            suivis.enregistrer(complement);
            notifications.notifierProfil("ResponsableCollecte", "Alerte « " + d.type() + " » complétée : " + v.getNom() + ".");
            return s;
        }

        Signalement s = new Signalement(v.getId(), agriculteurId, maintenant, d.type(), d.description(), d.gravite(),
                d.latitude(), d.longitude(), d.photo());
        signalements.enregistrer(s);
        notifications.notifierProfil("ResponsableCollecte", "Nouvelle alerte « " + d.type() + " » : " + v.getNom() + ".");
        return s;
    }

    public List<Signalement> mesAlertes(Long agriculteurId) {
        return plusRecentesDAbord(signalements.rechercherParAgriculteur(agriculteurId));
    }

    // ------------------------------------------------------------ traiter (2.4.12)

    /** Toutes les alertes, les plus récentes d'abord. */
    public List<Signalement> toutes() {
        return plusRecentesDAbord(signalements.lister());
    }

    public Signalement consulter(Long id) {
        return signalements.trouverParId(id).orElseThrow(() -> new ObjetIntrouvableException("Alerte", id));
    }

    /** UML : consulterHistorique — les traitements et compléments de l'alerte. */
    public List<SuiviSignalement> historique(Long signalementId) {
        return suivis.consulterHistorique(signalementId);
    }

    /** Prise en charge : l'alerte passe « En cours » et est attribuée (E1 : pas déjà prise par un autre). */
    public Signalement prendreEnCharge(Long signalementId, Long responsableId) {
        Signalement s = consulter(signalementId);
        suivis.enregistrer(s.prendreEnCharge(responsableId, nomComplet(responsableId), LocalDateTime.now(horloge)));
        return signalements.enregistrer(s);
    }

    /**
     * UML : traiter(decision). E2 : décision et commentaire obligatoires.
     * A1 récolte urgente, A2 précisions (l'alerte reste « En cours »), A3 notification facultative.
     */
    public Signalement decider(Long signalementId, Long responsableId, DonneesDecision d) {
        if (d.decision() == null) {
            throw new RegleMetierException("Choisissez une décision.");
        }
        if (d.commentaire() == null || d.commentaire().isBlank()) {
            throw new RegleMetierException("Le commentaire est obligatoire.");
        }
        Signalement s = consulter(signalementId);
        if (s.getResponsableId() != null && !s.getResponsableId().equals(responsableId)) {
            throw new RegleMetierException("Alerte prise en charge par un autre responsable.");
        }
        if (s.getStatut() == StatutSignalement.NOUVELLE && d.decision() != DecisionAlerte.REJET) {
            prendreEnCharge(signalementId, responsableId);      // une décision commence par la prise en charge
            s = consulter(signalementId);                         // relu : son statut a changé
        }
        Verger v = gestionnaireVergers.consulter(s.getVergerId());
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        String commentaire = d.commentaire().trim();
        String message;

        switch (d.decision()) {
            case RECOLTE_URGENTE -> {
                if (d.quantiteKg() == null || d.quantiteKg() <= 0) {
                    throw new RegleMetierException("Indiquez la quantité estimée de la récolte urgente.");
                }
                Recolte r = new Recolte(v.getId(), s.getAgriculteurId(), TypeRecolte.URGENTE, v.getVariete(),
                        d.quantiteKg(), LocalDate.now(horloge), "Alerte : " + s.getType(), maintenant);
                r.valider(maintenant);                            // déjà acceptée : prête à planifier
                recoltes.enregistrer(r);
                suivis.enregistrer(s.traiter(d.decision().name(), "Récolte urgente programmée : " + commentaire, false, maintenant));
                message = "Suite à votre alerte, une récolte urgente est programmée sur " + v.getNom() + ".";
            }
            case PRECISION -> {
                suivis.enregistrer(s.setStatut(StatutSignalement.EN_COURS, "Précisions demandées : " + commentaire, maintenant));
                signalements.enregistrer(s);
                notifications.notifier(s.getAgriculteurId(), "Précisions demandées sur votre alerte « " + s.getType()
                        + " » (" + v.getNom() + ") : " + commentaire);     // toujours envoyée
                return s;
            }
            case REJET -> {
                suivis.enregistrer(s.traiter(d.decision().name(), "Rejet : " + commentaire, true, maintenant));
                message = "Votre alerte « " + s.getType() + " » (" + v.getNom() + ") a été rejetée : " + commentaire;
            }
            default -> {
                suivis.enregistrer(s.traiter(d.decision().name(), "Intervention : " + commentaire, false, maintenant));
                message = "Votre alerte « " + s.getType() + " » (" + v.getNom() + ") a été traitée : " + commentaire;
            }
        }
        if (s.getResponsableId() == null) {
            s.setResponsableId(responsableId);
        }
        signalements.enregistrer(s);
        if (d.notifier()) {                                       // « extend » Envoyer des notifications (A3)
            notifications.notifier(s.getAgriculteurId(), message);
        }
        return s;
    }

    // ------------------------------------------------------------ outils

    private String nomComplet(Long utilisateurId) {
        return utilisateurs.trouverParId(utilisateurId)
                .map(u -> u.getPrenom() + " " + u.getNom())
                .orElse("responsable n°" + utilisateurId);
    }

    private static List<Signalement> plusRecentesDAbord(List<Signalement> liste) {
        return liste.stream().sorted(Comparator.comparing(Signalement::getDateSignalement).reversed()).toList();
    }
}
