package tn.isims.oliveconnect.commun;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.echangesxml.meteo.SimulateurMeteo;

/**
 * Tests de l'API REST « de bout en bout » : requête HTTP → contrôleur → service → dépôt → réponse JSON.
 * MockMvc envoie de fausses requêtes sans démarrer de vrai serveur. Les données de démonstration sont chargées.
 * with(user("agri1")) : simule un utilisateur déjà connecté (outil de spring-security-test).
 * @DirtiesContext : ces tests modifient les données ; Spring repart d'un contexte neuf pour les autres classes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SimulateurMeteo meteo;

    @Autowired
    private DepotUtilisateurs utilisateurs;

    @Test
    @DisplayName("Connexion → session ; /api/moi avec la session → 200 ; déconnexion → 204 ; ensuite → 401")
    void connexionEtDeconnexion() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(post("/api/connexion")
                        .param("login", "agri1").param("motDePasse", DonneesDemonstration.MOT_DE_PASSE_DEMO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("agri1"))
                .andExpect(jsonPath("$.motDePasse").doesNotExist())
                .andReturn().getRequest().getSession(false);

        mvc.perform(get("/api/moi").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profil").value("Agriculteur"));
        mvc.perform(post("/api/deconnexion").session(session))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/moi").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Mauvais mot de passe ou login inconnu → 401 CONNEXION_REFUSEE (même message)")
    void connexionRefusee() throws Exception {
        mvc.perform(post("/api/connexion").param("login", "agri1").param("motDePasse", "mauvais"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("CONNEXION_REFUSEE"));
        mvc.perform(post("/api/connexion").param("login", "personne").param("motDePasse", "olive2026"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("CONNEXION_REFUSEE"));
    }

    @Test
    @DisplayName("Les mots de passe sont stockés chiffrés avec BCrypt (empreinte « $2a$… »)")
    void motsDePasseChiffres() {
        String stocke = utilisateurs.trouverParLogin("admin").orElseThrow().getMotDePasse();
        assertTrue(stocke.startsWith("$2a$"), stocke);
    }

    @Test
    @DisplayName("GET /api/vergers est public : 14 vergers en JSON")
    void vergersPublics() throws Exception {
        mvc.perform(get("/api/vergers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(14)))
                .andExpect(jsonPath("$[0].nom").value("Verger Sakiet Ezzit 1"));
    }

    @Test
    @DisplayName("Sans utilisateur → 401 NON_CONNECTE ; mauvais profil → 403 ACCES_REFUSE")
    void droits() throws Exception {
        mvc.perform(get("/api/recoltes/mes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("NON_CONNECTE"));
        mvc.perform(get("/api/comptes").with(user("agri1")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCES_REFUSE"));
    }

    @Test
    @DisplayName("GET /api/moi : le mot de passe n'apparaît jamais dans le JSON")
    void motDePasseCache() throws Exception {
        mvc.perform(get("/api/moi").with(user("agri1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profil").value("Agriculteur"))
                .andExpect(jsonPath("$.motDePasse").doesNotExist());
    }

    @Test
    @DisplayName("Récoltes de l'agriculteur 1 (3) ; récolte inconnue → 404")
    void recoltes() throws Exception {
        mvc.perform(get("/api/recoltes/mes").with(user("agri1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/recoltes/999").with(user("collecte")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Récolte n°999 introuvable."));
    }

    @Test
    @DisplayName("Déclarer : date passée → 400 ; déclaration → 201 ; doublon → 409 CONFLIT avec le numéro existant")
    void declarer() throws Exception {
        String passe = """
                {"vergerId": 10, "type": "NORMALE", "variete": "Zalmati", "quantiteEstimee": 2000,
                 "dateSouhaitee": "2020-01-01"}""";
        mvc.perform(post("/api/recoltes").with(user("agri1")).contentType(MediaType.APPLICATION_JSON).content(passe))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REGLE_METIER"));

        String bonne = passe.replace("2020-01-01", LocalDate.now().plusDays(30).toString());
        mvc.perform(post("/api/recoltes").with(user("agri1")).contentType(MediaType.APPLICATION_JSON).content(bonne))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.id").value(8));
        mvc.perform(post("/api/recoltes").with(user("agri1")).contentType(MediaType.APPLICATION_JSON).content(bonne))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLIT"))
                .andExpect(jsonPath("$.idExistant").value(8));
    }

    @Test
    @DisplayName("JSON illisible (type de récolte inconnu) → 400 DONNEES_ILLISIBLES")
    void jsonIllisible() throws Exception {
        mvc.perform(post("/api/recoltes").with(user("agri1")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vergerId\": 10, \"type\": \"PAS_UN_TYPE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DONNEES_ILLISIBLES"));
    }

    @Test
    @DisplayName("Planifier un jour de pluie → 409 CONFIRMATION_REQUISE ; avec confirmer=true → 201")
    void planifierSousLaPluie() throws Exception {
        LocalDate jour = LocalDate.now().plusDays(1);
        while (meteo.prevoir(jour).pluieMm() <= 5) {
            jour = jour.plusDays(1);                       // premier jour de forte pluie à venir
        }
        String tournee = """
                {"date": "%s", "creneau": 1, "chefEquipeId": 4, "pressoirId": 2,
                 "recolteIds": [5], "ressourceIds": [3, 7, 11, 12], "notifierAgriculteurs": true, "confirmer": %s}""";
        mvc.perform(post("/api/tournees").with(user("collecte")).contentType(MediaType.APPLICATION_JSON)
                        .content(tournee.formatted(jour, false)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFIRMATION_REQUISE"))
                .andExpect(jsonPath("$.avertissements", hasSize(1)));
        mvc.perform(post("/api/tournees").with(user("collecte")).contentType(MediaType.APPLICATION_JSON)
                        .content(tournee.formatted(jour, true)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PLANIFIEE"))
                .andExpect(jsonPath("$.poidsEstimeKg").value(8000.0));
    }
}
