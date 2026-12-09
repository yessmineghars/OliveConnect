package tn.isims.oliveconnect.ressources.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.ressources.depot.DepotRessources;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.ressources.modele.Materiel;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.ressources.modele.Tracteur;

/**
 * ⚠ Classe de contrôle ajoutée : matériels (tracteurs, bennes, approvisionnements) — fiche 2.4.14,
 * cycle de vie fig. 3.15 (panne, fin de maintenance, irréparable, suppression).
 */
@Service
public class GestionnaireMateriels {

    /** En dessous de ce stock, un approvisionnement est signalé « Stock faible ». */
    public static final double SEUIL_STOCK = 5;

    private final DepotRessources ressources;
    private final GestionnaireAffectations affectations;
    private final Clock horloge;

    public GestionnaireMateriels(DepotRessources ressources, GestionnaireAffectations affectations, Clock horloge) {
        this.ressources = ressources;
        this.affectations = affectations;
        this.horloge = horloge;
    }

    public List<Ressource> lister() {
        return ressources.listerMateriels();
    }

    /** Approvisionnements : matériels simples (ni tracteur ni benne), gérés en stock. */
    public List<Materiel> approvisionnements() {
        return ressources.listerMateriels().stream()
                .filter(r -> r.getClass() == Materiel.class)
                .map(r -> (Materiel) r)
                .toList();
    }

    public boolean stockFaible(Materiel m) {
        return m.getQuantite() < SEUIL_STOCK;
    }

    public Materiel consulter(Long id) {
        return ressources.trouverParId(id)
                .filter(r -> r instanceof Materiel)
                .map(r -> (Materiel) r)
                .orElseThrow(() -> new ObjetIntrouvableException("Matériel", id));
    }

    // ------------------------------------------------------------ ajouter / modifier

    public Materiel ajouter(Long responsableLogistiqueId, DonneesMateriel d) {
        verifierNom(d.nom());
        verifierReferenceLibre(d.reference(), null);
        Materiel m = switch (d.type() == null ? "" : d.type()) {
            case "Tracteur" -> new Tracteur(d.nom().trim(), d.reference(), d.modele() == null ? "" : d.modele().trim());
            case "Benne" -> new Benne(d.nom().trim(), d.reference(), d.capaciteKg() == null ? 0 : d.capaciteKg());
            case "Materiel" -> new Materiel(d.nom().trim(), d.reference(), d.typeMateriel(),
                    d.quantite() == null ? 0 : d.quantite());
            default -> throw new RegleMetierException("Type de matériel inconnu : choisissez Tracteur, Benne ou Materiel.");
        };
        m.setResponsableLogistiqueId(responsableLogistiqueId);
        m.setDateMiseAJour(LocalDateTime.now(horloge));
        return (Materiel) ressources.enregistrer(m);
    }

    public Materiel modifier(Long id, DonneesMateriel d) {
        Materiel m = consulter(id);
        verifierNom(d.nom());
        verifierReferenceLibre(d.reference(), id);
        if (d.reference() <= 0) {
            throw new RegleMetierException("L'identifiant du matériel doit être un entier positif.");
        }
        m.setNom(d.nom().trim());
        m.setReference(d.reference());
        if (m instanceof Tracteur t) {
            t.setModele(d.modele() == null ? "" : d.modele().trim());
        } else if (m instanceof Benne b) {
            if (d.capaciteKg() == null || d.capaciteKg() <= 0) {
                throw new RegleMetierException("La capacité de la benne doit être supérieure à 0.");     // E1
            }
            b.setCapaciteKg(d.capaciteKg());
        } else {
            if (d.quantite() == null || d.quantite() < 0) {
                throw new RegleMetierException("La quantité ne peut pas être négative.");
            }
            m.setTypeMateriel(d.typeMateriel());
            m.setQuantite(d.quantite());
        }
        m.setDateMiseAJour(LocalDateTime.now(horloge));
        return (Materiel) ressources.enregistrer(m);
    }

    // ------------------------------------------------------------ cycle de vie (fig. 3.15)

    /** signalerPanne : Disponible ou Affecté → En maintenance ; retiré des tournées planifiées (E2). */
    public Materiel signalerPanne(Long id, boolean confirmer) {
        Materiel m = consulter(id);
        affectations.retirerDesTournees(m, LocalDate.now(horloge), LocalDate.MAX, confirmer);
        m.signalerPanne();
        return enregistrer(m);
    }

    /** finMaintenance : En maintenance → Disponible. */
    public Materiel finMaintenance(Long id) {
        Materiel m = consulter(id);
        m.finMaintenance();
        return enregistrer(m);
    }

    /** declarerIrreparable : En maintenance → Hors service. */
    public Materiel declarerIrreparable(Long id) {
        Materiel m = consulter(id);
        m.declarerIrreparable();
        return enregistrer(m);
    }

    /** supprimerMateriel : seulement depuis « Hors service » (fig. 3.15). */
    public void supprimer(Long id) {
        Materiel m = consulter(id);
        if (!m.estSupprimable()) {
            throw new RegleMetierException("Un matériel ne peut être supprimé que s'il est « Hors service » "
                    + "(signaler la panne, puis le déclarer irréparable).");
        }
        affectations.supprimerIndisponibilites(id);
        ressources.supprimer(id);
    }

    /** Entrée (+) ou sortie (−) de stock d'un approvisionnement. */
    public Materiel mouvementStock(Long id, double variation) {
        Materiel m = consulter(id);
        if (variation == 0) {
            throw new RegleMetierException("Indiquez une entrée (+) ou une sortie (−) non nulle.");
        }
        m.mouvementStock(variation);
        return enregistrer(m);
    }

    // ------------------------------------------------------------ outils

    private Materiel enregistrer(Materiel m) {
        m.setDateMiseAJour(LocalDateTime.now(horloge));
        return (Materiel) ressources.enregistrer(m);
    }

    private static void verifierNom(String nom) {
        if (nom == null || nom.trim().length() < 2) {
            throw new RegleMetierException("Le nom doit contenir au moins 2 caractères.");
        }
    }

    /** E1 : identifiant de matériel unique. */
    private void verifierReferenceLibre(int reference, Long idIgnore) {
        boolean pris = ressources.listerMateriels().stream()
                .anyMatch(r -> ((Materiel) r).getReference() == reference && !r.getId().equals(idIgnore));
        if (pris) {
            throw new RegleMetierException("Cet identifiant est déjà utilisé par un autre matériel.");
        }
    }
}
