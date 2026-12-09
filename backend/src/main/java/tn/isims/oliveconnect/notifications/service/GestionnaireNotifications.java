package tn.isims.oliveconnect.notifications.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.notifications.depot.DepotNotifications;
import tn.isims.oliveconnect.notifications.modele.Notification;

/**
 * ⚠ Classe de contrôle ajoutée : envoi et lecture des notifications
 * (« extend » Envoyer des notifications). Elles restent dans l'application (décision 8).
 */
@Service
public class GestionnaireNotifications {

    private final DepotNotifications notifications;
    private final DepotUtilisateurs utilisateurs;
    private final Clock horloge;

    public GestionnaireNotifications(DepotNotifications notifications, DepotUtilisateurs utilisateurs, Clock horloge) {
        this.notifications = notifications;
        this.utilisateurs = utilisateurs;
        this.horloge = horloge;
    }

    /** Envoie un message à un utilisateur. */
    public Notification notifier(Long destinataireId, String message) {
        return notifications.enregistrer(new Notification(destinataireId, message, LocalDateTime.now(horloge)));
    }

    /** Envoie un message à tous les comptes actifs d'un profil (ex. tous les responsables de collecte). */
    public void notifierProfil(String profil, String message) {
        utilisateurs.rechercherParProfil(profil).stream()
                .filter(Utilisateur::isActif)
                .forEach(u -> notifier(u.getId(), message));
    }

    /** Les notifications d'un utilisateur, la plus récente en premier. */
    public List<Notification> mesNotifications(Long utilisateurId) {
        return notifications.rechercherParDestinataire(utilisateurId).stream()
                .sorted(Comparator.comparing(Notification::getDateEnvoi).reversed())
                .toList();
    }

    /** Nombre de notifications pas encore lues (le chiffre sur la cloche). */
    public long nombreNonLues(Long utilisateurId) {
        return notifications.rechercherParDestinataire(utilisateurId).stream().filter(n -> !n.isLue()).count();
    }

    /** Marque une notification comme lue ; seul son destinataire peut le faire. */
    public void marquerLue(Long notificationId, Long utilisateurId) {
        Notification n = notifications.trouverParId(notificationId)
                .orElseThrow(() -> new ObjetIntrouvableException("Notification", notificationId));
        if (!n.getDestinataireId().equals(utilisateurId)) {
            throw new AccesRefuseException("Cette notification ne vous est pas destinée.");
        }
        n.marquerLue();
        notifications.enregistrer(n);
    }

    /** Marque toutes les notifications de l'utilisateur comme lues. */
    public void marquerToutesLues(Long utilisateurId) {
        notifications.rechercherParDestinataire(utilisateurId).forEach(n -> {
            n.marquerLue();
            notifications.enregistrer(n);
        });
    }
}
