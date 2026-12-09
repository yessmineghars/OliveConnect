package tn.isims.oliveconnect.echangesxml.meteo;

import java.time.LocalDate;

/** Prévision météo d'un jour (donnée externe simulée). */
public record PrevisionMeteo(LocalDate date, int pluieMm, String libelle) {
}
