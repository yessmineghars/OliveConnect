package tn.isims.oliveconnect.collectes.modele;

import java.util.Set;
import tn.isims.oliveconnect.commun.CycleDeVie;

/** Statut d'une tournée — diagramme d'états-transitions fig. 3.12 (« Réceptionnée » = TERMINEE). */
public enum StatutTournee implements CycleDeVie<StatutTournee> {
    PLANIFIEE,
    EN_COURS,
    TERMINEE,
    ANNULEE;

    /** États suivants autorisés par le diagramme d'états-transitions. */
    @Override
    public Set<StatutTournee> suivants() {
        return switch (this) {
            case PLANIFIEE -> Set.of(EN_COURS, ANNULEE);
            case EN_COURS -> Set.of(TERMINEE);
            case TERMINEE -> Set.of();
            case ANNULEE -> Set.of();
        };
    }
}
