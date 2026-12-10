package tn.isims.oliveconnect.notifications.depot;

import java.util.List;
import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.notifications.modele.Notification;

/**
 * Réalisation BaseX de DepotNotifications (étape 8).
 * Un document par objet dans le dossier « notifications » de la base : {@code <notification>}.
 */
@Repository
public class DepotNotificationsBaseX extends DepotBaseX<Notification> implements DepotNotifications {

    public DepotNotificationsBaseX(BaseOliveConnect base) {
        super(base, "notifications", Notification.class, "notification");
    }

    /** XQuery : db:get('oliveconnect', 'notifications')/*[oc:destinataireId = $valeur] */
    @Override
    public List<Notification> rechercherParDestinataire(Long destinataireId) {
        return rechercher("oc:destinataireId = $valeur", destinataireId);
    }
}
