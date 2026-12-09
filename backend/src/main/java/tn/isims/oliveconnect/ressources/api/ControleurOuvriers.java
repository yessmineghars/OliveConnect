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
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.service.DonneesOuvrier;
import tn.isims.oliveconnect.ressources.service.GestionnaireOuvriers;

/** API des ouvriers — classe frontière FormulaireOuvrier. */
@RestController
@RequestMapping("/api/ouvriers")
public class ControleurOuvriers {

    private final GestionnaireOuvriers ouvriers;
    private final UtilisateurCourant courant;

    public ControleurOuvriers(GestionnaireOuvriers ouvriers, UtilisateurCourant courant) {
        this.ouvriers = ouvriers;
        this.courant = courant;
    }

    @GetMapping
    public List<Ressource> lister() {
        courant.exigerPersonnel();
        return ouvriers.lister();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Ouvrier ajouter(@RequestBody DonneesOuvrier d) {
        return ouvriers.ajouter(courant.exiger(ResponsableLogistique.class).getId(), d);
    }

    @PutMapping("/{id}")
    public Ouvrier modifier(@PathVariable Long id, @RequestBody DonneesOuvrier d) {
        courant.exiger(ResponsableLogistique.class);
        return ouvriers.modifier(id, d);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean confirmer) {
        courant.exiger(ResponsableLogistique.class);
        ouvriers.supprimer(id, confirmer);
    }
}
