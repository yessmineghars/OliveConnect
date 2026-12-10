package tn.isims.oliveconnect.collectes.api;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.collectes.service.DonneesTournee;
import tn.isims.oliveconnect.collectes.service.GestionnaireDemandes;
import tn.isims.oliveconnect.collectes.service.GestionnaireRecoltes;
import tn.isims.oliveconnect.collectes.service.GestionnaireSuivi;
import tn.isims.oliveconnect.collectes.service.VerificationPlanification;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.SuiviTournee;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.comptes.service.GestionnaireComptes;
import tn.isims.oliveconnect.pressoirs.service.BenneAReceptionner;
import tn.isims.oliveconnect.pressoirs.service.GestionnairePressoirs;
import tn.isims.oliveconnect.echangesxml.meteo.PrevisionMeteo;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireInteroperabilite;
import tn.isims.oliveconnect.pressoirs.service.GestionnaireReceptions;
import tn.isims.oliveconnect.ressources.service.EtatRessource;
import tn.isims.oliveconnect.ressources.service.GestionnaireAffectations;

/** API de planification des tournées (fiches 2.4.8, 2.4.9, 2.4.11) — classe frontière IHM_Planification. */
@RestController
@RequestMapping("/api")
public class ControleurTournees {

    /** Corps de la vérification : ce qui est coché dans le formulaire à cet instant. */
    public record DonneesVerification(List<Long> recolteIds, LocalDate date, Long pressoirId,
                                      List<Long> ressourceIds, Long tourneeIgnoree) {
    }

    private final GestionnaireDemandes demandes;
    private final GestionnaireRecoltes recoltes;
    private final GestionnaireSuivi suivi;
    private final GestionnaireAffectations affectations;
    private final GestionnaireReceptions receptions;
    private final GestionnairePressoirs pressoirs;
    private final GestionnaireComptes comptes;
    private final GestionnaireInteroperabilite meteo;
    private final UtilisateurCourant courant;

    public ControleurTournees(GestionnaireDemandes demandes, GestionnaireRecoltes recoltes, GestionnaireSuivi suivi,
                              GestionnaireAffectations affectations, GestionnaireReceptions receptions,
                              GestionnairePressoirs pressoirs, GestionnaireComptes comptes,
                              GestionnaireInteroperabilite meteo, UtilisateurCourant courant) {
        this.pressoirs = pressoirs;
        this.comptes = comptes;
        this.demandes = demandes;
        this.recoltes = recoltes;
        this.suivi = suivi;
        this.affectations = affectations;
        this.receptions = receptions;
        this.meteo = meteo;
        this.courant = courant;
    }

    /** ?vue=avenir (planifiées et en cours, par défaut) ou ?vue=historique (terminées et annulées). */
    @GetMapping("/tournees")
    public List<Tournee> lister(@RequestParam(defaultValue = "avenir") String vue) {
        courant.exigerPersonnel();
        return "historique".equals(vue) ? demandes.historiqueTournees() : demandes.tourneesAVenir();
    }

    /** Fiche 2.4.7 : les tournées qui passent par MES vergers, avec seulement MES récoltes. */
    @GetMapping("/tournees/mes")
    public List<TourneeAgriculteur> mesTournees() {
        Long agriculteurId = courant.exiger(Agriculteur.class).getId();
        List<Recolte> miennes = recoltes.mesRecoltes(agriculteurId).stream().filter(r -> r.getTourneeId() != null).toList();
        return miennes.stream().map(Recolte::getTourneeId).distinct()
                .map(demandes::consulterTournee)
                .sorted(Comparator.comparing(Tournee::getDate).reversed())
                .map(t -> {
                    Utilisateur chef = comptes.consulter(t.getChefEquipeId());
                    SuiviTournee derniere = suivi.historique(t.getId()).stream()
                            .max(Comparator.comparing(SuiviTournee::getDateMiseAJour)).orElse(null);
                    return new TourneeAgriculteur(t, pressoirs.consulter(t.getPressoirId()).getNom(),
                            chef.getPrenom() + " " + chef.getNom(),
                            miennes.stream().filter(r -> r.getTourneeId().equals(t.getId())).toList(),
                            derniere,
                            receptions.bennesDeTournee(t.getId()).stream().map(BenneAReceptionner::reception)
                                    .filter(Objects::nonNull).toList());
                }).toList();
    }

    @GetMapping("/tournees/{id}")
    public DetailTournee detail(@PathVariable Long id) {
        courant.exigerPersonnel();
        return new DetailTournee(demandes.consulterTournee(id), recoltes.recoltesDeLaTournee(id),
                affectations.ressourcesDeLaTournee(id), suivi.historique(id), receptions.bennesDeTournee(id));
    }

    /** Contrôles affichés pendant la saisie (rien n'est enregistré). */
    @PostMapping("/tournees/verification")
    public VerificationPlanification verifier(@RequestBody DonneesVerification d) {
        courant.exiger(ResponsableCollecte.class);
        return demandes.verifierPlanification(d.recolteIds() == null ? List.of() : d.recolteIds(), d.date(),
                d.pressoirId(), d.ressourceIds() == null ? List.of() : d.ressourceIds(), d.tourneeIgnoree());
    }

    /** Ressources et leur disponibilité à une date (cases à cocher du formulaire). */
    @GetMapping("/tournees/ressources")
    public List<EtatRessource> ressources(@RequestParam LocalDate date, @RequestParam(required = false) Long tourneeIgnoree) {
        courant.exiger(ResponsableCollecte.class);
        return affectations.etatDesRessources(date, tourneeIgnoree);
    }

    @PostMapping("/tournees")
    @ResponseStatus(HttpStatus.CREATED)
    public Tournee planifier(@RequestBody DonneesTournee d) {
        return demandes.planifier(courant.exiger(ResponsableCollecte.class).getId(), d);
    }

    @PutMapping("/tournees/{id}")
    public Tournee modifier(@PathVariable Long id, @RequestBody DonneesTournee d) {
        courant.exiger(ResponsableCollecte.class);
        return demandes.modifierTournee(id, d);
    }

    @PostMapping("/tournees/{id}/annulation")
    public Tournee annuler(@PathVariable Long id) {
        courant.exiger(ResponsableCollecte.class);
        return demandes.annulerTournee(id);
    }

    /** Prévision d'un jour, lue dans le dernier bulletin XML reçu de la station météo (vide au-delà de 15 jours). */
    @GetMapping("/meteo")
    public PrevisionMeteo meteo(@RequestParam LocalDate date) {
        courant.get();
        return meteo.prevoir(date);
    }
}
