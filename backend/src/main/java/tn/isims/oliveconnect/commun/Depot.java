package tn.isims.oliveconnect.commun;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Dépôt (DAO) générique : range et retrouve les objets d'une classe métier.
 * Les services ne connaissent que cette interface : on pourra remplacer le rangement
 * en mémoire (étape 4) par BaseX (étape 8) sans toucher aux services.
 *
 * @param <T> la classe métier rangée (ex. Recolte)
 */
public interface Depot<T extends Identifiable> {

    /** Ajoute l'objet (un identifiant lui est donné s'il n'en a pas) ou le met à jour. */
    T enregistrer(T objet);

    /** L'objet de cet identifiant, ou « vide » s'il n'existe pas. */
    Optional<T> trouverParId(Long id);

    /** Tous les objets, triés par identifiant. */
    List<T> lister();

    /** Supprime l'objet de cet identifiant (sans effet s'il n'existe pas). */
    void supprimer(Long id);

    /** Les objets qui vérifient une condition (utilisé par les recherches des dépôts). */
    default List<T> filtrer(Predicate<T> condition) {
        return lister().stream()
                .filter(condition)
                .sorted(Comparator.comparing(Identifiable::getId))
                .toList();
    }
}
