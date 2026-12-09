package tn.isims.oliveconnect.collectes.service;

import java.time.LocalDate;
import java.util.List;

/**
 * Formulaire de planification d'une tournée (classe frontière IHM_Planification).
 * confirmer : vrai quand le responsable a accepté les avertissements (météo, maturité).
 */
public record DonneesTournee(LocalDate date, int creneau, Long chefEquipeId, Long pressoirId,
                             List<Long> recolteIds, List<Long> ressourceIds,
                             boolean notifierAgriculteurs, boolean confirmer) {

    /** Constructeur « compact » : une liste absente devient une liste vide. */
    public DonneesTournee {
        recolteIds = recolteIds == null ? List.of() : List.copyOf(recolteIds);
        ressourceIds = ressourceIds == null ? List.of() : List.copyOf(ressourceIds);
    }
}
