package tn.isims.oliveconnect.comptes.service;

import tn.isims.oliveconnect.comptes.modele.Utilisateur;

/**
 * Résultat de la validation d'une inscription : le compte et son identifiant de connexion,
 * affichés à l'administrateur. L'agriculteur se connecte avec le mot de passe qu'il a choisi.
 * emailSimule : adresse de l'e-mail d'activation SIMULÉ (décision 8 : aucun envoi réel).
 */
public record CompteCree(Utilisateur compte, String login, String emailSimule) {
}
