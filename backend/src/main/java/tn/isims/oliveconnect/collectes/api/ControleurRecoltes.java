package tn.isims.oliveconnect.collectes.api;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.collectes.modele.DemandeModification;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.collectes.service.DonneesDeclaration;
import tn.isims.oliveconnect.collectes.service.GestionnaireRecoltes;
import tn.isims.oliveconnect.commun.api.Motif;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;

/** API des récoltes : déclaration et suivi par l'agriculteur (fiches 2.4.4 et 2.4.6). */
@RestController
@RequestMapping("/api/recoltes")
public class ControleurRecoltes {

    /** Corps d'une demande de modification : nouvelle date et/ou nouvelle quantité, motif obligatoire. */
    public record DonneesDemandeModification(LocalDate nouvelleDate, Double nouvelleQuantite, String motif) {
    }

    private final GestionnaireRecoltes recoltes;
    private final UtilisateurCourant courant;

    public ControleurRecoltes(GestionnaireRecoltes recoltes, UtilisateurCourant courant) {
        this.recoltes = recoltes;
        this.courant = courant;
    }

    /** Responsable de collecte : toutes les récoltes, ou celles d'un statut (?statut=VALIDEE). */
    @GetMapping
    public List<Recolte> lister(@RequestParam(required = false) StatutRecolte statut) {
        courant.exiger(ResponsableCollecte.class);
        return recoltes.lister(statut);
    }

    @GetMapping("/mes")
    public List<Recolte> mesRecoltes() {
        return recoltes.mesRecoltes(courant.exiger(Agriculteur.class).getId());
    }

    /** Un agriculteur ne voit que SES récoltes ; les autres profils voient toutes les récoltes. */
    @GetMapping("/{id}")
    public Recolte consulter(@PathVariable Long id) {
        Utilisateur u = courant.get();
        return u instanceof Agriculteur ? recoltes.recolteDeLAgriculteur(id, u.getId()) : recoltes.consulter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Recolte declarer(@RequestBody DonneesDeclaration d) {
        return recoltes.declarer(courant.exiger(Agriculteur.class).getId(), d);
    }

    @GetMapping("/{id}/demandes")
    public List<DemandeModification> demandes(@PathVariable Long id) {
        return recoltes.demandesDeLaRecolte(id, courant.exiger(Agriculteur.class).getId());
    }

    @PostMapping("/{id}/modification")
    @ResponseStatus(HttpStatus.CREATED)
    public DemandeModification demanderModification(@PathVariable Long id, @RequestBody DonneesDemandeModification d) {
        return recoltes.demanderModification(id, courant.exiger(Agriculteur.class).getId(),
                d.nouvelleDate(), d.nouvelleQuantite(), d.motif());
    }

    @PostMapping("/{id}/annulation")
    @ResponseStatus(HttpStatus.CREATED)
    public DemandeModification demanderAnnulation(@PathVariable Long id, @RequestBody Motif m) {
        return recoltes.demanderAnnulation(id, courant.exiger(Agriculteur.class).getId(), m.motif());
    }
}
