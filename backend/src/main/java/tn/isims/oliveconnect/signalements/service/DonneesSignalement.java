package tn.isims.oliveconnect.signalements.service;

/**
 * Formulaire « Signaler une alerte » (fiche 2.4.5).
 * photo : image en texte « data URL » (réduite à 800 px par le navigateur), ou null.
 * completerSiExistante : vrai si l'agriculteur accepte de compléter l'alerte déjà ouverte (E2).
 */
public record DonneesSignalement(Long vergerId, String type, String gravite, String description,
                                 double latitude, double longitude, String photo, boolean completerSiExistante) {
}
