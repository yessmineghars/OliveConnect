package tn.isims.oliveconnect.collectes.api;

import java.util.List;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.SuiviTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.pressoirs.service.BenneAReceptionner;
import tn.isims.oliveconnect.ressources.modele.Ressource;

/** Fiche complète d'une tournée (A3 de 2.4.9) : récoltes, ressources, historique et réceptions des bennes. */
public record DetailTournee(Tournee tournee, List<Recolte> recoltes, List<Ressource> ressources,
                            List<SuiviTournee> historique, List<BenneAReceptionner> bennes) {
}
