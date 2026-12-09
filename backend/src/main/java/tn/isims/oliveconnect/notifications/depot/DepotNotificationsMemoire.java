package tn.isims.oliveconnect.notifications.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.notifications.modele.Notification;

/** Réalisation en mémoire de DepotNotifications (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotNotificationsMemoire extends DepotMemoire<Notification> implements DepotNotifications {
}
