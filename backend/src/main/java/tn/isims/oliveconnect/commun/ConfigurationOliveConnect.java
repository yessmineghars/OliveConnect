package tn.isims.oliveconnect.commun;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Objets techniques partagés, fabriqués une fois par Spring. */
@Configuration
public class ConfigurationOliveConnect {

    /**
     * L'horloge du serveur. Les services demandent l'heure à cet objet au lieu d'appeler
     * LocalDate.now() directement : dans les tests, on lui donne une date fixe.
     */
    @Bean
    public Clock horloge() {
        return Clock.systemDefaultZone();
    }
}
