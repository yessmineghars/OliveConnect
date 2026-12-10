package tn.isims.oliveconnect.echangesxml.api;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireEchangesXml;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireInteroperabilite;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireInteroperabilite.CompteRenduEchange;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireInteroperabilite.EtatEchange;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireEchangesXml.CompteRendu;
import tn.isims.oliveconnect.echangesxml.service.GestionnaireEchangesXml.ResumeBilan;

/**
 * API des échanges XML (étape 7), réservée à l'administrateur
 * (énoncé : « supervise les imports/exports XML »).
 *   GET  /api/xml/{vergers|ressources|pressoirs|bilan} → télécharge le document XML
 *   POST /api/xml/{vergers|ressources|pressoirs}        → importe un document (corps = texte XML)
 *   POST /api/xml/bilan/lecture                        → relit une archive de bilan
 * Un document refusé donne « 400 XML_INVALIDE » avec la liste des erreurs.
 */
@RestController
@RequestMapping("/api/xml")
public class ControleurEchangesXml {

    private final GestionnaireEchangesXml echanges;
    private final GestionnaireInteroperabilite interoperabilite;
    private final UtilisateurCourant courant;
    private final Clock horloge;

    public ControleurEchangesXml(GestionnaireEchangesXml echanges, GestionnaireInteroperabilite interoperabilite,
                                 UtilisateurCourant courant, Clock horloge) {
        this.echanges = echanges;
        this.interoperabilite = interoperabilite;
        this.courant = courant;
        this.horloge = horloge;
    }

    @GetMapping("/vergers")
    public ResponseEntity<String> exporterVergers() {
        return telecharger("vergers", echangesAdmin().exporterVergers());
    }

    @PostMapping("/vergers")
    public CompteRendu importerVergers(@RequestBody String document) {
        return echangesAdmin().importerVergers(document, courant.id());
    }

    @GetMapping("/ressources")
    public ResponseEntity<String> exporterRessources() {
        return telecharger("ressources", echangesAdmin().exporterRessources());
    }

    @PostMapping("/ressources")
    public CompteRendu importerRessources(@RequestBody String document) {
        return echangesAdmin().importerRessources(document, courant.id());
    }

    @GetMapping("/pressoirs")
    public ResponseEntity<String> exporterPressoirs() {
        return telecharger("pressoirs", echangesAdmin().exporterPressoirs());
    }

    @PostMapping("/pressoirs")
    public CompteRendu importerPressoirs(@RequestBody String document) {
        return echangesAdmin().importerPressoirs(document, courant.id());
    }

    @GetMapping("/bilan")
    public ResponseEntity<String> exporterBilan() {
        return telecharger("bilan-campagne", echangesAdmin().exporterBilan());
    }

    @PostMapping("/bilan/lecture")
    public ResumeBilan lireBilan(@RequestBody String document) {
        return echangesAdmin().lireBilan(document);
    }

    // ------------------------------------------------------------ étape 9 : échanges automatiques

    /** Tableau des échanges automatiques : dernier document de chaque source. */
    @GetMapping("/automatique")
    public List<EtatEchange> etatEchanges() {
        courant.exiger(Administrateur.class);
        return interoperabilite.etat();
    }

    /** Bouton « Lancer les échanges maintenant » (sans attendre les 10 minutes). */
    @PostMapping("/automatique")
    public List<EtatEchange> lancerEchanges() {
        courant.exiger(Administrateur.class);
        return interoperabilite.executerCycle();
    }

    /** Le dernier bulletin de la station météo, tel qu'il est rangé dans BaseX. */
    @GetMapping("/meteo")
    public ResponseEntity<String> bulletinMeteo() {
        courant.exiger(Administrateur.class);
        return telecharger("meteo", interoperabilite.dernierBulletinMeteo());
    }

    /** Import manuel d'un bulletin météo (même traitement que la réception automatique). */
    @PostMapping("/meteo")
    public CompteRenduEchange importerMeteo(@RequestBody String document) {
        courant.exiger(Administrateur.class);
        return interoperabilite.recevoirMeteo(document, courant.id());
    }

    /** Import manuel d'un document de capacité d'un pressoir. */
    @PostMapping("/capacite")
    public CompteRenduEchange importerCapacite(@RequestBody String document) {
        courant.exiger(Administrateur.class);
        return interoperabilite.recevoirCapacite(document, courant.id());
    }

    /** Rapport XML des rendements par verger. */
    @GetMapping("/rendements")
    public ResponseEntity<String> rapportRendements() {
        courant.exiger(Administrateur.class);
        return telecharger("rapport-rendements", interoperabilite.rapportRendements());
    }

    /** Vérifie le profil, puis donne accès au gestionnaire. */
    private GestionnaireEchangesXml echangesAdmin() {
        courant.exiger(Administrateur.class);
        return echanges;
    }

    /** Réponse « fichier à télécharger » : oliveconnect-vergers-2026-12-09.xml */
    private ResponseEntity<String> telecharger(String nom, String xml) {
        return fichierXml("oliveconnect-" + nom + "-" + LocalDate.now(horloge) + ".xml", xml);
    }

    /** Utilisé aussi pour le document d'une alerte. */
    public static ResponseEntity<String> fichierXml(String nomFichier, String xml) {
        return ResponseEntity.ok()
                .contentType(new MediaType("application", "xml", java.nio.charset.StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nomFichier + "\"")
                .body(xml);
    }
}
