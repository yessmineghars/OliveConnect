package tn.isims.oliveconnect.commun;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.xml.namespace.QName;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/**
 * Étape 8 : dépôt (DAO) rangé dans la base XML native BaseX. Remplace l'ancien DepotMemoire.
 *
 * Rangement : UN document XML par objet, dans un « dossier » de la base.
 *   ex. le verger n°3 → document vergers/3.xml :
 *   {@code <verger xmlns="http://www.isims.tn/oliveconnect" id="3" agriculteurRef="2"><nom>…</nom>…</verger>}
 * Le XML est produit par JAXB avec les annotations de l'étape 7 : c'est le même XML que celui
 * des documents exportés (cohérence entre la base et les documents XML, énoncé § 2.6).
 *
 * Chaque opération est une requête XQuery :
 *   enregistrer → db:put     trouverParId → db:get     lister → db:get     supprimer → db:delete
 *
 * @param <T> la classe métier rangée (ex. Verger)
 */
public abstract class DepotBaseX<T extends Identifiable> implements Depot<T> {

    /** Espace de noms OliveConnect (le même que dans les XSD). */
    public static final String ESPACE_DE_NOMS = "http://www.isims.tn/oliveconnect";

    /** Début commun des requêtes : le préfixe oc, comme dans les XPath des XSD. */
    private static final String PROLOGUE = "declare namespace oc = 'http://www.isims.tn/oliveconnect';\n";

    /** Contextes JAXB déjà préparés, un par dépôt (les préparer est lent ; ils servent à tous les montages). */
    private static final Map<Class<?>, JAXBContext> CONTEXTES = new ConcurrentHashMap<>();

    private final BaseOliveConnect base;
    /** Dossier de la base (ex. "vergers"). */
    private final String dossier;
    /** Classe Java → nom de l'élément XML (plusieurs pour Ressource et Utilisateur : une par sous-classe). */
    private final Map<Class<? extends T>, String> elements;
    private final JAXBContext jaxb;
    /** Dernier identifiant donné (relu dans la base au démarrage). */
    private long dernierId;

    /** Dépôt d'une seule classe (ex. Verger rangé dans des éléments {@code <verger>}). */
    protected DepotBaseX(BaseOliveConnect base, String dossier, Class<? extends T> classe, String element) {
        this(base, dossier, Map.of(classe, element));
    }

    /** Dépôt d'une hiérarchie (ex. Ouvrier → {@code <ouvrier>}, Tracteur → {@code <tracteur>}…). */
    protected DepotBaseX(BaseOliveConnect base, String dossier, Map<Class<? extends T>, String> elements) {
        this.base = base;
        this.dossier = dossier;
        this.elements = elements;
        this.jaxb = CONTEXTES.computeIfAbsent(getClass(), d -> creerContexte(elements.keySet()));
        // Les objets déjà dans la base gardent leur numéro : on repart du plus grand.
        this.dernierId = lister().stream().mapToLong(Identifiable::getId).max().orElse(0);
    }

    @Override
    public synchronized T enregistrer(T objet) {
        if (objet.getId() == null) {
            objet.setId(++dernierId);                       // nouvel objet : numéro suivant
        } else {
            dernierId = Math.max(dernierId, objet.getId()); // objet déjà numéroté
        }
        // db:put ajoute le document, ou le remplace s'il existe déjà (mise à jour)
        base.executer(PROLOGUE + """
                declare variable $xml external;
                declare variable $chemin external;
                db:put('oliveconnect', parse-xml($xml), $chemin)""",
                "xml", versXml(objet), "chemin", chemin(objet.getId()));
        return objet;
    }

