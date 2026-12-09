package tn.isims.oliveconnect.ressources.api;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.ResponsableLogistique;
import tn.isims.oliveconnect.ressources.modele.Affectation;
import tn.isims.oliveconnect.ressources.modele.Disponibilite;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.service.GestionnaireAffectations;

/** API commune à toutes les ressources : liste, fiche, indisponibilités (fiche 2.4.14). */
@RestController
@RequestMapping("/api")
public class ControleurRessources {

    public record DetailRessource(Ressource ressource, List<Affectation> affectations, List<Disponibilite> indisponibilites) {
    }

    /** ⚠ Ajouté à l'étape 5 : tout ce qu'il faut pour le calendrier de disponibilité (A1 de 2.4.14) en une requête. */
    public record Calendrier(List<Ressource> ressources, List<Affectation> affectations,
                             List<Disponibilite> indisponibilites) {
    }

    public record DonneesIndisponibilite(LocalDate dateDebut, LocalDate dateFin, String motif) {
    }

    private final GestionnaireAffectations affectations;
    private final UtilisateurCourant courant;

    public ControleurRessources(GestionnaireAffectations affectations, UtilisateurCourant courant) {
        this.affectations = affectations;
        this.courant = courant;
    }

    @GetMapping("/ressources")
    public List<Ressource> lister() {
        courant.exigerPersonnel();
        return affectations.lister();
    }

    @GetMapping("/ressources/calendrier")
    public Calendrier calendrier() {
        courant.exigerPersonnel();
        return new Calendrier(affectations.lister(), affectations.toutesLesAffectations(),
                affectations.toutesLesIndisponibilites());
    }

    @GetMapping("/ressources/{id}")
    public DetailRessource detail(@PathVariable Long id) {
        courant.exigerPersonnel();
        return new DetailRessource(affectations.ressource(id), affectations.affectationsDe(id),
                affectations.indisponibilitesDe(id));
    }

    /** ?confirmer=true après l'avertissement « ressource affectée à des tournées » (E2). */
    @PostMapping("/ressources/{id}/indisponibilites")
    @ResponseStatus(HttpStatus.CREATED)
    public Disponibilite declarerIndisponibilite(@PathVariable Long id, @RequestBody DonneesIndisponibilite d,
                                                 @RequestParam(defaultValue = "false") boolean confirmer) {
        courant.exiger(ResponsableLogistique.class);
        return affectations.declarerIndisponibilite(id, d.dateDebut(), d.dateFin(), d.motif(), confirmer);
    }

    @DeleteMapping("/indisponibilites/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leverIndisponibilite(@PathVariable Long id) {
        courant.exiger(ResponsableLogistique.class);
        affectations.leverIndisponibilite(id);
    }
}
