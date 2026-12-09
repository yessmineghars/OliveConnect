package tn.isims.oliveconnect.signalements.modele;

/** ⚠ Énumération ajoutée : décisions possibles sur une alerte (fiche 2.4.12). */
public enum DecisionAlerte {
    /** A1 : une récolte urgente est créée (déjà validée) sur le verger de l'alerte. */
    RECOLTE_URGENTE,
    /** Intervention ou traitement effectué. */
    INTERVENTION,
    /** A2 : précisions demandées à l'agriculteur ; l'alerte reste « En cours ». */
    PRECISION,
    /** Alerte rejetée. */
    REJET
}
