package tn.isims.oliveconnect.pressoirs.service;

/**
 * Formulaire de réception d'une benne (classe frontière IHM_Reception).
 * nouvelleCapaciteKg : capacité restante saisie ; si absente, elle est calculée (capacité − poids).
 */
public record DonneesReception(Long tourneeId, Long benneId, double poids, String qualite, String etatSanitaire,
                               double tauxImpuretes, boolean conforme, String commentaire, Double nouvelleCapaciteKg) {
}
