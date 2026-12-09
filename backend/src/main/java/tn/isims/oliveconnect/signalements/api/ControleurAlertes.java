package tn.isims.oliveconnect.signalements.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.echangesxml.api.ControleurEchangesXml;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireEchangesXml;
import tn.isims.oliveconnect.signalements.modele.Signalement;
import tn.isims.oliveconnect.signalements.modele.SuiviSignalement;
import tn.isims.oliveconnect.signalements.service.DonneesDecision;
import tn.isims.oliveconnect.signalements.service.DonneesSignalement;
import tn.isims.oliveconnect.signalements.service.GestionnaireSignalements;

/** API des alertes terrain (fiches 2.4.5 et 2.4.12). */
@RestController
@RequestMapping("/api/alertes")
public class ControleurAlertes {

    private final GestionnaireSignalements signalements;
    private final UtilisateurCourant courant;
    private final GestionnaireEchangesXml echanges;

    public ControleurAlertes(GestionnaireSignalements signalements, UtilisateurCourant courant,
                             GestionnaireEchangesXml echanges) {
        this.signalements = signalements;
        this.courant = courant;
        this.echanges = echanges;
    }

    /** Créer une alerte, ou compléter celle déjà ouverte (completerSiExistante = true). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Signalement signaler(@RequestBody DonneesSignalement d) {
        return signalements.signaler(courant.exiger(Agriculteur.class).getId(), d);
    }

    @GetMapping("/mes")
    public List<Signalement> mesAlertes() {
        return signalements.mesAlertes(courant.exiger(Agriculteur.class).getId());
    }

    @GetMapping
    public List<Signalement> toutes() {
        courant.exiger(ResponsableCollecte.class);
        return signalements.toutes();
    }

    @GetMapping("/{id}")
    public Signalement consulter(@PathVariable Long id) {
        return alerteVisible(id);
    }

    @GetMapping("/{id}/historique")
    public List<SuiviSignalement> historique(@PathVariable Long id) {
        alerteVisible(id);
        return signalements.historique(id);
    }

    /** Étape 7 (fiche 2.4.5) : le document XML de l'alerte, validé par signalements.xsd. */
    @GetMapping("/{id}/xml")
    public ResponseEntity<String> documentXml(@PathVariable Long id) {
        alerteVisible(id);
        return ControleurEchangesXml.fichierXml("alerte-" + id + ".xml", echanges.exporterAlerte(id));
    }

    @PostMapping("/{id}/prise-en-charge")
    public Signalement prendreEnCharge(@PathVariable Long id) {
        return signalements.prendreEnCharge(id, courant.exiger(ResponsableCollecte.class).getId());
    }

    @PostMapping("/{id}/decision")
    public Signalement decider(@PathVariable Long id, @RequestBody DonneesDecision d) {
        return signalements.decider(id, courant.exiger(ResponsableCollecte.class).getId(), d);
    }

    /** Un agriculteur ne voit que SES alertes. */
    private Signalement alerteVisible(Long id) {
        Utilisateur u = courant.get();
        Signalement s = signalements.consulter(id);
        if (u instanceof Agriculteur && !s.getAgriculteurId().equals(u.getId())) {
            throw new AccesRefuseException("Cette alerte ne vous appartient pas.");
        }
        return s;
    }
}
