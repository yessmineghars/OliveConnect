package tn.isims.oliveconnect.echangesxml.meteo;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import tn.isims.oliveconnect.echangesxml.document.DocumentMeteo;
import tn.isims.oliveconnect.echangesxml.service.ServiceXml;
import tn.isims.oliveconnect.vergers.depot.DepotVergers;
import tn.isims.oliveconnect.vergers.modele.NiveauMat;
import tn.isims.oliveconnect.vergers.modele.StatutVerger;
import tn.isims.oliveconnect.vergers.modele.Verger;

/**
 * SYSTÈME EXTERNE SIMULÉ (décision 8 : simulateur Java dans le même projet) :
 * la station météo et les capteurs de maturité de la coopérative (acteur secondaire, énoncé § 8).
 *
 * Étape 9 : il ne répond plus directement à OliveConnect ; il ÉMET un document XML {@code <donneesMeteo>}
 * (schéma meteo.xsd), comme il le ferait sur le réseau. OliveConnect le valide puis le charge dans la base
 * (GestionnaireInteroperabilite).
 *
 * Règles fixes et prévisibles (pour pouvoir tester) :
 * - pluie : 12 mm ou 3 mm certains jours, temps sec les autres ;
 * - maturité : les olives d'un verger non récolté gagnent un stade tous les 3 jours, jusqu'à « Mature »
 *   (jamais en arrière ; « Surmature » n'est jamais annoncé par les capteurs).
 */
@Component
public class SimulateurMeteo {

    public static final String SOURCE = "Station météo et capteurs de maturité (simulés)";
    /** La station envoie les prévisions des 15 prochains jours. */
    public static final int JOURS_DE_PREVISION = 15;
    /** Durée d'un stade de maturité. */
    public static final int JOURS_PAR_STADE = 3;

    private final DepotVergers vergers;
    private final ServiceXml xml;
    private final Clock horloge;

    public SimulateurMeteo(DepotVergers vergers, ServiceXml xml, Clock horloge) {
        this.vergers = vergers;
        this.xml = xml;
        this.horloge = horloge;
    }

    /** Prévision de la station pour un jour (règle fixe). */
    public PrevisionMeteo prevoir(LocalDate jour) {
        int graine = (jour.getYear() * 372 + jour.getMonthValue() * 31 + jour.getDayOfMonth()) % 7;
        int pluieMm = graine == 3 ? 12 : graine == 5 ? 3 : 0;
        String libelle = pluieMm == 0 ? "Temps sec" : "Pluie prévue (" + pluieMm + " mm)";
        return new PrevisionMeteo(jour, pluieMm, libelle);
    }

    /** Le document XML envoyé à OliveConnect : 15 jours de prévisions + une mesure par verger non récolté. */
    public String emettre() {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        DocumentMeteo document = new DocumentMeteo(SOURCE, maintenant);
        for (int i = 0; i < JOURS_DE_PREVISION; i++) {
            document.getPrevisions().add(new DocumentMeteo.Prevision(prevoir(maintenant.toLocalDate().plusDays(i))));
        }
        for (Verger v : vergers.lister()) {
            if (v.getStatut() != StatutVerger.RECOLTE) {
                document.getMesures().add(new DocumentMeteo.MesureMaturite(v.getId(), maintenant, mesurer(v, maintenant)));
            }
        }
        return xml.serialiser(document, "meteo.xsd");   // le simulateur aussi produit un document valide
    }

    /** Niveau mesuré par le capteur : un stade de plus si le dernier changement date d'au moins 3 jours. */
    NiveauMat mesurer(Verger v, LocalDateTime maintenant) {
        NiveauMat actuel = v.getNiveauMaturite() == null ? NiveauMat.IMMATURE : v.getNiveauMaturite();
        boolean assezAncien = v.getDateMiseAJour() != null
                && !v.getDateMiseAJour().plusDays(JOURS_PAR_STADE).isAfter(maintenant);
        if (assezAncien && actuel.ordinal() < NiveauMat.MATURE.ordinal()) {
            return NiveauMat.values()[actuel.ordinal() + 1];
        }
        return actuel;
    }
}
