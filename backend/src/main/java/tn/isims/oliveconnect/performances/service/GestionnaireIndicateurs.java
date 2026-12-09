package tn.isims.oliveconnect.performances.service;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.collectes.depot.DepotRecoltes;
import tn.isims.oliveconnect.collectes.depot.DepotTournees;
import tn.isims.oliveconnect.collectes.modele.Recolte;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;
import tn.isims.oliveconnect.pressoirs.depot.DepotReceptions;
import tn.isims.oliveconnect.ressources.depot.DepotRessources;
import tn.isims.oliveconnect.ressources.modele.Benne;
import tn.isims.oliveconnect.vergers.depot.DepotVergers;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * ⚠ Classe de contrôle ajoutée (paquetage « performances ») : calcule les indicateurs du tableau de bord.
 * Elle ne fait que LIRE les dépôts ; rien n'est modifié.
 */
@Service
public class GestionnaireIndicateurs {

    private final DepotRecoltes recoltes;
    private final DepotTournees tournees;
    private final DepotVergers vergers;
    private final DepotReceptions receptions;
    private final DepotRessources ressources;

    public GestionnaireIndicateurs(DepotRecoltes recoltes, DepotTournees tournees, DepotVergers vergers,
                                   DepotReceptions receptions, DepotRessources ressources) {
        this.recoltes = recoltes;
        this.tournees = tournees;
        this.vergers = vergers;
        this.receptions = receptions;
        this.ressources = ressources;
    }

    public Indicateurs calculer() {
        List<Recolte> toutes = recoltes.lister();

        // Rendement : kg récoltés par hectare, pour chaque verger déjà (partiellement) récolté
        Map<Long, Double> parVerger = new LinkedHashMap<>();
        toutes.stream().filter(r -> r.getQuantiteRecoltee() > 0)
                .forEach(r -> parVerger.merge(r.getVergerId(), r.getQuantiteRecoltee(), Double::sum));
        List<Indicateurs.Rendement> rendements = parVerger.entrySet().stream()
                .map(e -> vergers.trouverParId(e.getKey())
                        .map(v -> new Indicateurs.Rendement(v.getNom(), e.getValue(), v.getSurface(),
                                Math.round(e.getValue() / v.getSurface())))
                        .orElse(null))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(Indicateurs.Rendement::kgHa).reversed())
                .toList();
        double totalRecolte = toutes.stream().mapToDouble(Recolte::getQuantiteRecoltee).sum();
        double surfaceRecoltee = rendements.stream().mapToDouble(Indicateurs.Rendement::surfaceHa).sum();

        // Délai : jours entre la déclaration et le jour de la tournée
        OptionalDouble delai = toutes.stream()
                .filter(r -> r.getTourneeId() != null
                        && (r.getStatut() == StatutRecolte.EN_COURS || r.getStatut() == StatutRecolte.RECOLTEE))
                .map(r -> tournees.trouverParId(r.getTourneeId())
                        .map(t -> (double) ChronoUnit.DAYS.between(r.getDateDeclaration().toLocalDate(), t.getDate()))
                        .orElse(null))
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue).average();

        // Taux de remplissage : poids reçu au pressoir / capacité de la benne
        List<Indicateurs.Remplissage> remplissages = new ArrayList<>();
        receptions.lister().forEach(x -> ressources.trouverParId(x.getBenneId())
                .filter(b -> b instanceof Benne && ((Benne) b).getCapaciteKg() > 0)
                .map(b -> (Benne) b)
                .ifPresent(b -> remplissages.add(new Indicateurs.Remplissage(b.getNom(), x.getDateReception(),
                        x.getPoids(), b.getCapaciteKg(), Math.round(100 * x.getPoids() / b.getCapaciteKg())))));
        OptionalDouble remplissage = remplissages.stream().mapToDouble(Indicateurs.Remplissage::taux).average();

        // Réalisation : récolté / estimé, sur les récoltes terminées
        List<Recolte> terminees = toutes.stream().filter(r -> r.getStatut() == StatutRecolte.RECOLTEE).toList();
        double estimeTermine = terminees.stream().mapToDouble(Recolte::getQuantiteEstimee).sum();
        Double realisation = estimeTermine == 0 ? null
                : (double) Math.round(100 * terminees.stream().mapToDouble(Recolte::getQuantiteRecoltee).sum() / estimeTermine);

        // Quantité récoltée par zone (localisation du verger)
        Map<String, Double> zones = new LinkedHashMap<>();
        toutes.stream().filter(r -> r.getQuantiteRecoltee() > 0).forEach(r -> zones.merge(
                vergers.trouverParId(r.getVergerId()).map(Verger::getLocalisation).orElse("Inconnue"),
                r.getQuantiteRecoltee(), Double::sum));

        List<Indicateurs.ParStatut> parStatut = Arrays.stream(StatutRecolte.values())
                .map(s -> new Indicateurs.ParStatut(s, toutes.stream().filter(r -> r.getStatut() == s).count()))
                .toList();

        return new Indicateurs(
                totalRecolte,
                surfaceRecoltee == 0 ? null : (double) Math.round(totalRecolte / surfaceRecoltee),
                delai.isPresent() ? delai.getAsDouble() : null,
                remplissage.isPresent() ? remplissage.getAsDouble() : null,
                realisation,
                rendements,
                zones.entrySet().stream().map(e -> new Indicateurs.Zone(e.getKey(), e.getValue()))
                        .sorted(Comparator.comparingDouble(Indicateurs.Zone::kg).reversed()).toList(),
                parStatut,
                remplissages);
    }
}
