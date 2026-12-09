package tn.isims.oliveconnect.commun;

import java.util.Set;

/**
 * Statut d'une demande examinée par un responsable :
 * DemandeInscription (administrateur) et DemandeModification (responsable de collecte).
 * ⚠ Énumération ajoutée à la conception.
 */
public enum StatutDemande implements CycleDeVie<StatutDemande> {
    EN_ATTENTE,
    ACCEPTEE,
    REFUSEE;

    /** États suivants autorisés par le diagramme d'états-transitions. */
    @Override
    public Set<StatutDemande> suivants() {
        return switch (this) {
            case EN_ATTENTE -> Set.of(ACCEPTEE, REFUSEE);
            case ACCEPTEE -> Set.of();
            case REFUSEE -> Set.of();
        };
    }
}
