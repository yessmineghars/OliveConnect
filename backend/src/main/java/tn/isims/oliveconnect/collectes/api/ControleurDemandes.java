package tn.isims.oliveconnect.collectes.api;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.collectes.modele.DemandeModification;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.service.GestionnaireDemandes;
import tn.isims.oliveconnect.commun.api.Motif;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;

/** API d'examen des demandes par le responsable de collecte (fiche 2.4.10 et demandes de modification). */
@RestController
@RequestMapping("/api")
public class ControleurDemandes {

    private final GestionnaireDemandes demandes;
    private final UtilisateurCourant courant;

    public ControleurDemandes(GestionnaireDemandes demandes, UtilisateurCourant courant) {
        this.demandes = demandes;
        this.courant = courant;
    }

    /** Demandes de récolte en attente, urgentes d'abord. */
    @GetMapping("/demandes")
    public List<Recolte> enAttente() {
        courant.exiger(ResponsableCollecte.class);
        return demandes.demandesEnAttente();
    }

    @PostMapping("/demandes/{recolteId}/acceptation")
    public Recolte accepter(@PathVariable Long recolteId) {
        courant.exiger(ResponsableCollecte.class);
        return demandes.accepter(recolteId);
    }

    @PostMapping("/demandes/{recolteId}/refus")
    public Recolte refuser(@PathVariable Long recolteId, @RequestBody Motif m) {
        courant.exiger(ResponsableCollecte.class);
        return demandes.refuser(recolteId, m.motif());
    }

    @GetMapping("/demandes-modification")
    public List<DemandeModification> modificationsEnAttente() {
        courant.exiger(ResponsableCollecte.class);
        return demandes.demandesModificationEnAttente();
    }

    /** Renvoie la demande : statut ACCEPTEE, ou REFUSEE si la tournée a démarré entre-temps. */
    @PostMapping("/demandes-modification/{id}/acceptation")
    public DemandeModification accepterModification(@PathVariable Long id) {
        courant.exiger(ResponsableCollecte.class);
        return demandes.accepterDemandeModification(id);
    }

    @PostMapping("/demandes-modification/{id}/refus")
    public DemandeModification refuserModification(@PathVariable Long id, @RequestBody Motif m) {
        courant.exiger(ResponsableCollecte.class);
        return demandes.refuserDemandeModification(id, m.motif());
    }
}
