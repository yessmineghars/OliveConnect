package tn.isims.oliveconnect.collectes.api;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.collectes.service.DonneesAvancement;
import tn.isims.oliveconnect.collectes.service.GestionnaireSuivi;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.ChefEquipe;

/** API du chef d'équipe sur le terrain (fiche 2.4.13) — classe frontière IHM_Suivi. */
@RestController
@RequestMapping("/api/suivi")
public class ControleurSuivi {

    private final GestionnaireSuivi suivi;
    private final UtilisateurCourant courant;

    public ControleurSuivi(GestionnaireSuivi suivi, UtilisateurCourant courant) {
        this.suivi = suivi;
        this.courant = courant;
    }

    @GetMapping("/tournees")
    public List<Tournee> mesTournees() {
        return suivi.mesTournees(chef());
    }

    @PostMapping("/tournees/{id}/demarrage")
    public Tournee demarrer(@PathVariable Long id) {
        return suivi.demarrer(id, chef());
    }

    @PostMapping("/recoltes/{id}/avancement")
    public Recolte saisirAvancement(@PathVariable Long id, @RequestBody DonneesAvancement d) {
        return suivi.saisirAvancement(id, chef(), d);
    }

    @PostMapping("/tournees/{id}/depart-pressoir")
    public Tournee departPressoir(@PathVariable Long id) {
        return suivi.departPressoir(id, chef());
    }

    @PostMapping("/tournees/{id}/fin")
    public Tournee terminer(@PathVariable Long id) {
        return suivi.terminer(id, chef());
    }

    private Long chef() {
        return courant.exiger(ChefEquipe.class).getId();
    }
}
