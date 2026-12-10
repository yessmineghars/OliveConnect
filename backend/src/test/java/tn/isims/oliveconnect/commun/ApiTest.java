package tn.isims.oliveconnect.commun;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
@SpringBootTest(properties = "oliveconnect.base.en-memoire=true")   // base BaseX temporaire (étape 8)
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
    @DisplayName("Un agriculteur ne voit que SES données : tournées, réceptions et ouvriers → 403 ; /api/tournees/mes → ses récoltes seulement")
    void agriculteurVoitSeulementSesDonnees() throws Exception {
        for (String adresse : new String[] {"/api/tournees", "/api/tournees/1", "/api/receptions/1", "/api/ouvriers", "/api/ressources"}) {
            mvc.perform(get(adresse).with(user("agri1")))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ACCES_REFUSE"));
        }
        // La tournée n°1 passe par la récolte 3 (verger 4, agri1) et la récolte 4 (verger 9, agri2)
        mvc.perform(get("/api/tournees/mes").with(user("agri1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.tournee.id == 1)].mesRecoltes.length()").value(1))
                .andExpect(jsonPath("$[?(@.tournee.id == 1)].mesRecoltes[0].id").value(3))
                .andExpect(jsonPath("$[?(@.tournee.id == 1)].chefEquipe").value("Hedi Jemli"))
                .andExpect(jsonPath("$[?(@.tournee.id == 1)].pressoir").value("Pressoir Nord"));
        mvc.perform(get("/api/tournees/1").with(user("collecte"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Étape 5 : annuaire, calendrier des ressources et indicateurs — réservés au personnel")
    void adressesDeLEtape5() throws Exception {
        // Annuaire : des noms et des profils, jamais d'e-mail ni de mot de passe ; interdit à l'agriculteur
        mvc.perform(get("/api/annuaire").with(user("collecte")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 4)].prenom").value("Hedi"))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].motDePasse").doesNotExist());
        mvc.perform(get("/api/annuaire").with(user("agri1"))).andExpect(status().isForbidden());

        // Calendrier : ressources + affectations + indisponibilités en une seule réponse
        mvc.perform(get("/api/ressources/calendrier").with(user("logistique")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ressources").isArray())
                .andExpect(jsonPath("$.affectations").isArray())
                .andExpect(jsonPath("$.indisponibilites").isArray());
        mvc.perform(get("/api/ressources/calendrier").with(user("agri1"))).andExpect(status().isForbidden());

        // Indicateurs : responsable de collecte et administrateur seulement
        mvc.perform(get("/api/indicateurs").with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecolteKg").isNumber())
                .andExpect(jsonPath("$.parStatut.length()").value(7));
        mvc.perform(get("/api/indicateurs").with(user("collecte"))).andExpect(status().isOk());
        mvc.perform(get("/api/indicateurs").with(user("chef"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Étape 7 : échanges XML réservés à l'admin ; document refusé → 400 XML_INVALIDE avec les erreurs")
    void echangesXml() throws Exception {
        // Export : un fichier XML à télécharger
        mvc.perform(get("/api/xml/vergers").with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("application/xml")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("oliveconnect-vergers-")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<verger id=\"1\" agriculteurRef=\"1\">")));
        mvc.perform(get("/api/xml/bilan").with(user("admin"))).andExpect(status().isOk());
        mvc.perform(get("/api/xml/vergers").with(user("collecte"))).andExpect(status().isForbidden());

        // Import d'un document non conforme : toutes les erreurs, avec leur ligne
        String fautif = """
                <?xml version="1.0" encoding="UTF-8"?>
                <vergers xmlns="http://www.isims.tn/oliveconnect" dateExport="2026-12-09T10:00:00">
                  <verger id="1" agriculteurRef="1"><nom>X</nom></verger>
                </vergers>""";
        mvc.perform(post("/api/xml/vergers").with(user("admin")).contentType(MediaType.APPLICATION_XML).content(fautif))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("XML_INVALIDE"))
                .andExpect(jsonPath("$.erreurs[0]").value(org.hamcrest.Matchers.startsWith("ligne 3 :")));

        // Import d'un document correct (l'export lui-même) : 14 vergers mis à jour
        String export = mvc.perform(get("/api/xml/vergers").with(user("admin"))).andReturn().getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        mvc.perform(post("/api/xml/vergers").with(user("admin")).contentType(MediaType.APPLICATION_XML).content(export))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.crees").value(0))
                .andExpect(jsonPath("$.misAJour").value(14));

        // Relecture d'une archive de bilan
        String bilan = mvc.perform(get("/api/xml/bilan").with(user("admin"))).andReturn().getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        mvc.perform(post("/api/xml/bilan/lecture").with(user("admin")).contentType(MediaType.APPLICATION_XML).content(bilan))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.campagne").value("2026-2027"))
                .andExpect(jsonPath("$.pressoirs").value(3));

        // Document XML d'une alerte : visible par son auteur (agri1), pas par un autre agriculteur
        mvc.perform(get("/api/alertes/2/xml").with(user("agri1")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<signalement id=\"2\"")));
        mvc.perform(get("/api/alertes/2/xml").with(user("agri2"))).andExpect(status().isForbidden());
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
