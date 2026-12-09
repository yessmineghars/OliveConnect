package tn.isims.oliveconnect.notifications.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.notifications.modele.Notification;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;

/** API des notifications de l'utilisateur connecté (la cloche). */
@RestController
@RequestMapping("/api/notifications")
public class ControleurNotifications {

    /** Réponse { "nombre": 3 }. */
    public record Compteur(long nombre) {
    }

    private final GestionnaireNotifications notifications;
    private final UtilisateurCourant courant;

    public ControleurNotifications(GestionnaireNotifications notifications, UtilisateurCourant courant) {
        this.notifications = notifications;
        this.courant = courant;
    }

    @GetMapping
    public List<Notification> mesNotifications() {
        return notifications.mesNotifications(courant.id());
    }

    @GetMapping("/non-lues")
    public Compteur nombreNonLues() {
        return new Compteur(notifications.nombreNonLues(courant.id()));
    }

    @PostMapping("/{id}/lue")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marquerLue(@PathVariable Long id) {
        notifications.marquerLue(id, courant.id());
    }

    @PostMapping("/lues")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marquerToutesLues() {
        notifications.marquerToutesLues(courant.id());
    }
}
