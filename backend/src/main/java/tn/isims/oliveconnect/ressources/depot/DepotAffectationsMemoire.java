package tn.isims.oliveconnect.ressources.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.ressources.modele.Affectation;

/** Réalisation en mémoire de DepotAffectations (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotAffectationsMemoire extends DepotMemoire<Affectation> implements DepotAffectations {
}
