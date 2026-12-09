package tn.isims.oliveconnect.echangesxml.api;

import java.time.Clock;
import java.time.LocalDate;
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
    private final UtilisateurCourant courant;
    private final Clock horloge;

    public ControleurEchangesXml(GestionnaireEchangesXml echanges, UtilisateurCourant courant, Clock horloge) {
        this.echanges = echanges;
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
