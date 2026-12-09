package tn.isims.oliveconnect.pressoirs.api;

import java.time.LocalDate;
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
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.pressoirs.service.DonneesPressoir;
import tn.isims.oliveconnect.pressoirs.service.GestionnairePressoirs;

/** API des pressoirs : liste publique (carte), capacité à une date, référentiel de l'administrateur. */
@RestController
@RequestMapping("/api/pressoirs")
public class ControleurPressoirs {

    public record CapaciteRestante(Long pressoirId, LocalDate date, double capaciteRestanteKg) {
    }

    private final GestionnairePressoirs pressoirs;
    private final UtilisateurCourant courant;

    public ControleurPressoirs(GestionnairePressoirs pressoirs, UtilisateurCourant courant) {
        this.pressoirs = pressoirs;
        this.courant = courant;
    }

    @GetMapping
    public List<Pressoir> lister() {
        return pressoirs.lister();
    }

    @GetMapping("/{id}/capacite")
    public CapaciteRestante capacite(@PathVariable Long id, @RequestParam LocalDate date,
                                     @RequestParam(required = false) Long tourneeIgnoree) {
        courant.get();
        return new CapaciteRestante(id, date, pressoirs.capaciteRestante(id, date, tourneeIgnoree));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Pressoir ajouter(@RequestBody DonneesPressoir d) {
        return pressoirs.ajouter(courant.exiger(Administrateur.class).getId(), d);
    }

    @PutMapping("/{id}")
    public Pressoir modifier(@PathVariable Long id, @RequestBody DonneesPressoir d) {
        return pressoirs.modifier(courant.exiger(Administrateur.class).getId(), id, d);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        pressoirs.supprimer(courant.exiger(Administrateur.class).getId(), id);
    }
}
