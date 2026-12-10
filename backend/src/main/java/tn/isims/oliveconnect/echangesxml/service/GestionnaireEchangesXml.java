package tn.isims.oliveconnect.echangesxml.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.collectes.depot.DepotDemandesModification;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltes;
import tn.isims.oliveconnect.collectes.depot.DepotSuivisTournee;
import tn.isims.oliveconnect.collectes.depot.DepotTournees;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.Tournee;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.service.GestionnaireComptes;
import tn.isims.oliveconnect.echangesxml.XmlInvalideException;
import tn.isims.oliveconnect.echangesxml.document.DocumentBilanCampagne;
import tn.isims.oliveconnect.echangesxml.document.DocumentPressoirs;
import tn.isims.oliveconnect.echangesxml.document.DocumentRessources;
import tn.isims.oliveconnect.echangesxml.document.DocumentSignalements;
import tn.isims.oliveconnect.echangesxml.document.DocumentVergers;
import tn.isims.oliveconnect.pressoirs.depot.DepotPressoirs;
import tn.isims.oliveconnect.pressoirs.depot.DepotReceptions;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;
import tn.isims.oliveconnect.ressources.depot.DepotAffectations;
import tn.isims.oliveconnect.ressources.depot.DepotDisponibilites;
import tn.isims.oliveconnect.ressources.depot.DepotRessources;
import tn.isims.oliveconnect.ressources.modele.Disponibilite;
import tn.isims.oliveconnect.ressources.modele.Ressource;
import tn.isims.oliveconnect.signalements.depot.DepotSuivisSignalement;
import tn.isims.oliveconnect.signalements.modele.Signalement;
import tn.isims.oliveconnect.signalements.service.GestionnaireSignalements;
import tn.isims.oliveconnect.vergers.depot.DepotVergers;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * ⚠ Classe de contrôle ajoutée (paquetage echangesxml) : les échanges XML de l'énoncé (§2.4 à 2.6).
 *
 * Situation 1 — RÉFÉRENTIELS (énoncé §8 : « vergers, ressources, pressoirs ») :
 *   export (objets → XML) et import (XML → objets, puis enregistrement : créés ou mis à jour).
 * Situation 2 — BILAN DE CAMPAGNE (exemple de l'énoncé §2.4) :
 *   export d'archive, puis relecture d'une archive (les objets sont reconstruits et comptés).
 * Et le document XML d'une alerte (fiche 2.4.5 : « document XML de l'alerte valide selon le schéma »).
 *
 * Toute la traduction et la validation XSD sont faites par ServiceXml.
 */
@Service
public class GestionnaireEchangesXml {

    /** Résultat d'un import : combien d'objets ont été créés et mis à jour. */
    public record CompteRendu(String document, int crees, int misAJour) {
    }

    /** Ce que contient une archive de bilan relue (objets reconstruits). */
    public record ResumeBilan(String campagne, LocalDateTime dateExport, int vergers, int ressources,
                              int pressoirs, int tournees, int recoltes, int receptions, double totalRecolteKg) {
    }

    private final ServiceXml xml;
    private final DepotVergers vergers;
    private final DepotRessources ressources;
    private final DepotDisponibilites disponibilites;
    private final DepotPressoirs pressoirs;
    private final DepotTournees tournees;
    private final DepotAffectations affectations;
    private final DepotSuivisTournee suivisTournee;
    private final DepotDemandesModification demandesModification;
    private final DepotRecoltes recoltes;
    private final DepotReceptions receptions;
    private final DepotSuivisSignalement suivisSignalement;
    private final DepotUtilisateurs utilisateurs;
    private final GestionnaireSignalements gestionnaireSignalements;
    private final GestionnaireComptes comptes;
    private final Clock horloge;

