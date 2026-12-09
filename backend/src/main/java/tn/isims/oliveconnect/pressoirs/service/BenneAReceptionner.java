package tn.isims.oliveconnect.pressoirs.service;

import tn.isims.oliveconnect.pressoirs.modele.ReceptionOlives;
import tn.isims.oliveconnect.ressources.modele.Benne;

/** Une benne d'une tournée et sa réception (null si elle n'est pas encore reçue). */
public record BenneAReceptionner(Benne benne, ReceptionOlives reception) {

    public boolean recue() {
        return reception != null;
    }
}
