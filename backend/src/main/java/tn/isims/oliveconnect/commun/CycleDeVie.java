package tn.isims.oliveconnect.commun;

import java.util.Set;

/**
 * Une énumération de statuts qui connaît son diagramme d'états-transitions.
 * Chaque valeur indique les statuts vers lesquels elle peut évoluer.
 *
 * @param <S> l'énumération elle-même (ex. StatutRecolte)
 */
public interface CycleDeVie<S extends Enum<S>> {

    /** Statuts suivants autorisés depuis ce statut. */
    Set<S> suivants();

    /** Vrai si le diagramme autorise le passage vers « cible ». */
    default boolean peutPasserA(S cible) {
        return suivants().contains(cible);
    }

    /** Vrai si aucun statut ne suit (état final). */
    default boolean estFinal() {
        return suivants().isEmpty();
    }
}
