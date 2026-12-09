package tn.isims.oliveconnect.ressources.service;

/**
 * Formulaire d'un matériel. type : « Tracteur », « Benne » ou « Materiel » (approvisionnement).
 * modele : tracteur seulement ; capaciteKg : benne seulement ; typeMateriel et quantite : approvisionnement seulement.
 */
public record DonneesMateriel(String type, String nom, int reference, String modele, Double capaciteKg,
                             String typeMateriel, Double quantite) {
}
