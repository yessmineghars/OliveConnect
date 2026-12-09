package tn.isims.oliveconnect.ressources.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.ResponsableLogistique;
import tn.isims.oliveconnect.ressources.modele.Materiel;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.service.DonneesMateriel;
import tn.isims.oliveconnect.ressources.service.GestionnaireMateriels;

/** API des matériels : tracteurs, bennes, approvisionnements (cycle de vie fig. 3.15). */
@RestController
@RequestMapping("/api/materiels")
public class ControleurMateriels {

    /** Corps d'un mouvement de stock : { "variation": -3 }. */
    public record Mouvement(double variation) {
    }

    private final GestionnaireMateriels materiels;
    private final UtilisateurCourant courant;

    public ControleurMateriels(GestionnaireMateriels materiels, UtilisateurCourant courant) {
        this.materiels = materiels;
        this.courant = courant;
    }

    @GetMapping
    public List<Ressource> lister() {
        courant.exigerPersonnel();
        return materiels.lister();
    }

    @GetMapping("/approvisionnements")
    public List<Materiel> approvisionnements() {
        courant.exigerPersonnel();
        return materiels.approvisionnements();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Materiel ajouter(@RequestBody DonneesMateriel d) {
        return materiels.ajouter(courant.exiger(ResponsableLogistique.class).getId(), d);
    }

    @PutMapping("/{id}")
    public Materiel modifier(@PathVariable Long id, @RequestBody DonneesMateriel d) {
        courant.exiger(ResponsableLogistique.class);
        return materiels.modifier(id, d);
    }

    @PostMapping("/{id}/panne")
    public Materiel signalerPanne(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean confirmer) {
        courant.exiger(ResponsableLogistique.class);
        return materiels.signalerPanne(id, confirmer);
    }

    @PostMapping("/{id}/fin-maintenance")
    public Materiel finMaintenance(@PathVariable Long id) {
        courant.exiger(ResponsableLogistique.class);
        return materiels.finMaintenance(id);
    }

    @PostMapping("/{id}/irreparable")
    public Materiel declarerIrreparable(@PathVariable Long id) {
        courant.exiger(ResponsableLogistique.class);
        return materiels.declarerIrreparable(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        courant.exiger(ResponsableLogistique.class);
        materiels.supprimer(id);
    }

    @PostMapping("/{id}/stock")
    public Materiel mouvementStock(@PathVariable Long id, @RequestBody Mouvement m) {
        courant.exiger(ResponsableLogistique.class);
        return materiels.mouvementStock(id, m.variation());
    }
}
