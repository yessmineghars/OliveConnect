package tn.isims.oliveconnect.collectes.api;

import java.util.List;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.SuiviTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;

/**
 * Une tournée vue par un AGRICULTEUR (fiche 2.4.7 « Suivre une tournée ») :
 * seulement SES récoltes, la dernière étape, le pressoir, le chef d'équipe et le bilan au pressoir.
 */
public record TourneeAgriculteur(Tournee tournee, String pressoir, String chefEquipe, List<Recolte> mesRecoltes,
                                 SuiviTournee derniereEtape, List<ReceptionOlives> bilan) {
}
