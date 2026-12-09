package tn.isims.oliveconnect.comptes.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.commun.api.Motif;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.comptes.modele.DemandeInscription;
import tn.isims.oliveconnect.comptes.service.CompteCree;
import tn.isims.oliveconnect.comptes.service.DonneesInscription;
import tn.isims.oliveconnect.comptes.service.GestionnaireComptes;

/** API des demandes d'inscription (fiche 2.4.1) : dépôt public, examen par l'administrateur. */
@RestController
@RequestMapping("/api/inscriptions")
public class ControleurInscriptions {

    private final GestionnaireComptes comptes;
    private final UtilisateurCourant courant;

    public ControleurInscriptions(GestionnaireComptes comptes, UtilisateurCourant courant) {
        this.comptes = comptes;
        this.courant = courant;
    }

    /** Public : n'importe quel visiteur peut demander une inscription. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DemandeInscription deposer(@RequestBody DonneesInscription d) {
        return comptes.deposerInscription(d);
    }

    @GetMapping
    public List<DemandeInscription> lister() {
        courant.exiger(Administrateur.class);
        return comptes.demandesInscription();
    }

    @PostMapping("/{id}/validation")
    public CompteCree valider(@PathVariable Long id) {
        return comptes.validerInscription(courant.exiger(Administrateur.class).getId(), id);
    }

    @PostMapping("/{id}/refus")
    public DemandeInscription refuser(@PathVariable Long id, @RequestBody Motif m) {
        return comptes.refuserInscription(courant.exiger(Administrateur.class).getId(), id, m.motif());
    }
}
