package tn.isims.oliveconnect.commun;

/** Erreur levée quand une requête arrive sans utilisateur connecté (réponse 401). */
public class NonConnecteException extends RuntimeException {

    public NonConnecteException() {
        super("Vous devez être connecté.");
    }
}
