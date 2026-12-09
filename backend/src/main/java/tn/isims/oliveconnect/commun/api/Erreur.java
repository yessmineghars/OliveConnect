package tn.isims.oliveconnect.commun.api;

import java.util.List;

/**
 * Corps JSON renvoyé en cas d'erreur, toujours de la même forme, pour que le front l'affiche facilement.
 * code : INTROUVABLE, NON_CONNECTE, ACCES_REFUSE, REGLE_METIER, TRANSITION_INTERDITE, CONFLIT,
 *        CONFIRMATION_REQUISE, DONNEES_ILLISIBLES, XML_INVALIDE (étape 7).
 * idExistant : pour un CONFLIT (doublon) ; avertissements : pour une CONFIRMATION_REQUISE ;
 * erreurs : pour un XML_INVALIDE (la liste « ligne N : … » donnée par le validateur).
 */
public record Erreur(int statut, String code, String message, Long idExistant, List<String> avertissements,
                     List<String> erreurs) {

    public static Erreur simple(int statut, String code, String message) {
        return new Erreur(statut, code, message, null, List.of(), List.of());
    }
}
