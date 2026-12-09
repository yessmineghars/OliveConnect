package tn.isims.oliveconnect.vergers.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.vergers.modele.Verger;
import tn.isims.oliveconnect.vergers.service.DonneesVerger;
import tn.isims.oliveconnect.vergers.service.GestionnaireVergers;

/** API des vergers (fiche 2.4.3). La liste complète est publique : elle alimente la carte de l'accueil. */
@RestController
@RequestMapping("/api/vergers")
public class ControleurVergers {

    private final GestionnaireVergers vergers;
    private final UtilisateurCourant courant;

    public ControleurVergers(GestionnaireVergers vergers, UtilisateurCourant courant) {
        this.vergers = vergers;
        this.courant = courant;
    }

    @GetMapping
    public List<Verger> listerTous() {
        return vergers.listerTous();
    }

    @GetMapping("/mes")
    public List<Verger> mesVergers() {
        return vergers.mesVergers(courant.exiger(Agriculteur.class).getId());
    }

    @GetMapping("/{id}")
    public Verger consulter(@PathVariable Long id) {
        courant.get();
        return vergers.consulter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Verger ajouter(@RequestBody DonneesVerger d) {
        return vergers.ajouter(courant.exiger(Agriculteur.class).getId(), d);
    }

    @PutMapping("/{id}")
    public Verger modifier(@PathVariable Long id, @RequestBody DonneesVerger d) {
        return vergers.modifier(id, courant.exiger(Agriculteur.class).getId(), d);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        vergers.supprimer(id, courant.exiger(Agriculteur.class).getId());
    }
}
