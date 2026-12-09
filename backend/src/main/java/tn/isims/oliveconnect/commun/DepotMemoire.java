package tn.isims.oliveconnect.commun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Dépôt rangé en mémoire (une table « identifiant → objet »).
 * Provisoire : les données sont perdues à l'arrêt du serveur ; BaseX les gardera à l'étape 8.
 * « synchronized » : deux requêtes simultanées ne peuvent pas modifier la table en même temps.
 */
public abstract class DepotMemoire<T extends Identifiable> implements Depot<T> {

    /** La table, triée par identifiant. */
    private final Map<Long, T> objets = new TreeMap<>();

    /** Dernier identifiant donné (comme un compteur de tickets). */
    private long dernierId = 0;

    @Override
    public synchronized T enregistrer(T objet) {
        if (objet.getId() == null) {
            objet.setId(++dernierId);                       // nouvel objet : ticket suivant
        } else {
            dernierId = Math.max(dernierId, objet.getId()); // objet déjà numéroté (données de démonstration)
        }
        objets.put(objet.getId(), objet);
        return objet;
    }

    @Override
    public synchronized Optional<T> trouverParId(Long id) {
        return Optional.ofNullable(id == null ? null : objets.get(id));
    }

    @Override
    public synchronized List<T> lister() {
        return new ArrayList<>(objets.values());
    }

    @Override
    public synchronized void supprimer(Long id) {
        objets.remove(id);
    }
}
