package tn.isims.oliveconnect.comptes.api;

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
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.comptes.modele.JournalComptes;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.comptes.service.DonneesCompte;
import tn.isims.oliveconnect.comptes.service.GestionnaireComptes;

/** API des comptes (fiche 2.4.16) : réservée à l'administrateur, sauf GET /api/moi. */
@RestController
@RequestMapping("/api")
public class ControleurComptes {

    /** ⚠ Une ligne de l'annuaire : seulement le nom et le profil (ni e-mail, ni téléphone, ni identifiant). */
    public record Personne(Long id, String prenom, String nom, String profil, boolean actif) {
    }

    private final GestionnaireComptes comptes;
    private final UtilisateurCourant courant;

    public ControleurComptes(GestionnaireComptes comptes, UtilisateurCourant courant) {
        this.comptes = comptes;
        this.courant = courant;
    }

    /** L'utilisateur connecté (le front s'en sert pour afficher le bon espace). */
    @GetMapping("/moi")
    public Utilisateur moi() {
        return courant.get();
    }

    /**
     * ⚠ Ajouté à l'étape 5 : les écrans du personnel affichent des NOMS (chef d'équipe d'une tournée,
     * auteur d'une alerte…). Réservé au personnel ; la liste complète des comptes reste à l'administrateur.
     */
    @GetMapping("/annuaire")
    public List<Personne> annuaire() {
        courant.exigerPersonnel();
        return comptes.lister().stream()
                .map(u -> new Personne(u.getId(), u.getPrenom(), u.getNom(), u.getProfil(), u.isActif()))
                .toList();
    }

    @GetMapping("/comptes")
    public List<Utilisateur> lister() {
        courant.exiger(Administrateur.class);
        return comptes.lister();
    }

    @GetMapping("/comptes/{id}")
    public Utilisateur consulter(@PathVariable Long id) {
        courant.exiger(Administrateur.class);
        return comptes.consulter(id);
    }

    @PostMapping("/comptes")
    @ResponseStatus(HttpStatus.CREATED)
    public Utilisateur creer(@RequestBody DonneesCompte d) {
        return comptes.creerCompte(courant.exiger(Administrateur.class).getId(), d);
    }

    @PutMapping("/comptes/{id}")
    public Utilisateur modifier(@PathVariable Long id, @RequestBody DonneesCompte d) {
        return comptes.modifierCompte(courant.exiger(Administrateur.class).getId(), id, d);
    }

    /** Désactiver ou réactiver le compte. */
    @PostMapping("/comptes/{id}/activation")
    public Utilisateur basculerActif(@PathVariable Long id) {
        return comptes.basculerActif(courant.exiger(Administrateur.class).getId(), id);
    }

    @GetMapping("/journal")
    public List<JournalComptes> journal() {
        courant.exiger(Administrateur.class);
        return comptes.journal();
    }
}
