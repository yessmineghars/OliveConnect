package tn.isims.oliveconnect.performances.service;

import java.time.LocalDateTime;
import java.util.List;
import tn.isims.oliveconnect.collectes.modele.StatutRecolte;

/**
 * ⚠ Ajouté à l'étape 5 : le tableau de bord (énoncé : « rendements, délais, taux de remplissage des bennes »).
 * Les moyennes valent null quand il n'y a encore aucune donnée (affichées « — »).
 */
public record Indicateurs(
        double totalRecolteKg,
        Double rendementMoyenKgHa,
        Double delaiMoyenJours,
        Double remplissageMoyen,
        Double realisation,
        List<Rendement> rendements,
        List<Zone> zones,
        List<ParStatut> parStatut,
        List<Remplissage> remplissages) {

    /** Kilos récoltés par hectare pour un verger. */
    public record Rendement(String verger, double recolteKg, double surfaceHa, double kgHa) {
    }

    /** Quantité récoltée dans une zone (localisation du verger). */
    public record Zone(String zone, double kg) {
    }

    /** Nombre de récoltes dans un statut. */
    public record ParStatut(StatutRecolte statut, long nombre) {
    }

    /** Remplissage d'une benne à sa réception au pressoir. */
    public record Remplissage(String benne, LocalDateTime date, double poids, double capacite, double taux) {
    }
}
