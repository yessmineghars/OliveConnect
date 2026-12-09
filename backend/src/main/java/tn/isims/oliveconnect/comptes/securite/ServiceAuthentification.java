package tn.isims.oliveconnect.comptes.securite;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;

/**
 * Pont entre Spring Security et nos comptes : « donne-moi la fiche du login X ».
 * Spring compare ensuite lui-même le mot de passe tapé avec l'empreinte BCrypt de la fiche.
 */
@Service
public class ServiceAuthentification implements UserDetailsService {

    private final DepotUtilisateurs utilisateurs;

    public ServiceAuthentification(DepotUtilisateurs utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    public UserDetails loadUserByUsername(String login) {
        Utilisateur u = utilisateurs.trouverParLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("Login inconnu : " + login));
        return User.withUsername(u.getLogin())
                .password(u.getMotDePasse())     // empreinte BCrypt
                .roles(u.getProfil())            // ex. ROLE_Agriculteur
                .disabled(!u.isActif())          // compte désactivé par l'administrateur → connexion refusée
                .build();
    }
}
