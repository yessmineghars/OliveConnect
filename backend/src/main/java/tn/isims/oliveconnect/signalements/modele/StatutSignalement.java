package tn.isims.oliveconnect.signalements.modele;

import java.util.Set;
import tn.isims.oliveconnect.commun.CycleDeVie;

/**
 * ⚠ Énumération ajoutée (fiches 2.4.5 et 2.4.12) — diagramme d'états à ajouter au rapport :
 * Nouvelle → En cours → Traitée ; Nouvelle ou En cours → Rejetée.
 */
public enum StatutSignalement implements CycleDeVie<StatutSignalement> {
    NOUVELLE,
    EN_COURS,
    TRAITEE,
    REJETEE;

    /** États suivants autorisés par le diagramme d'états-transitions. */
    @Override
    public Set<StatutSignalement> suivants() {
        return switch (this) {
            case NOUVELLE -> Set.of(EN_COURS, REJETEE);
            case EN_COURS -> Set.of(TRAITEE, REJETEE);
            case TRAITEE -> Set.of();
            case REJETEE -> Set.of();
        };
    }
}
