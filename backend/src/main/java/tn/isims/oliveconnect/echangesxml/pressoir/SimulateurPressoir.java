package tn.isims.oliveconnect.echangesxml.pressoir;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import tn.isims.oliveconnect.echangesxml.document.DocumentCapacitePressoir;
import tn.isims.oliveconnect.echangesxml.service.ServiceXml;
import tn.isims.oliveconnect.pressoirs.modele.Pressoir;

/**
 * Étape 9 — SYSTÈME EXTERNE SIMULÉ (décision 8) : le logiciel de gestion d'un pressoir (acteur secondaire).
 * Il ÉMET un document XML {@code <capacitePressoir>} (schéma capacite-pressoir.xsd) qui annonce la capacité
 * encore disponible. OliveConnect le valide puis met à jour Pressoir.capaciteDisponibleKg.
 *
 * Règle fixe : le pressoir triture 500 kg d'olives par heure ; chaque heure libère donc 500 kg de capacité,
 * sans dépasser 30 000 kg disponibles. Au premier envoi, il confirme simplement la capacité actuelle.
 */
@Component
public class SimulateurPressoir {

    public static final double TRITURATION_KG_PAR_HEURE = 500;
    public static final double CAPACITE_MAX_KG = 30000;

    private final ServiceXml xml;
    private final Clock horloge;
    /** Date du dernier envoi de chaque pressoir (mémoire du simulateur). */
    private final Map<Long, LocalDateTime> derniersEnvois = new ConcurrentHashMap<>();

    public SimulateurPressoir(ServiceXml xml, Clock horloge) {
        this.xml = xml;
        this.horloge = horloge;
    }

    /** Le document XML envoyé par le système de ce pressoir. */
    public String emettre(Pressoir p) {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        LocalDateTime avant = derniersEnvois.put(p.getId(), maintenant);
        double capacite = p.getCapaciteDisponibleKg();
        String commentaire = null;
        if (avant != null && capacite < CAPACITE_MAX_KG) {
            double liberes = TRITURATION_KG_PAR_HEURE * Duration.between(avant, maintenant).toMinutes() / 60.0;
            capacite = Math.min(CAPACITE_MAX_KG, capacite + liberes);
            commentaire = "Trituration depuis le dernier envoi : " + Math.round(liberes) + " kg libérés.";
        }
        return xml.serialiser(new DocumentCapacitePressoir(p.getId(), maintenant, capacite, commentaire),
                "capacite-pressoir.xsd");
    }
}
