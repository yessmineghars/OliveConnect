package tn.isims.oliveconnect.echangesxml;

import java.util.List;

/**
 * Un document XML ne respecte pas son schéma XSD (ou une règle vérifiée à l'import).
 * Elle contient TOUTES les erreurs trouvées (« ligne 12 : … »), pas seulement la première,
 * pour que l'utilisateur puisse tout corriger en une fois. L'API la traduit en « 400 XML_INVALIDE ».
 */
public class XmlInvalideException extends RuntimeException {

    private final List<String> erreurs;

    public XmlInvalideException(String message, List<String> erreurs) {
        super(message);
        this.erreurs = List.copyOf(erreurs);
    }

    public List<String> getErreurs() {
        return erreurs;
    }
}
