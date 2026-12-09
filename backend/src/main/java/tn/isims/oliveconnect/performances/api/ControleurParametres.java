package tn.isims.oliveconnect.performances.api;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.performances.modele.Parametres;
import tn.isims.oliveconnect.performances.service.GestionnaireParametres;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;

/** API des référentiels : lecture pour tous les connectés, modification par l'administrateur. */
@RestController
@RequestMapping("/api/parametres")
public class ControleurParametres {

    public record Seuils(NiveauMat maturiteMinimale, int pluieMaxMm) {
    }

    public record Variete(String nom) {
    }

    private final GestionnaireParametres parametres;
    private final UtilisateurCourant courant;

    public ControleurParametres(GestionnaireParametres parametres, UtilisateurCourant courant) {
        this.parametres = parametres;
        this.courant = courant;
    }

    @GetMapping
    public Parametres lire() {
        courant.get();
        return parametres.lire();
    }

    @PutMapping("/seuils")
    public Parametres modifierSeuils(@RequestBody Seuils s) {
        return parametres.modifierSeuils(courant.exiger(Administrateur.class).getId(), s.maturiteMinimale(), s.pluieMaxMm());
    }

    @PostMapping("/varietes")
    public Parametres ajouterVariete(@RequestBody Variete v) {
        return parametres.ajouterVariete(courant.exiger(Administrateur.class).getId(), v.nom());
    }

    @DeleteMapping("/varietes/{nom}")
    public Parametres retirerVariete(@PathVariable String nom) {
        return parametres.retirerVariete(courant.exiger(Administrateur.class).getId(), nom);
    }
}
