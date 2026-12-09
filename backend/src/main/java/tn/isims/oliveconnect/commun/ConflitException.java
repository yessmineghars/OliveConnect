package tn.isims.oliveconnect.commun;

/**
 * Règle métier violée parce qu'un objet semblable existe déjà (doublon).
 * On garde son identifiant : l'écran peut proposer de l'ouvrir.
 */
public class ConflitException extends RegleMetierException {

    /** Identifiant de l'objet déjà existant. */
    private final Long idExistant;

    public ConflitException(String message, Long idExistant) {
        super(message);
        this.idExistant = idExistant;
    }

    public Long getIdExistant() {
        return idExistant;
    }
}
