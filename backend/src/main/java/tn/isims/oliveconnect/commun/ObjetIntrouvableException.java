package tn.isims.oliveconnect.commun;

/** Erreur levée quand on demande un objet qui n'existe pas (ex. « Récolte n°99 introuvable »). */
public class ObjetIntrouvableException extends RuntimeException {

    public ObjetIntrouvableException(String quoi, Long id) {
        super(quoi + " n°" + id + " introuvable.");
    }
}
