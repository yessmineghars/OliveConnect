package tn.isims.oliveconnect.pressoirs.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.ResponsablePressoir;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;
import tn.isims.oliveconnect.pressoirs.service.BenneAReceptionner;
import tn.isims.oliveconnect.pressoirs.service.DonneesReception;
import tn.isims.oliveconnect.pressoirs.service.GestionnaireReceptions;

/** API du responsable de pressoir (fiche 2.4.15) — classe frontière IHM_Reception. */
@RestController
@RequestMapping("/api/receptions")
public class ControleurReceptions {

    public record Capacite(double capaciteKg) {
    }

    private final GestionnaireReceptions receptions;
    private final UtilisateurCourant courant;

    public ControleurReceptions(GestionnaireReceptions receptions, UtilisateurCourant courant) {
        this.receptions = receptions;
        this.courant = courant;
    }

    @GetMapping("/mon-pressoir")
    public Pressoir monPressoir() {
        return receptions.monPressoir(responsable());
    }

    @GetMapping("/attendues")
    public List<Tournee> tourneesAttendues() {
        return receptions.tourneesAttendues(responsable());
    }

    @GetMapping("/tournees/{id}/bennes")
    public List<BenneAReceptionner> bennes(@PathVariable Long id) {
        responsable();
        return receptions.bennesDeTournee(id);
    }

    @GetMapping
    public List<ReceptionOlives> historique() {
        return receptions.historique(responsable());
    }

    /** Bon de réception. */
    @GetMapping("/{id}")
    public ReceptionOlives consulter(@PathVariable Long id) {
        courant.exigerPersonnel();
        return receptions.consulter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReceptionOlives receptionner(@RequestBody DonneesReception d) {
        return receptions.receptionner(responsable(), d);
    }

    @PutMapping("/capacite")
    public Pressoir mettreAJourCapacite(@RequestBody Capacite c) {
        return receptions.mettreAJourCapacite(responsable(), c.capaciteKg());
    }

    private Long responsable() {
        return courant.exiger(ResponsablePressoir.class).getId();
    }
}
