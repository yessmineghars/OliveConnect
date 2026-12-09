package tn.isims.oliveconnect.notifications.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.notifications.modele.Notification;

/**
 * Dépôt des notifications.
 * Les recherches sont écrites une fois ici (méthodes « default ») ;
 * la version BaseX (étape 8) pourra les réécrire en XQuery.
 */
public interface DepotNotifications extends Depot<Notification> {

    /** Notifications reçues par un utilisateur. */
    default List<Notification> rechercherParDestinataire(Long destinataireId) {
        return filtrer(n -> destinataireId.equals(n.getDestinataireId()));
    }
}
