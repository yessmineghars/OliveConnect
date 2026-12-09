package tn.isims.oliveconnect.vergers.service;

/**
 * Informations saisies dans le formulaire d'un verger (ajout ou modification).
 * Un « record » est une petite classe de données : Java écrit tout seul le constructeur et les accesseurs.
 */
public record DonneesVerger(String nom, String localisation, double surface, int nombreArbres, String variete,
                            double latitude, double longitude) {
}
