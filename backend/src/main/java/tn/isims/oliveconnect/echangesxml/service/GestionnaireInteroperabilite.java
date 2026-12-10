package tn.isims.oliveconnect.echangesxml.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.commun.BaseOliveConnect;
import tn.isims.oliveconnect.comptes.service.GestionnaireComptes;
import tn.isims.oliveconnect.echangesxml.XmlInvalideException;
import tn.isims.oliveconnect.echangesxml.document.DocumentCapacitePressoir;
import tn.isims.oliveconnect.echangesxml.document.DocumentMeteo;
import tn.isims.oliveconnect.echangesxml.document.DocumentRapportRendements;
import tn.isims.oliveconnect.echangesxml.meteo.PrevisionMeteo;
import tn.isims.oliveconnect.echangesxml.meteo.SimulateurMeteo;
import tn.isims.oliveconnect.echangesxml.pressoir.SimulateurPressoir;
import tn.isims.oliveconnect.performances.service.GestionnaireIndicateurs;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.pressoirs.service.GestionnairePressoirs;
import tn.isims.oliveconnect.vergers.depot.DepotVergers;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * Étape 9 — ⚠ classe de contrôle ajoutée : l'INTEROPÉRABILITÉ SIMULÉE (énoncé § 2.4, § 2.5 et § 8).
 *
 * Toutes les 10 minutes (et une fois au démarrage), OliveConnect échange automatiquement des documents XML :
 *  1. il REÇOIT le document {@code <donneesMeteo>} de la station météo simulée (prévisions + maturité) ;
 *  2. il REÇOIT un document {@code <capacitePressoir>} du système de chaque pressoir simulé ;
 *  3. il PUBLIE le rapport {@code <rapportRendements>} (rendements par verger) pour les autres modules.
 * Chaque document reçu est VALIDÉ par son XSD avant tout traitement (refusé en entier s'il est faux),
 * RANGÉ dans la base BaseX (dossier « echanges »), puis APPLIQUÉ (maturité des vergers, capacité des pressoirs).
 * La planification lit ensuite les prévisions dans la base, avec une requête XQuery ({@link #prevoir}).
 */
@Service
@Order(2)   // après le chargement des données de démonstration (DonneesDemonstration, ordre 1)
public class GestionnaireInteroperabilite implements ApplicationRunner {

    /** Ce que montre le tableau « Échanges automatiques » de l'administrateur, pour chaque document. */
    public record EtatEchange(String document, String schema, String sens, LocalDateTime date, boolean accepte,
                              String resume) {
    }

    /** Compte rendu d'un document reçu. */
    public record CompteRenduEchange(String document, String resume) {
    }

    private static final Logger JOURNAL_SERVEUR = LoggerFactory.getLogger(GestionnaireInteroperabilite.class);

    private final SimulateurMeteo station;
    private final SimulateurPressoir systemePressoir;
    private final ServiceXml xml;
    private final BaseOliveConnect base;
    private final DepotVergers vergers;
    private final GestionnairePressoirs pressoirs;
    private final GestionnaireIndicateurs indicateurs;
    private final GestionnaireComptes comptes;
    private final Clock horloge;
    /** Dernier échange de chaque document (« meteo », « capacite », « rendements »). */
    private final Map<String, EtatEchange> derniers = new ConcurrentHashMap<>();

    public GestionnaireInteroperabilite(SimulateurMeteo station, SimulateurPressoir systemePressoir, ServiceXml xml,
                                        BaseOliveConnect base, DepotVergers vergers, GestionnairePressoirs pressoirs,
                                        GestionnaireIndicateurs indicateurs, GestionnaireComptes comptes,
                                        Clock horloge) {
        this.station = station;
        this.systemePressoir = systemePressoir;
        this.xml = xml;
        this.base = base;
        this.vergers = vergers;
        this.pressoirs = pressoirs;
        this.indicateurs = indicateurs;
        this.comptes = comptes;
        this.horloge = horloge;
    }

    /** Au démarrage du serveur : un premier échange, pour avoir tout de suite les prévisions. */
    @Override
    public void run(ApplicationArguments arguments) {
        executerCycle();
    }

    /**
     * Un cycle d'échanges automatiques : météo, capacité de chaque pressoir, rapport des rendements.
     * Appelé par Spring toutes les 10 minutes (oliveconnect.echanges.periode), ou par le bouton de l'administrateur.
     * Un document refusé n'arrête pas les autres échanges.
     */
    @Scheduled(initialDelayString = "${oliveconnect.echanges.periode:PT10M}",
               fixedDelayString = "${oliveconnect.echanges.periode:PT10M}")
    public synchronized List<EtatEchange> executerCycle() {
        essayer(() -> recevoirMeteo(station.emettre(), null));
        for (Pressoir p : pressoirs.lister()) {
            essayer(() -> recevoirCapacite(systemePressoir.emettre(p), null));
        }
        essayer(this::publierRapportRendements);
        return etat();
    }

    /** Les derniers échanges, dans l'ordre météo → capacité → rendements. */
    public List<EtatEchange> etat() {
        List<EtatEchange> liste = new ArrayList<>();
        for (String cle : List.of("meteo", "capacite", "rendements")) {
            if (derniers.containsKey(cle)) {
                liste.add(derniers.get(cle));
            }
        }
        return liste;
    }

    // ------------------------------------------------------------ 1. station météo

    /**
     * Réception d'un document {@code <donneesMeteo>} : automatique (administrateurId = null) ou importé par
     * l'administrateur. Validé par meteo.xsd, rangé dans la base (echanges/meteo.xml : le dernier bulletin
     * remplace le précédent), puis les mesures de maturité sont appliquées aux vergers.
     */
    public synchronized CompteRenduEchange recevoirMeteo(String texte, Long administrateurId) {
        DocumentMeteo doc = valider(texte, DocumentMeteo.class, "meteo.xsd", "meteo", administrateurId);
        List<String> erreurs = new ArrayList<>();
        for (DocumentMeteo.MesureMaturite m : doc.getMesures()) {
            if (vergers.trouverParId(m.getVergerId()).isEmpty()) {
                erreurs.add("Mesure de maturité : le verger n°" + m.getVergerId() + " n'existe pas dans OliveConnect.");
            }
        }
        refuserSi(erreurs, "meteo", administrateurId);

        ranger("echanges/meteo.xml", texte);
        int vergersMisAJour = 0;
        for (DocumentMeteo.MesureMaturite m : doc.getMesures()) {
            Verger v = vergers.trouverParId(m.getVergerId()).orElseThrow();
            boolean change = v.getNiveauMaturite() != m.getNiveauMaturite();
            if (change || v.getDateMiseAJour() == null) {
                v.setNiveauMaturite(m.getNiveauMaturite());
                v.setDateMiseAJour(m.getDateMesure());
                vergers.enregistrer(v);
                vergersMisAJour += change ? 1 : 0;
            }
        }
        String resume = doc.getPrevisions().size() + " prévision(s), " + doc.getMesures().size()
                + " mesure(s) de maturité, " + vergersMisAJour + " verger(s) mis à jour";
        return conclure("meteo", "meteo.xsd", resume, administrateurId, vergersMisAJour > 0);
    }

    /**
     * Prévision météo d'un jour, lue dans le dernier bulletin rangé dans la base (requête XQuery) ;
     * null si la station n'a rien annoncé pour ce jour (au-delà de 15 jours).
     */
    public PrevisionMeteo prevoir(LocalDate jour) {
        String resultat = base.executer("""
                declare namespace oc = 'http://www.isims.tn/oliveconnect';
                declare variable $jour external;
                for $p in db:get('oliveconnect', 'echanges/meteo.xml')/oc:donneesMeteo/oc:prevision[oc:date = $jour]
                return $p/oc:pluieMm || '|' || $p/oc:libelle""",
                "jour", jour);
        if (resultat.isBlank()) {
            return null;
        }
        String[] morceaux = resultat.trim().split("\\|", 2);
        return new PrevisionMeteo(jour, Integer.parseInt(morceaux[0]), morceaux[1]);
    }

    // ------------------------------------------------------------ 2. système d'un pressoir

    /** Réception d'un document {@code <capacitePressoir>} : validé, rangé, puis la capacité est mise à jour. */
    public synchronized CompteRenduEchange recevoirCapacite(String texte, Long administrateurId) {
        DocumentCapacitePressoir doc = valider(texte, DocumentCapacitePressoir.class, "capacite-pressoir.xsd",
                "capacite", administrateurId);
        Pressoir p = pressoirs.lister().stream().filter(x -> x.getId().equals(doc.getPressoirId())).findFirst()
                .orElse(null);
        if (p == null) {
            refuserSi(List.of("Le pressoir n°" + doc.getPressoirId() + " n'existe pas dans OliveConnect."),
                    "capacite", administrateurId);
        }
        ranger("echanges/capacite-pressoir-" + doc.getPressoirId() + ".xml", texte);
        boolean change = Math.abs(p.getCapaciteDisponibleKg() - doc.getCapaciteDisponibleKg()) >= 0.01;
        pressoirs.mettreAJourCapacite(p.getId(), doc.getCapaciteDisponibleKg());
        String resume = p.getNom() + " : " + Math.round(doc.getCapaciteDisponibleKg()) + " kg disponibles";
        return conclure("capacite", "capacite-pressoir.xsd", resume, administrateurId, change);
    }

    // ------------------------------------------------------------ 3. rapport des rendements

    /** Le rapport XML des rendements par verger (mêmes chiffres que le tableau de bord), validé par son XSD. */
    public String rapportRendements() {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        return xml.serialiser(new DocumentRapportRendements(GestionnaireEchangesXml.campagne(maintenant.toLocalDate()),
                maintenant, indicateurs.calculer()), "rapport-rendements.xsd");
    }

    /** Publication : le rapport est rangé dans la base (echanges/rapport-rendements.xml) pour les autres modules. */
    public synchronized CompteRenduEchange publierRapportRendements() {
        DocumentRapportRendements doc = xml.deserialiser(ranger("echanges/rapport-rendements.xml", rapportRendements()),
                DocumentRapportRendements.class, "rapport-rendements.xsd");
        String resume = "Campagne " + doc.getCampagne() + " : " + doc.getVergers().size() + " verger(s) récolté(s), "
                + doc.getSynthese().getTotalRecolteKg().stripTrailingZeros().toPlainString() + " kg";
        derniers.put("rendements", new EtatEchange("rendements", "rapport-rendements.xsd", "envoyé",
                LocalDateTime.now(horloge), true, resume));
        return new CompteRenduEchange("rendements", resume);
    }

    /** Le dernier document reçu de la station météo, tel qu'il est rangé dans la base. */
    public String dernierBulletinMeteo() {
        return base.executer("db:get('oliveconnect', 'echanges/meteo.xml')");
    }

    // ------------------------------------------------------------ outils

    /** Validation XSD + lecture JAXB ; un document refusé est noté (tableau et journal) avant l'erreur. */
    private <T> T valider(String texte, Class<T> classe, String schema, String cle, Long administrateurId) {
        try {
            return xml.deserialiser(texte, classe, schema);
        } catch (XmlInvalideException e) {
            noterRefus(cle, schema, e.getErreurs(), administrateurId);
            throw e;
        }
    }

    private void refuserSi(List<String> erreurs, String cle, Long administrateurId) {
        if (!erreurs.isEmpty()) {
            String schema = cle.equals("meteo") ? "meteo.xsd" : "capacite-pressoir.xsd";
            noterRefus(cle, schema, erreurs, administrateurId);
            throw new XmlInvalideException("Le document respecte le schéma, mais il ne peut pas être chargé.", erreurs);
        }
    }

    private void noterRefus(String cle, String schema, List<String> erreurs, Long administrateurId) {
        String resume = "Refusé : " + (erreurs.isEmpty() ? "document invalide" : erreurs.get(0))
                + (erreurs.size() > 1 ? " (+ " + (erreurs.size() - 1) + " autre(s) erreur(s))" : "");
        derniers.put(cle, new EtatEchange(cle, schema, "reçu", LocalDateTime.now(horloge), false, resume));
        comptes.journaliser(administrateurId, "Échange XML refusé (" + cle + ")", resume);
    }

    /** Range le document dans la base BaseX (db:put remplace la version précédente) et le renvoie. */
    private String ranger(String chemin, String texte) {
        base.executer("""
                declare variable $xml external;
                declare variable $chemin external;
                db:put('oliveconnect', parse-xml($xml), $chemin)""",
                "xml", texte, "chemin", chemin);
        return texte;
    }

    /**
     * Fin d'une réception : tableau mis à jour. Journal seulement pour un import de l'administrateur
     * ou quand des données ont changé (sinon le journal recevrait une ligne toutes les 10 minutes).
     */
    private CompteRenduEchange conclure(String cle, String schema, String resume, Long administrateurId,
                                         boolean donneesModifiees) {
        derniers.put(cle, new EtatEchange(cle, schema, "reçu", LocalDateTime.now(horloge), true, resume));
        if (administrateurId != null || donneesModifiees) {
            comptes.journaliser(administrateurId, "Échange XML reçu (" + cle + ")", resume);
        }
        return new CompteRenduEchange(cle, resume);
    }

    /** Un échange automatique qui échoue n'empêche pas les suivants ; l'erreur est écrite dans le terminal. */
    private static void essayer(Runnable echange) {
        try {
            echange.run();
        } catch (RuntimeException e) {
            JOURNAL_SERVEUR.warn("Échange automatique refusé : {}", e.getMessage());
        }
    }
}