    public GestionnaireEchangesXml(ServiceXml xml, DepotVergers vergers, DepotRessources ressources,
                                   DepotDisponibilites disponibilites, DepotPressoirs pressoirs,
                                   DepotTournees tournees, DepotAffectations affectations,
                                   DepotSuivisTournee suivisTournee, DepotDemandesModification demandesModification,
                                   DepotRecoltes recoltes,
                                   DepotReceptions receptions, DepotSuivisSignalement suivisSignalement,
                                   DepotUtilisateurs utilisateurs, GestionnaireSignalements gestionnaireSignalements,
                                   GestionnaireComptes comptes, Clock horloge) {
        this.xml = xml;
        this.vergers = vergers;
        this.ressources = ressources;
        this.disponibilites = disponibilites;
        this.pressoirs = pressoirs;
        this.tournees = tournees;
        this.affectations = affectations;
        this.suivisTournee = suivisTournee;
        this.demandesModification = demandesModification;
        this.recoltes = recoltes;
        this.receptions = receptions;
        this.suivisSignalement = suivisSignalement;
        this.utilisateurs = utilisateurs;
        this.gestionnaireSignalements = gestionnaireSignalements;
        this.comptes = comptes;
        this.horloge = horloge;
    }

    // ================================================================ situation 1 : référentiels

    public String exporterVergers() {
        return xml.serialiser(new DocumentVergers(maintenant(), vergers.lister()), "vergers.xsd");
    }

    /** Import des vergers : le document est validé, puis chaque agriculteur cité doit exister. */
    public CompteRendu importerVergers(String document, Long administrateurId) {
        DocumentVergers doc = xml.deserialiser(document, DocumentVergers.class, "vergers.xsd");
        List<String> erreurs = new ArrayList<>();
        for (Verger v : doc.getVergers()) {
            boolean agriculteurConnu = utilisateurs.trouverParId(v.getAgriculteurId())
                    .filter(u -> u instanceof Agriculteur).isPresent();
            if (!agriculteurConnu) {
                erreurs.add("Verger n°" + v.getId() + " : l'agriculteur n°" + v.getAgriculteurId()
                        + " n'existe pas dans OliveConnect.");
            }
        }
        refuserSi(erreurs);
        int crees = 0;
        for (Verger v : doc.getVergers()) {
            crees += vergers.trouverParId(v.getId()).isPresent() ? 0 : 1;
            v.setDateMiseAJour(maintenant());
            vergers.enregistrer(v);
        }
        return conclure("vergers", crees, doc.getVergers().size() - crees, administrateurId);
    }

    public String exporterRessources() {
        return xml.serialiser(new DocumentRessources(maintenant(), ressources.lister(), disponibilites.lister()),
                "ressources.xsd");
    }

    /** Import des ressources : une ressource existante garde sa classe (un tracteur ne devient pas un ouvrier). */
    public CompteRendu importerRessources(String document, Long administrateurId) {
        DocumentRessources doc = xml.deserialiser(document, DocumentRessources.class, "ressources.xsd");
        List<String> erreurs = new ArrayList<>();
        for (Ressource r : doc.getRessources()) {
            ressources.trouverParId(r.getId())
                    .filter(existante -> existante.getClass() != r.getClass())
                    .ifPresent(existante -> erreurs.add("Ressource n°" + r.getId() + " : c'est un(e) "
                            + existante.getClass().getSimpleName() + " dans OliveConnect, pas un(e) "
                            + r.getClass().getSimpleName() + "."));
        }
        refuserSi(erreurs);
        int crees = 0;
        for (Ressource r : doc.getRessources()) {
            crees += ressources.trouverParId(r.getId()).isPresent() ? 0 : 1;
            r.setDateMiseAJour(maintenant());
            ressources.enregistrer(r);
        }
        for (Disponibilite d : doc.getIndisponibilites()) {
            crees += disponibilites.trouverParId(d.getId()).isPresent() ? 0 : 1;
            disponibilites.enregistrer(d);
        }
        int total = doc.getRessources().size() + doc.getIndisponibilites().size();
        return conclure("ressources", crees, total - crees, administrateurId);
    }

    public String exporterPressoirs() {
        return xml.serialiser(new DocumentPressoirs(maintenant(), pressoirs.lister()), "pressoirs.xsd");
    }

