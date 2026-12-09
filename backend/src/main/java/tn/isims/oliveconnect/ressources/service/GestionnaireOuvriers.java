package tn.isims.oliveconnect.ressources.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.ressources.depot.DepotRessources;
import tn.isims.oliveconnect.ressources.modele.Ouvrier;
import tn.isims.oliveconnect.ressources.modele.Ressource;

/** Classe de contrôle GestionnaireOuvriers (rapport) — fiche 2.4.14, partie ouvriers. */
@Service
public class GestionnaireOuvriers {

    private final DepotRessources ressources;
    private final GestionnaireAffectations affectations;
    private final Clock horloge;

    public GestionnaireOuvriers(DepotRessources ressources, GestionnaireAffectations affectations, Clock horloge) {
        this.ressources = ressources;
        this.affectations = affectations;
        this.horloge = horloge;
    }

    public List<Ressource> lister() {
        return ressources.listerOuvriers();
    }

    public Ouvrier consulter(Long id) {
        return ressources.trouverParId(id)
                .filter(r -> r instanceof Ouvrier)
                .map(r -> (Ouvrier) r)
                .orElseThrow(() -> new ObjetIntrouvableException("Ouvrier", id));
    }

    /** UML : ajouterOuvrier — un nouvel ouvrier est « Disponible ». */
    public Ouvrier ajouter(Long responsableLogistiqueId, DonneesOuvrier d) {
        verifier(d);
        Ouvrier o = new Ouvrier(d.nom().trim(), d.fonction().trim(), d.telephone().trim());
        o.setResponsableLogistiqueId(responsableLogistiqueId);
        o.setDateMiseAJour(LocalDateTime.now(horloge));
        return (Ouvrier) ressources.enregistrer(o);
    }

    public Ouvrier modifier(Long id, DonneesOuvrier d) {
        verifier(d);
        Ouvrier o = consulter(id);
        o.setNom(d.nom().trim());
        o.setFonction(d.fonction().trim());
        o.setTelephone(d.telephone().trim());
        o.setDateMiseAJour(LocalDateTime.now(horloge));
        return (Ouvrier) ressources.enregistrer(o);
    }

    /** Suppression : E2, l'ouvrier est d'abord retiré des tournées planifiées (après confirmation). */
    public void supprimer(Long id, boolean confirmer) {
        Ouvrier o = consulter(id);
        affectations.retirerDesTournees(o, LocalDate.now(horloge), LocalDate.MAX, confirmer);
        affectations.supprimerIndisponibilites(id);
        ressources.supprimer(id);
    }

    private static void verifier(DonneesOuvrier d) {
        if (d.nom() == null || d.nom().trim().length() < 2) {
            throw new RegleMetierException("Le nom doit contenir au moins 2 caractères.");
        }
        if (d.fonction() == null || d.fonction().isBlank()) {
            throw new RegleMetierException("Les compétences sont obligatoires.");
        }
        if (d.telephone() == null || !d.telephone().trim().matches("\\d{8}")) {
            throw new RegleMetierException("Le numéro doit contenir 8 chiffres.");
        }
    }
}
