package tn.isims.oliveconnect.comptes.depot;

import org.springframework.stereotype.Repository;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.commun.DepotBaseX;
import tn.isims.oliveconnect.comptes.modele.JournalComptes;

/**
 * Réalisation BaseX de DepotJournalComptes (étape 8).
 * Un document par objet dans le dossier « journalComptes » de la base : {@code <journalComptes>}.
 */
@Repository
public class DepotJournalComptesBaseX extends DepotBaseX<JournalComptes> implements DepotJournalComptes {

    public DepotJournalComptesBaseX(BaseOliveConnect base) {
        super(base, "journalComptes", JournalComptes.class, "journalComptes");
    }
}
