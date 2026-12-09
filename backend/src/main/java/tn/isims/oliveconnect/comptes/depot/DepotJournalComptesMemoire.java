package tn.isims.oliveconnect.comptes.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.DepotMemoire;
import tn.isims.oliveconnect.comptes.modele.JournalComptes;

/** Réalisation en mémoire de DepotJournalComptes (provisoire, remplacée par BaseX à l'étape 8). */
@Repository
public class DepotJournalComptesMemoire extends DepotMemoire<JournalComptes> implements DepotJournalComptes {
}
