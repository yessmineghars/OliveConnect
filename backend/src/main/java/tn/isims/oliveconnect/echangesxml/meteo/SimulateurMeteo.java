package tn.isims.oliveconnect.echangesxml.meteo;

import java.time.LocalDate;
import org.springframework.stereotype.Component;

/**
 * Service météo SIMULÉ (décision 8 : simulateur Java dans le même projet).
 * Règle fixe et prévisible, identique à celle du front (regles-metier.js), pour pouvoir
 * tester le scénario A1 « pluie annoncée ». À l'étape 9, la prévision sera échangée
 * sous forme de document XML validé par un XSD.
 */
@Component
public class SimulateurMeteo {

    public PrevisionMeteo prevoir(LocalDate jour) {
        int graine = (jour.getYear() * 372 + jour.getMonthValue() * 31 + jour.getDayOfMonth()) % 7;
        int pluieMm = graine == 3 ? 12 : graine == 5 ? 3 : 0;
        String libelle = pluieMm == 0 ? "Temps sec" : "Pluie prévue (" + pluieMm + " mm)";
        return new PrevisionMeteo(jour, pluieMm, libelle);
    }
}
