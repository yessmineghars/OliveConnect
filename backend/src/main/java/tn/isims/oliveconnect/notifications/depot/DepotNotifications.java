package tn.isims.oliveconnect.notifications.depot;

import java.util.List;
import tn.isims.oliveconnect.commun.Depot;
import tn.isims.oliveconnect.notifications.modele.Notification;

/**
 * Dépôt des notifications.
 * Les recherches sont seulement déclarées ici (QUOI chercher) ;
 * DepotNotificationsBaseX les écrit en XQuery (COMMENT chercher).
 */
public interface DepotNotifications extends Depot<Notification> {

    /** Notifications reçues par un utilisateur. */
    List<Notification> rechercherParDestinataire(Long destinataireId);
}
