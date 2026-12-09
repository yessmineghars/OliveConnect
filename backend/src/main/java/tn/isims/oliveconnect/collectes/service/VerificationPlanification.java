package tn.isims.oliveconnect.collectes.service;

import java.time.LocalDate;
import java.util.List;
import tn.isims.oliveconnect.echangesxml.meteo.PrevisionMeteo;

/**
 * Résultat de « include » Vérifier la maturité, les données météo et la capacité du pressoir (fiche 2.4.11),
 * complété par le contrôle des ressources (fiche 2.4.8).
 * erreurs : bloquent la planification ; avertissements : demandent une confirmation (A1).
 */
public record VerificationPlanification(
        double totalKg,
        List<ControleMaturite> maturite,
        PrevisionMeteo meteo,
        boolean meteoFavorable,
        LocalDate dateFavorableProposee,
        Double capaciteRestantePressoir,
        Long pressoirPropose,
        long nbOuvriers,
        long nbTracteurs,
        double capaciteBennesKg,
        List<String> erreurs,
        List<String> avertissements) {

    public boolean bloquee() {
        return !erreurs.isEmpty();
    }
}
