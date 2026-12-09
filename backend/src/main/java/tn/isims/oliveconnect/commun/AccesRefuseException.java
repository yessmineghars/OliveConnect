package tn.isims.oliveconnect.commun;

/**
 * Erreur levée quand un utilisateur agit sur un objet qui n'est pas le sien
 * (ex. un agriculteur qui veut modifier le verger d'un autre).
 */
public class AccesRefuseException extends RuntimeException {

    public AccesRefuseException(String message) {
        super(message);
    }
}
