package tn.isims.oliveconnect.pressoirs.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.collectes.depot.DepotTournees;
import tn.isims.oliveconnect.collectes.modele.StatutTournee;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.ResponsablePressoir;
import tn.isims.oliveconnect.comptes.service.GestionnaireComptes;
import tn.isims.oliveconnect.pressoirs.depot.DepotPressoirs;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;

/**
 * ⚠ Classe de contrôle ajoutée : référentiel des pressoirs (administrateur) et capacité
 * (« include » Vérifier la capacité du pressoir, fiche 2.4.11).
 */
@Service
public class GestionnairePressoirs {

    private final DepotPressoirs pressoirs;
    private final DepotTournees tournees;
    private final DepotUtilisateurs utilisateurs;
    private final GestionnaireComptes comptes;

    public GestionnairePressoirs(DepotPressoirs pressoirs, DepotTournees tournees, DepotUtilisateurs utilisateurs,
                                 GestionnaireComptes comptes) {
        this.pressoirs = pressoirs;
        this.tournees = tournees;
        this.utilisateurs = utilisateurs;
        this.comptes = comptes;
    }

    public List<Pressoir> lister() {
        return pressoirs.lister();
    }

    public Pressoir consulter(Long id) {
        return pressoirs.trouverParId(id).orElseThrow(() -> new ObjetIntrouvableException("Pressoir", id));
    }

    /**
     * Capacité restante un jour donné = capacité du pressoir − poids des tournées actives
     * (planifiées ou en cours) prévues ce jour-là vers ce pressoir.
     * tourneeIgnoree : la tournée qu'on est en train de modifier (on ne la compte pas deux fois).
     */
    public double capaciteRestante(Long pressoirId, LocalDate jour, Long tourneeIgnoree) {
        double dejaPrevu = tournees.rechercherParDate(jour).stream()
                .filter(t -> pressoirId.equals(t.getPressoirId()))
                .filter(t -> t.getStatut() == StatutTournee.PLANIFIEE || t.getStatut() == StatutTournee.EN_COURS)
                .filter(t -> !Objects.equals(t.getId(), tourneeIgnoree))
                .mapToDouble(Tournee::getPoidsEstimeKg)
                .sum();
        return consulter(pressoirId).getCapaciteDisponible() - dejaPrevu;
    }

    /** E2 : un autre pressoir qui peut recevoir cette quantité ce jour-là. */
    public Optional<Pressoir> proposerAutre(Long pressoirExclu, LocalDate jour, double quantite, Long tourneeIgnoree) {
        return pressoirs.lister().stream()
                .filter(p -> !p.getId().equals(pressoirExclu))
                .filter(p -> capaciteRestante(p.getId(), jour, tourneeIgnoree) >= quantite)
                .findFirst();
    }

    // ------------------------------------------------------------ référentiel (administrateur)

    public Pressoir ajouter(Long administrateurId, DonneesPressoir d) {
        verifierNom(d.nom());
        Pressoir p = pressoirs.enregistrer(new Pressoir(d.nom().trim(), d.localisation(), d.capaciteDisponibleKg()));
        comptes.journaliser(administrateurId, "Ajout d'un pressoir", p.getNom());
        return p;
    }

    public Pressoir modifier(Long administrateurId, Long id, DonneesPressoir d) {
        verifierNom(d.nom());
        Pressoir p = consulter(id);
        p.setNom(d.nom().trim());
        p.setLocalisation(d.localisation());
        p.mettreAJourCapacite(d.capaciteDisponibleKg());
        pressoirs.enregistrer(p);
        comptes.journaliser(administrateurId, "Modification d'un pressoir", p.getNom());
        return p;
    }

    /** Suppression refusée si des tournées actives ou des responsables actifs dépendent du pressoir. */
    public void supprimer(Long administrateurId, Long id) {
        Pressoir p = consulter(id);
        long tourneesActives = tournees.lister().stream()
                .filter(t -> id.equals(t.getPressoirId()) && !t.getStatut().estFinal()).count();
        long responsablesActifs = utilisateurs.rechercherParProfil("ResponsablePressoir").stream()
                .filter(u -> u.isActif() && id.equals(((ResponsablePressoir) u).getPressoirId())).count();
        if (tourneesActives > 0 || responsablesActifs > 0) {
            throw new RegleMetierException("Suppression refusée : " + p.getNom() + " est utilisé par " + tourneesActives
                    + " tournée(s) active(s) et " + responsablesActifs + " responsable(s) actif(s).");
        }
        pressoirs.supprimer(id);
        comptes.journaliser(administrateurId, "Suppression d'un pressoir", p.getNom());
    }

    /** Responsable du pressoir : met à jour la capacité disponible. */
    public Pressoir mettreAJourCapacite(Long pressoirId, double capaciteKg) {
        Pressoir p = consulter(pressoirId);
        p.mettreAJourCapacite(capaciteKg);
        return pressoirs.enregistrer(p);
    }

    private static void verifierNom(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom du pressoir est obligatoire.");
        }
    }
}
