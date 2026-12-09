package tn.isims.oliveconnect.performances.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.api.UtilisateurCourant;
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.performances.service.GestionnaireIndicateurs;
import tn.isims.oliveconnect.performances.service.Indicateurs;

/** ⚠ Ajouté à l'étape 5 : API du tableau de bord (responsable de collecte et administrateur). */
@RestController
public class ControleurIndicateurs {

    private final GestionnaireIndicateurs indicateurs;
    private final UtilisateurCourant courant;

    public ControleurIndicateurs(GestionnaireIndicateurs indicateurs, UtilisateurCourant courant) {
        this.indicateurs = indicateurs;
        this.courant = courant;
    }

    @GetMapping("/api/indicateurs")
    public Indicateurs calculer() {
        Utilisateur u = courant.get();
        if (!(u instanceof ResponsableCollecte) && !(u instanceof Administrateur)) {
            throw new AccesRefuseException("Tableau de bord réservé au responsable de collecte et à l'administrateur.");
        }
        return indicateurs.calculer();
    }
}
