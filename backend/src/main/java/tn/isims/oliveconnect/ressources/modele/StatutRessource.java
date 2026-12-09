package tn.isims.oliveconnect.ressources.modele;

/**
 * Statut d'une ressource (statutRessource). Les transitions dépendent du type de ressource :
 * voir Ouvrier (fig. 3.14) et Materiel (fig. 3.15).
 */
public enum StatutRessource {
    DISPONIBLE,
    AFFECTE,
    INDISPONIBLE,
    EN_MAINTENANCE,
    HORS_SERVICE;
}
