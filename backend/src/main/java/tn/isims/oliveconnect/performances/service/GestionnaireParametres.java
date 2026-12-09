package tn.isims.oliveconnect.performances.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.comptes.service.GestionnaireComptes;
import tn.isims.oliveconnect.performances.depot.DepotParametres;
import tn.isims.oliveconnect.performances.modele.Parametres;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;

/** ⚠ Classe de contrôle ajoutée : référentiels de l'administrateur (seuils de planification, variétés). */
@Service
public class GestionnaireParametres {

    private final DepotParametres parametres;
    private final GestionnaireComptes comptes;

    public GestionnaireParametres(DepotParametres parametres, GestionnaireComptes comptes) {
        this.parametres = parametres;
        this.comptes = comptes;
    }

    public Parametres lire() {
        return parametres.lire();
    }

    /** Seuils de la vérification avant planification (fiche 2.4.11). */
    public Parametres modifierSeuils(Long administrateurId, NiveauMat maturiteMinimale, int pluieMaxMm) {
        if (maturiteMinimale == null) {
            throw new RegleMetierException("Choisissez la maturité minimale.");
        }
        if (pluieMaxMm < 0) {
            throw new RegleMetierException("La pluie maximale ne peut pas être négative.");
        }
        Parametres p = parametres.lire();
        p.setMaturiteMinimale(maturiteMinimale);
        p.setPluieMaxMm(pluieMaxMm);
        parametres.enregistrer(p);
        comptes.journaliser(administrateurId, "Mise à jour des seuils",
                "maturité ≥ " + maturiteMinimale + ", pluie ≤ " + pluieMaxMm + " mm");
        return p;
    }

    public Parametres ajouterVariete(Long administrateurId, String variete) {
        if (variete == null || variete.isBlank()) {
            throw new RegleMetierException("Le nom de la variété est obligatoire.");
        }
        Parametres p = parametres.lire();
        if (p.getVarietes().stream().anyMatch(v -> v.equalsIgnoreCase(variete.trim()))) {
            throw new RegleMetierException("Cette variété existe déjà.");
        }
        List<String> liste = new ArrayList<>(p.getVarietes());
        liste.add(variete.trim());
        return enregistrerVarietes(administrateurId, p, liste);
    }

    public Parametres retirerVariete(Long administrateurId, String variete) {
        Parametres p = parametres.lire();
        List<String> liste = new ArrayList<>(p.getVarietes());
        if (!liste.removeIf(v -> v.equalsIgnoreCase(variete))) {
            throw new RegleMetierException("Variété inconnue : " + variete);
        }
        if (liste.isEmpty()) {
            throw new RegleMetierException("Il faut garder au moins une variété.");
        }
        return enregistrerVarietes(administrateurId, p, liste);
    }

    private Parametres enregistrerVarietes(Long administrateurId, Parametres p, List<String> liste) {
        p.setVarietes(liste);
        parametres.enregistrer(p);
        comptes.journaliser(administrateurId, "Mise à jour des variétés", String.join(", ", liste));
        return p;
    }
}
