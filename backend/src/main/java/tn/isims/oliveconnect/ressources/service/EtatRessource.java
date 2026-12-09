package tn.isims.oliveconnect.ressources.service;

import tn.isims.oliveconnect.ressources.modele.Ressource;

/** Une ressource et, si elle n'est pas libre à la date demandée, la raison (sinon null). */
public record EtatRessource(Ressource ressource, String raison) {

    public boolean libre() {
        return raison == null;
    }
}