    /** Import des pressoirs (référentiel) : les réceptions ne sont pas un référentiel, elles sont refusées. */
    public CompteRendu importerPressoirs(String document, Long administrateurId) {
        DocumentPressoirs doc = xml.deserialiser(document, DocumentPressoirs.class, "pressoirs.xsd");
        if (!doc.getReceptions().isEmpty()) {
            refuserSi(List.of("Ce document contient des réceptions : seuls les pressoirs peuvent être importés."));
        }
        int crees = 0;
        for (Pressoir p : doc.getPressoirs()) {
            crees += pressoirs.trouverParId(p.getId()).isPresent() ? 0 : 1;
            pressoirs.enregistrer(p);
        }
        return conclure("pressoirs", crees, doc.getPressoirs().size() - crees, administrateurId);
    }

    // ================================================================ situation 2 : bilan de campagne

    /** Toutes les données de la campagne dans un seul document ; le schéma vérifie chaque référence. */
    public String exporterBilan() {
        List<Tournee> lesTournees = tournees.lister();
        for (Tournee t : lesTournees) {
            t.setAffectations(affectations.rechercherParTournee(t.getId()));   // composition : rangées dans la tournée
            t.setSuivis(suivisTournee.consulterHistorique(t.getId()));         // historique, rangé dans la tournée
        }
        List<Recolte> lesRecoltes = recoltes.lister();
        for (Recolte r : lesRecoltes) {
            r.setDemandes(demandesModification.rechercherParRecolte(r.getId()));   // demandes, rangées dans la récolte
        }
        DocumentBilanCampagne doc = new DocumentBilanCampagne(campagne(LocalDate.now(horloge)), maintenant(),
                vergers.lister(), ressources.lister(), pressoirs.lister(), lesTournees, lesRecoltes,
                receptions.lister());
        return xml.serialiser(doc, "bilan-campagne.xsd");
    }

    /** Relecture d'une archive : les objets sont reconstruits (sans toucher aux données actuelles) et comptés. */
    public ResumeBilan lireBilan(String document) {
        DocumentBilanCampagne doc = xml.deserialiser(document, DocumentBilanCampagne.class, "bilan-campagne.xsd");
        double total = doc.getRecoltes().stream().mapToDouble(Recolte::getQuantiteRecoltee).sum();
        return new ResumeBilan(doc.getCampagne(), doc.getDateExport(), doc.getVergers().size(),
                doc.getRessources().size(), doc.getPressoirs().size(), doc.getTournees().size(),
                doc.getRecoltes().size(), doc.getReceptions().size(), total);
    }

    /** Campagne oléicole : de septembre à août. Le 09/12/2026 appartient à « 2026-2027 ». */
    public static String campagne(LocalDate jour) {
        int debut = jour.getMonthValue() >= 9 ? jour.getYear() : jour.getYear() - 1;
        return debut + "-" + (debut + 1);
    }

    // ================================================================ document d'une alerte

    /** Document XML d'une alerte et de son historique (fiche 2.4.5). */
    public String exporterAlerte(Long signalementId) {
        Signalement s = gestionnaireSignalements.consulter(signalementId);
        s.setSuivis(suivisSignalement.consulterHistorique(signalementId));   // composition : l'historique dedans
        return xml.serialiser(new DocumentSignalements(maintenant(), List.of(s)), "signalements.xsd");
    }

    // ================================================================ outils

    private LocalDateTime maintenant() {
        return LocalDateTime.now(horloge).withNano(0);
    }

    /** Tout ou rien : si une seule erreur, rien n'est enregistré. */
    private static void refuserSi(List<String> erreurs) {
        if (!erreurs.isEmpty()) {
            throw new XmlInvalideException("Le document respecte le schéma, mais il ne peut pas être importé.", erreurs);
        }
    }

    /** Le compte rendu est aussi écrit dans le journal de l'administrateur. */
    private CompteRendu conclure(String document, int crees, int misAJour, Long administrateurId) {
        comptes.journaliser(administrateurId, "Import XML (" + document + ")",
                crees + " créé(s), " + misAJour + " mis à jour");
        return new CompteRendu(document, crees, misAJour);
    }
}
