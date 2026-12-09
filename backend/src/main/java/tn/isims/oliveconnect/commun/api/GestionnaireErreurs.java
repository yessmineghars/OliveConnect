package tn.isims.oliveconnect.commun.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.ConfirmationRequiseException;
import tn.isims.oliveconnect.commun.ConflitException;
import tn.isims.oliveconnect.commun.NonConnecteException;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.TransitionInterditeException;
import tn.isims.oliveconnect.echangesxml.XmlInvalideException;

/**
 * Traduit les exceptions des services en réponses HTTP claires.
 * « @RestControllerAdvice » : cette classe surveille TOUS les contrôleurs ; quand l'un d'eux lève
 * une exception, Spring appelle la méthode « @ExceptionHandler » qui correspond le mieux.
 */
@RestControllerAdvice
public class GestionnaireErreurs {

    @ExceptionHandler(ObjetIntrouvableException.class)
    public ResponseEntity<Erreur> introuvable(ObjetIntrouvableException e) {
        return repondre(HttpStatus.NOT_FOUND, "INTROUVABLE", e.getMessage());
    }

    @ExceptionHandler(NonConnecteException.class)
    public ResponseEntity<Erreur> nonConnecte(NonConnecteException e) {
        return repondre(HttpStatus.UNAUTHORIZED, "NON_CONNECTE", e.getMessage());
    }

    @ExceptionHandler(AccesRefuseException.class)
    public ResponseEntity<Erreur> accesRefuse(AccesRefuseException e) {
        return repondre(HttpStatus.FORBIDDEN, "ACCES_REFUSE", e.getMessage());
    }

    /** Avertissements (météo, maturité, impact) : l'utilisateur doit confirmer puis renvoyer sa demande. */
    @ExceptionHandler(ConfirmationRequiseException.class)
    public ResponseEntity<Erreur> confirmation(ConfirmationRequiseException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new Erreur(409, "CONFIRMATION_REQUISE",
                e.getMessage(), null, e.getAvertissements(), java.util.List.of()));
    }

    /** Doublon : on renvoie le numéro de l'objet existant pour que l'écran puisse l'ouvrir. */
    @ExceptionHandler(ConflitException.class)
    public ResponseEntity<Erreur> conflit(ConflitException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new Erreur(409, "CONFLIT",
                e.getMessage(), e.getIdExistant(), java.util.List.of(), java.util.List.of()));
    }

    @ExceptionHandler(TransitionInterditeException.class)
    public ResponseEntity<Erreur> transition(TransitionInterditeException e) {
        return repondre(HttpStatus.CONFLICT, "TRANSITION_INTERDITE", e.getMessage());
    }

    @ExceptionHandler(RegleMetierException.class)
    public ResponseEntity<Erreur> regleMetier(RegleMetierException e) {
        return repondre(HttpStatus.BAD_REQUEST, "REGLE_METIER", e.getMessage());
    }

    /** Étape 7 : document XML refusé par son schéma XSD (ou par une règle de l'import) ; toutes les erreurs. */
    @ExceptionHandler(XmlInvalideException.class)
    public ResponseEntity<Erreur> xmlInvalide(XmlInvalideException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new Erreur(400, "XML_INVALIDE",
                e.getMessage(), null, java.util.List.of(), e.getErreurs()));
    }

    /** JSON mal formé, date ou nombre impossible à lire, valeur d'énumération inconnue… */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Erreur> illisible(Exception e) {
        return repondre(HttpStatus.BAD_REQUEST, "DONNEES_ILLISIBLES",
                "Les données envoyées sont illisibles (format JSON, date ou nombre incorrect).");
    }

    private static ResponseEntity<Erreur> repondre(HttpStatus statut, String code, String message) {
        return ResponseEntity.status(statut).body(Erreur.simple(statut.value(), code, message));
    }
}
