package tn.isims.oliveconnect.commun;

import jakarta.annotation.PreDestroy;
import java.nio.file.Path;
import java.util.UUID;
import org.basex.core.BaseXException;
import org.basex.core.Context;
import org.basex.core.MainOptions;
import org.basex.core.StaticOptions;
import org.basex.core.cmd.Check;
import org.basex.core.cmd.CreateDB;
import org.basex.core.cmd.XQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Étape 8 : la base de données XML native BaseX, « intégrée » à l'application.
 * Pas de serveur BaseX séparé : la bibliothèque BaseX (dépendance Maven) travaille directement
 * dans le dossier backend/basex-data/. Une seule base, nommée « oliveconnect ».
 *
 * Tous les dépôts passent par la méthode {@link #executer} pour lancer leurs requêtes XQuery.
 */
@Component
public class BaseOliveConnect {

    /** Nom de la base BaseX. */
    public static final String NOM = "oliveconnect";

    private static final Logger JOURNAL = LoggerFactory.getLogger(BaseOliveConnect.class);

    /** Le « contexte » BaseX : la base ouverte et ses réglages. */
    private final Context contexte;

    /**
     * Ouvre la base (ou la crée la première fois).
     *
     * @param dossier   dossier des fichiers de la base (application.properties : oliveconnect.base.dossier)
     * @param enMemoire true pour les tests : base temporaire en mémoire, rien n'est écrit sur le disque
     */
    @Autowired
    public BaseOliveConnect(@Value("${oliveconnect.base.dossier:basex-data}") String dossier,
                            @Value("${oliveconnect.base.en-memoire:false}") boolean enMemoire) {
        StaticOptions reglages = new StaticOptions(false);       // false : pas de fichier .basex à lire
        // Tests : un chemin temporaire unique, qui n'existe pas. Ainsi un test ne peut JAMAIS
        // ouvrir la vraie base de backend/basex-data, même si le serveur tourne à côté.
        Path chemin = enMemoire
                ? Path.of(System.getProperty("java.io.tmpdir"), "oliveconnect-memoire-" + UUID.randomUUID())
                : Path.of(dossier).toAbsolutePath();
        reglages.set(StaticOptions.DBPATH, chemin.toString());
        contexte = new Context(reglages);
        try {
            if (enMemoire) {
                contexte.options.set(MainOptions.MAINMEM, true);
                new CreateDB(NOM).execute(contexte);             // base neuve et vide, en mémoire
            } else {
                new Check(NOM).execute(contexte);                // ouvre la base, ou la crée si elle n'existe pas
            }
        } catch (BaseXException e) {
            throw new IllegalStateException("Impossible d'ouvrir la base BaseX (" + e.getMessage() + "). "
                    + "Si la base est abîmée : arrêtez le serveur, supprimez le dossier " + chemin
                    + ", puis relancez (les données de démonstration seront rechargées).", e);
        }
        JOURNAL.info("Base BaseX « {} » ouverte {}", NOM, enMemoire ? "en mémoire (tests)" : "dans " + chemin);
    }

    /** Base en mémoire, pour les tests sans Spring (classe Montage). */
    public static BaseOliveConnect enMemoire() {
        return new BaseOliveConnect("", true);
    }

    /**
     * Lance une requête XQuery et renvoie son résultat sous forme de texte.
     * Les valeurs sont passées en variables externes ($nom), jamais collées dans le texte de la requête
     * (comme les « ? » d'une requête SQL préparée : pas d'injection possible).
     * « synchronized » : une seule requête à la fois.
     *
     * @param requete        la requête XQuery
     * @param nomsEtValeurs  "nom1", valeur1, "nom2", valeur2…
     */
    public synchronized String executer(String requete, Object... nomsEtValeurs) {
        XQuery commande = new XQuery(requete);
        for (int i = 0; i < nomsEtValeurs.length; i += 2) {
            commande.bind((String) nomsEtValeurs[i], String.valueOf(nomsEtValeurs[i + 1]));
        }
        try {
            return commande.execute(contexte);
        } catch (BaseXException e) {
            throw new IllegalStateException("Erreur XQuery : " + e.getMessage(), e);
        }
    }

    /** Ferme proprement la base à l'arrêt du serveur. */
    @PreDestroy
    public void fermer() {
        contexte.close();
    }
}
