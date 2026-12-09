package tn.isims.oliveconnect.signalements.service;

import tn.isims.oliveconnect.signalements.modele.DecisionAlerte;

/** Formulaire « Décision sur l'alerte » ; quantiteKg : pour une récolte urgente seulement. */
public record DonneesDecision(DecisionAlerte decision, String commentaire, Double quantiteKg, boolean notifier) {
}
