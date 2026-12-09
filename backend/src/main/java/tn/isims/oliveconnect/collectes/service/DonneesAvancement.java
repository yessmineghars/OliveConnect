package tn.isims.oliveconnect.collectes.service;

import tn.isims.oliveconnect.vergers.modele.StatutVerger;

/**
 * Saisie du chef d'équipe pour un verger (classe frontière IHM_Suivi).
 * statutVerger : PARTIELLEMENT_RECOLTE, RECOLTE (verger terminé) ou NON_RECOLTE (motif obligatoire).
 */
public record DonneesAvancement(int nbBennes, double quantiteRecoltee, StatutVerger statutVerger, String motif) {
}
