package tn.isims.oliveconnect.comptes.securite;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import tn.isims.oliveconnect.commun.api.Erreur;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tools.jackson.databind.ObjectMapper;

/**
 * Règles de sécurité de l'application (Spring Security).
 *
 * Deux barrières :
 *  1. ICI, le « vigile à l'entrée » : toute adresse /api/** exige d'être connecté, sauf les 3 adresses publiques.
 *  2. Dans les contrôleurs (UtilisateurCourant.exiger) : le bon PROFIL pour chaque action (sinon 403).
 *
 * Connexion : POST /api/connexion (login, motDePasse) → Spring ouvre une SESSION et renvoie un cookie JSESSIONID ;
 * le navigateur le renvoie ensuite tout seul à chaque requête. Déconnexion : POST /api/deconnexion.
 */
@Configuration
public class ConfigurationSecurite {

    /** BCrypt : chiffrement à sens unique ; chaque empreinte contient un « sel » aléatoire. */
    @Bean
    public PasswordEncoder chiffreur() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filtres(HttpSecurity http, ObjectMapper json, DepotUtilisateurs utilisateurs) throws Exception {
        http
            // Qui peut entrer où ?
            .authorizeHttpRequests(regles -> regles
                .requestMatchers(HttpMethod.GET, "/api/vergers", "/api/pressoirs").permitAll()   // carte publique
                .requestMatchers(HttpMethod.POST, "/api/inscriptions").permitAll()               // demande d'inscription
                .requestMatchers("/api/**").authenticated()                                      // tout le reste de l'API
                .anyRequest().permitAll())                                                       // pages du front (étape 5)

            // Formulaire de connexion envoyé par le front (champs « login » et « motDePasse »)
            .formLogin(connexion -> connexion
                .loginPage("/connexion.html")
                .loginProcessingUrl("/api/connexion")
                .usernameParameter("login")
                .passwordParameter("motDePasse")
                .successHandler((requete, reponse, authentification) -> {
                    // Réussite : 200 + la fiche de l'utilisateur (comme GET /api/moi), sans mot de passe (@JsonIgnore)
                    reponse.setStatus(HttpServletResponse.SC_OK);
                    reponse.setContentType("application/json;charset=UTF-8");
                    reponse.getWriter().write(json.writeValueAsString(
                            utilisateurs.trouverParLogin(authentification.getName()).orElseThrow()));
                })
                .failureHandler((requete, reponse, exception) ->
                    // Même message pour un login inconnu, un mauvais mot de passe ou un compte désactivé :
                    // on ne révèle pas quels logins existent.
                    ecrireErreur(reponse, json, 401, "CONNEXION_REFUSEE",
                            "Identifiant ou mot de passe incorrect, ou compte désactivé.")))

            .logout(deconnexion -> deconnexion
                .logoutUrl("/api/deconnexion")
                .logoutSuccessHandler((requete, reponse, authentification) ->
                    reponse.setStatus(HttpServletResponse.SC_NO_CONTENT)))   // 204 : session détruite

            // Pas connecté sur une adresse protégée → notre JSON 401 habituel (et non une page HTML)
            .exceptionHandling(erreurs -> erreurs.authenticationEntryPoint((requete, reponse, exception) ->
                    ecrireErreur(reponse, json, 401, "NON_CONNECTE", "Vous devez être connecté.")))

            // Protection CSRF désactivée : l'API est appelée en JSON par notre propre front (même adresse),
            // et le cookie de session est « SameSite=Strict » (application.properties) : un autre site
            // ne peut donc pas l'utiliser à notre place.
            .csrf(csrf -> csrf.disable());
        return http.build();
    }

    private static void ecrireErreur(HttpServletResponse reponse, ObjectMapper json, int statut, String code,
                                     String message) throws IOException {
        reponse.setStatus(statut);
        reponse.setContentType("application/json;charset=UTF-8");
        reponse.getWriter().write(json.writeValueAsString(Erreur.simple(statut, code, message)));
    }
}
