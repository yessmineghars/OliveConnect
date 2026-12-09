package tn.isims.oliveconnect.commun;

/**
 * Erreur levée quand une opération viole une règle métier
 * (ex. quantité négative, motif de refus vide).
 * Les contrôleurs REST la traduiront en réponse « 400 / 409 » à l'étape 4.
 */
public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }
}
