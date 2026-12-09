package tn.isims.oliveconnect.commun.api;

import java.util.List;

/**
 * Corps JSON renvoyé en cas d'erreur, toujours de la même forme, pour que le front l'affiche facilement.
 * code : INTROUVABLE, NON_CONNECTE, ACCES_REFUSE, REGLE_METIER, TRANSITION_INTERDITE, CONFLIT,
 *        CONFIRMATION_REQUISE, DONNEES_ILLISIBLES.
 * idExistant : pour un CONFLIT (doublon) ; avertissements : pour une CONFIRMATION_REQUISE.
 */
public record Erreur(int statut, String code, String message, Long idExistant, List<String> avertissements) {

    public static Erreur simple(int statut, String code, String message) {
        return new Erreur(statut, code, message, null, List.of());
    }
}
