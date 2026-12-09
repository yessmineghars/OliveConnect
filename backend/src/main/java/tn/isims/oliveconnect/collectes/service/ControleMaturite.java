package tn.isims.oliveconnect.collectes.service;

import tn.isims.oliveconnect.vergers.modele.NiveauMat;

/** Résultat du contrôle de maturité pour un verger de la tournée. */
public record ControleMaturite(String verger, NiveauMat niveau, boolean suffisante) {
}
