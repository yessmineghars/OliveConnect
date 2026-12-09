package tn.isims.oliveconnect.ressources.modele;

import java.util.Set;
import tn.isims.oliveconnect.commun.CycleDeVie;

/** Statut d'une affectation — diagramme d'états-transitions fig. 3.13. */
public enum StatutAffectation implements CycleDeVie<StatutAffectation> {
    PLANIFIEE,
    EN_COURS,
    TERMINEE,
    ANNULEE;

    /** États suivants autorisés par le diagramme d'états-transitions. */
    @Override
    public Set<StatutAffectation> suivants() {
        return switch (this) {
            case PLANIFIEE -> Set.of(EN_COURS, ANNULEE);
            case EN_COURS -> Set.of(TERMINEE, ANNULEE);
            case TERMINEE -> Set.of();
            case ANNULEE -> Set.of();
        };
    }
}
