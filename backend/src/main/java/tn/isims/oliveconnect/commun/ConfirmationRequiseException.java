package tn.isims.oliveconnect.commun;

import java.util.List;

/**
 * L'opération est possible mais présente des risques (météo, maturité) :
 * l'utilisateur doit confirmer, puis renvoyer sa demande avec « confirmer = vrai » (scénario A1 de 2.4.11).
 */
public class ConfirmationRequiseException extends RegleMetierException {

    private final List<String> avertissements;

    public ConfirmationRequiseException(List<String> avertissements) {
        super("Conditions défavorables : " + String.join(" ", avertissements) + " Confirmez pour continuer.");
        this.avertissements = List.copyOf(avertissements);
    }

    public List<String> getAvertissements() {
        return avertissements;
    }
}
