package tn.isims.oliveconnect.vergers.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltes;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.vergers.depot.DepotVergers;
import tn.isims.oliveconnect.vergers.modele.Verger;

/** ⚠ Classe de contrôle ajoutée : gestion des vergers par l'agriculteur (fiche 2.4.3). */
@Service
public class GestionnaireVergers {

    private final DepotVergers vergers;
    private final DepotRecoltes recoltes;
    private final Clock horloge;

    public GestionnaireVergers(DepotVergers vergers, DepotRecoltes recoltes, Clock horloge) {
        this.vergers = vergers;
        this.recoltes = recoltes;
        this.horloge = horloge;
    }

    /** Tous les vergers (carte de la coopérative). */
    public List<Verger> listerTous() {
        return vergers.lister();
    }

    /** Les vergers d'un agriculteur. */
    public List<Verger> mesVergers(Long agriculteurId) {
        return vergers.rechercherParAgriculteur(agriculteurId);
    }

    /** Un verger, quel que soit son propriétaire (responsables de la coopérative). */
    public Verger consulter(Long id) {
        return vergers.trouverParId(id).orElseThrow(() -> new ObjetIntrouvableException("Verger", id));
    }

    /** Un verger qui doit appartenir à cet agriculteur (sinon : accès refusé). */
    public Verger vergerDeLAgriculteur(Long id, Long agriculteurId) {
        Verger v = consulter(id);
        if (!v.getAgriculteurId().equals(agriculteurId)) {
            throw new AccesRefuseException("Ce verger ne vous appartient pas.");
        }
        return v;
    }

    /** Ajout : le verger part « immature » et « non récolté ». */
    public Verger ajouter(Long agriculteurId, DonneesVerger d) {
        Verger v = new Verger(d.nom(), d.localisation(), d.surface(), d.nombreArbres(), d.variete(),
                d.latitude(), d.longitude(), agriculteurId);
        v.setDateMiseAJour(LocalDateTime.now(horloge));
        return vergers.enregistrer(v);
    }

    public Verger modifier(Long id, Long agriculteurId, DonneesVerger d) {
        Verger v = vergerDeLAgriculteur(id, agriculteurId);
        v.modifierInformations(d.nom(), d.localisation(), d.surface(), d.nombreArbres(), d.variete(),
                d.latitude(), d.longitude(), LocalDateTime.now(horloge));
        return vergers.enregistrer(v);
    }

    /** E2 : suppression refusée si une récolte du verger est encore en traitement (pas dans un état final). */
    public void supprimer(Long id, Long agriculteurId) {
        Verger v = vergerDeLAgriculteur(id, agriculteurId);
        long enCours = recoltes.rechercherParVerger(id).stream().filter(r -> !r.getStatut().estFinal()).count();
        if (enCours > 0) {
            throw new RegleMetierException("Suppression refusée : " + v.getNom() + " a " + enCours
                    + " récolte(s) en cours de traitement (en attente, validée, planifiée ou en cours).");
        }
        vergers.supprimer(id);
    }
}
