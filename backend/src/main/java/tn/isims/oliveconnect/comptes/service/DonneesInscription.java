package tn.isims.oliveconnect.comptes.service;

/**
 * Formulaire public « Demander une inscription » (fiche 2.4.1).
 * motDePasse : choisi par l'agriculteur ; il servira à sa première connexion une fois la demande validée.
 */
public record DonneesInscription(String nom, String prenom, String cin, String telephone, String email,
                                 String adresse, int nbVergers, String localisationVergers, String motDePasse) {
}
