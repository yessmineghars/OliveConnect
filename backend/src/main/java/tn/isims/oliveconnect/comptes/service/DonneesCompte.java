package tn.isims.oliveconnect.comptes.service;

/**
 * Formulaire « Créer / modifier un compte » de l'administrateur (fiche 2.4.16).
 * profil : nom de la sous-classe (Agriculteur, ResponsableCollecte…) ; pressoirId : responsable de pressoir seulement ;
 * motDePasse : à la création seulement.
 */
public record DonneesCompte(String prenom, String nom, String login, String email, String telephone,
                            String profil, Long pressoirId, String motDePasse) {
}
