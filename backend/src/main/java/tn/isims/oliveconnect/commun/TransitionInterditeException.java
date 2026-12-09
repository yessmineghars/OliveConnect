package tn.isims.oliveconnect.commun;

/**
 * Erreur levée quand on demande un changement de statut absent
 * du diagramme d'états-transitions de la classe.
 */
public class TransitionInterditeException extends RegleMetierException {

    public TransitionInterditeException(String objet, Enum<?> depuis, Enum<?> vers) {
        super("Transition interdite pour " + objet + " : " + depuis + " → " + vers);
    }
}
