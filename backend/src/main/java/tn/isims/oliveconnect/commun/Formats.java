package tn.isims.oliveconnect.commun;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Mise en forme des valeurs dans les messages (notifications, erreurs). */
public final class Formats {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Formats() {
    }

    /** 2026-12-15 → « 15/12/2026 ». */
    public static String date(LocalDate jour) {
        return jour == null ? "" : jour.format(DATE);
    }

    /** 3000.0 → « 3000 kg ». */
    public static String kg(double quantite) {
        return Math.round(quantite) + " kg";
    }
}