    @Override
    public synchronized Optional<T> trouverParId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        String xml = base.executer(PROLOGUE + """
                declare variable $chemin external;
                <liste>{ db:get('oliveconnect', $chemin)/* }</liste>""",
                "chemin", chemin(id));
        return depuisXml(xml).stream().findFirst();
    }

    @Override
    public synchronized List<T> lister() {
        String xml = base.executer(PROLOGUE + """
                declare variable $dossier external;
                <liste>{ db:get('oliveconnect', $dossier)/* }</liste>""",
                "dossier", dossier);
        return depuisXml(xml);
    }

    @Override
    public synchronized void supprimer(Long id) {
        base.executer(PROLOGUE + """
                declare variable $chemin external;
                db:delete('oliveconnect', $chemin)""",
                "chemin", chemin(id));
    }

    /**
     * Recherche XQuery : les objets du dossier dont l'élément vérifie la condition (un prédicat XPath).
     * La valeur cherchée est passée dans la variable $valeur.
     * ex. rechercher("@agriculteurRef = $valeur", 2) →
     *     db:get('oliveconnect', 'vergers')/*[@agriculteurRef = $valeur]
     */
    protected synchronized List<T> rechercher(String condition, Object valeur) {
        String xml = base.executer(PROLOGUE + """
                declare variable $dossier external;
                declare variable $valeur external;
                <liste>{ db:get('oliveconnect', $dossier)/*[""" + condition + "] }</liste>",
                "dossier", dossier, "valeur", valeur);
        return depuisXml(xml);
    }

    /** Recherche XQuery sans valeur (ex. rechercher("self::oc:ouvrier") : les ouvriers seulement). */
    protected List<T> rechercher(String condition) {
        return rechercher(condition, "");
    }

    /** Chemin du document d'un objet dans la base (ex. "vergers/3.xml"). */
    private String chemin(Long id) {
        return dossier + "/" + id + ".xml";
    }

    // ------------------------------------------------------------------------------------------
    // Objet Java ⇄ texte XML (JAXB, comme à l'étape 7)
    // ------------------------------------------------------------------------------------------

    /** Sérialisation : l'objet devient un élément XML (ex. {@code <verger id="3" …>}). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private String versXml(T objet) {
        String nom = elements.get(objet.getClass());
        if (nom == null) {
            throw new IllegalArgumentException("Classe non prévue dans ce dépôt : " + objet.getClass().getSimpleName());
        }
        try {
            Marshaller m = jaxb.createMarshaller();
            m.setProperty(Marshaller.JAXB_FRAGMENT, true);  // pas de ligne <?xml …?> : un simple élément
            StringWriter texte = new StringWriter();
            m.marshal(new JAXBElement(new QName(ESPACE_DE_NOMS, nom), objet.getClass(), objet), texte);
            return texte.toString();
        } catch (JAXBException e) {
            throw new IllegalStateException("Sérialisation XML impossible : " + e.getMessage(), e);
        }
    }

    /**
     * Désérialisation : {@code <liste>}{@code <verger …/>}{@code <verger …/>}{@code </liste>} → liste d'objets,
     * triée par identifiant. Le nom de chaque élément indique la classe à recréer.
     */
    private List<T> depuisXml(String xml) {
        try {
            DocumentBuilderFactory fabrique = DocumentBuilderFactory.newInstance();
            fabrique.setNamespaceAware(true);
            Element liste = fabrique.newDocumentBuilder().parse(new InputSource(new StringReader(xml))).getDocumentElement();
            Unmarshaller u = jaxb.createUnmarshaller();
            List<T> objets = new ArrayList<>();
            for (Node n = liste.getFirstChild(); n != null; n = n.getNextSibling()) {
                if (n instanceof Element e) {
                    objets.add(u.unmarshal(e, classeDe(e.getLocalName())).getValue());
                }
            }
            objets.sort(Comparator.comparing(Identifiable::getId));
            return objets;
        } catch (Exception e) {
            throw new IllegalStateException("Lecture XML impossible : " + e.getMessage(), e);
        }
    }

    /** Classe Java correspondant à un nom d'élément (ex. "tracteur" → Tracteur). */
    private Class<? extends T> classeDe(String nomElement) {
        return elements.entrySet().stream()
                .filter(e -> e.getValue().equals(nomElement))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Élément inconnu dans " + dossier + " : " + nomElement));
    }

    private static JAXBContext creerContexte(java.util.Set<? extends Class<?>> classes) {
        try {
            return JAXBContext.newInstance(classes.toArray(Class[]::new));
        } catch (JAXBException e) {
            throw new IllegalStateException("Contexte JAXB impossible : " + e.getMessage(), e);
        }
    }
}
