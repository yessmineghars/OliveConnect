package tn.isims.oliveconnect.collectes.modele;

import java.util.Set;
import tn.isims.oliveconnect.commun.CycleDeVie;

/**
 * Statut d'une récolte — diagramme d'états-transitions fig. 3.11.
 * ⚠ Ajouts : ANNULEE (annulation avant le démarrage de la tournée)
 *   et EN_COURS → VALIDEE (verger non récolté, à replanifier).
 */
public enum StatutRecolte implements CycleDeVie<StatutRecolte> {
    /** Déclarée, en attente de validation. */
    EN_ATTENTE,
    /** Acceptée par le responsable de collecte. */
    VALIDEE,
    /** Refusée (motif obligatoire). */
    REFUSEE,
    /** Intégrée à une tournée. */
    PLANIFIEE,
    /** Tournée démarrée. */
    EN_COURS,
    /** Récolte terminée. */
    RECOLTEE,
    /** ⚠ Annulée avant le démarrage. */
    ANNULEE;

    /** États suivants autorisés par le diagramme d'états-transitions. */
    @Override
    public Set<StatutRecolte> suivants() {
        return switch (this) {
            case EN_ATTENTE -> Set.of(VALIDEE, REFUSEE, ANNULEE);
            case VALIDEE -> Set.of(PLANIFIEE, ANNULEE);
            case REFUSEE -> Set.of();
            case PLANIFIEE -> Set.of(VALIDEE, EN_COURS, ANNULEE);
            case EN_COURS -> Set.of(RECOLTEE, VALIDEE);
            case RECOLTEE -> Set.of();
            case ANNULEE -> Set.of();
        };
    }
}
