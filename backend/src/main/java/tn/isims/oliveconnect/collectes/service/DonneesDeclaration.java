package tn.isims.oliveconnect.collectes.service;

import java.time.LocalDate;
import tn.isims.oliveconnect.collectes.modele.TypeRecolte;

/** Informations du formulaire « Déclarer une récolte » (classe frontière FormulaireDeclarationRecolte). */
public record DonneesDeclaration(Long vergerId, TypeRecolte type, String variete, double quantiteEstimee,
                                 LocalDate dateSouhaitee, String motifUrgence) {
}
