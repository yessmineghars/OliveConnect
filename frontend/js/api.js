/* =====================================================================
   OliveConnect — Appels à l'API REST du serveur (étape 5)
   TOUTES les pages passent par ici pour parler au serveur Spring Boot.
   - fetch() envoie la requête ; le navigateur joint tout seul le cookie
     de session JSESSIONID (même adresse que le serveur).
   - Réponse correcte → les données JSON.
   - Réponse d'erreur → une ErreurApi qui porte le JSON d'erreur du
     serveur : { statut, code, message, idExistant, avertissements }.
   ===================================================================== */

/** Erreur renvoyée par le serveur (400, 401, 403, 404, 409…). */
class ErreurApi extends Error {
  constructor(statut, corps) {
    super(corps?.message ?? `Erreur ${statut} du serveur.`);
    this.statut = statut;                              // code HTTP, ex. 409
    this.code = corps?.code ?? "INCONNU";              // ex. "CONFLIT"
    this.idExistant = corps?.idExistant ?? null;       // doublon : numéro de l'objet existant
    this.avertissements = corps?.avertissements ?? []; // confirmation requise : la liste des risques
  }
}

const Api = (() => {
  /** Que faire si la session a expiré ? (les espaces renvoient vers la page de connexion) */
  let quandNonConnecte = null;

  async function requete(methode, chemin, corps) {
    const options = { method: methode, headers: { Accept: "application/json" } };
    if (corps instanceof URLSearchParams) {
      options.body = corps;                                   // formulaire (connexion)
    } else if (corps !== undefined) {
      options.headers["Content-Type"] = "application/json";   // cas général : JSON
      options.body = JSON.stringify(corps);
    }

    let reponse;
    try {
      reponse = await fetch(chemin, options);
    } catch {
      // Le serveur est arrêté, ou la page n'est pas ouverte depuis http://localhost:8081
      throw new ErreurApi(0, { code: "SERVEUR_INJOIGNABLE",
        message: "Le serveur ne répond pas. Vérifiez qu'il est démarré (.\\mvnw spring-boot:run)." });
    }

    const texte = await reponse.text();
    let donnees = null;
    try { donnees = texte ? JSON.parse(texte) : null; } catch { /* réponse non JSON */ }

    if (!reponse.ok) {
      const erreur = new ErreurApi(reponse.status, donnees);
      if (erreur.code === "NON_CONNECTE" && quandNonConnecte) quandNonConnecte();
      throw erreur;
    }
    return donnees;
  }

  return {
    /** GET : lire, ex. await Api.lire("/api/vergers") */
    lire: chemin => requete("GET", chemin),
    /** POST : créer ou agir, ex. await Api.envoyer("/api/recoltes", { vergerId: 4, … }) */
    envoyer: (chemin, corps) => requete("POST", chemin, corps),
    /** PUT : modifier */
    modifier: (chemin, corps) => requete("PUT", chemin, corps),
    /** DELETE : supprimer */
    supprimer: chemin => requete("DELETE", chemin),

    /** Les espaces indiquent ici quoi faire si la session a expiré (erreur 401). */
    siNonConnecte(action) { quandNonConnecte = action; },

    /**
     * Avertissements (scénarios A1/E2 : pluie, maturité, ressource retirée d'une tournée…).
     * envoi(confirmer) fait la requête. Si le serveur répond 409 CONFIRMATION_REQUISE,
     * on montre les avertissements ; si l'utilisateur confirme, on renvoie avec confirmer = true.
     * Renvoie la réponse du serveur, ou null si l'utilisateur annule.
     */
    async avecConfirmation(envoi, titre = "Confirmer quand même ?") {
      try {
        return await envoi(false);
      } catch (e) {
        if (e.code !== "CONFIRMATION_REQUISE") throw e;
        const liste = `<ul>${e.avertissements.map(a => `<li>${echapper(a)}</li>`).join("")}</ul>`;
        if (!(await demanderConfirmation(titre, liste, "Confirmer"))) return null;
        return envoi(true);
      }
    }
  };
})();
