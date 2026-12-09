package tn.isims.oliveconnect.commun.api;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import tn.isims.oliveconnect.commun.AccesRefuseException;
import tn.isims.oliveconnect.commun.NonConnecteException;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;

/**
 * Qui fait la requête ? Les contrôleurs posent la question ici.
 * Le login vient de la SESSION ouverte par Spring Security à la connexion (POST /api/connexion).
 * On relit le compte à chaque requête : un compte désactivé entre-temps perd l'accès tout de suite.
 */
@Component
public class UtilisateurCourant {

    private final DepotUtilisateurs utilisateurs;

    public UtilisateurCourant(DepotUtilisateurs utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    /** L'utilisateur connecté (compte actif), sinon erreur 401. */
    public Utilisateur get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new NonConnecteException();
        }
        return utilisateurs.trouverParLogin(auth.getName()).filter(Utilisateur::isActif).orElseThrow(NonConnecteException::new);
    }

    public Long id() {
        return get().getId();
    }

    /**
     * Un membre du PERSONNEL de la coopérative (tous les profils sauf Agriculteur), sinon 403.
     * Règle de l'énoncé : un agriculteur ne voit que SES données ; or une tournée, une réception
     * ou la liste des ouvriers contiennent les données des autres.
     */
    public Utilisateur exigerPersonnel() {
        Utilisateur u = get();
        if (u instanceof Agriculteur) {
            throw new AccesRefuseException("Réservé au personnel de la coopérative.");
        }
        return u;
    }

    /** L'utilisateur connecté, qui doit avoir ce profil (sinon erreur 403). */
    public <T extends Utilisateur> T exiger(Class<T> profil) {
        Utilisateur u = get();
        if (!profil.isInstance(u)) {
            throw new AccesRefuseException("Action réservée au profil " + profil.getSimpleName() + ".");
        }
        return profil.cast(u);
    }
}
