/* =====================================================================
   OliveConnect — Session (qui est connecté ?) — version SERVEUR (étape 5)
   C'est le serveur (Spring Security) qui vérifie le mot de passe et qui
   se souvient de l'utilisateur grâce au cookie JSESSIONID.
   Le navigateur ne garde AUCUN mot de passe : il demande simplement au
   serveur « qui suis-je ? » (GET /api/moi).
   ===================================================================== */

const Session = (() => {
  let utilisateur = null;   // mémorisé le temps de la page

  return {
    /** Envoie identifiant + mot de passe ; renvoie { utilisateur } ou { erreur }. */
    async connecter(login, motDePasse) {
      try {
        utilisateur = await Api.envoyer("/api/connexion", new URLSearchParams({ login: login.trim(), motDePasse }));
        return { utilisateur };
      } catch (e) {
        return { erreur: e.message };   // message volontairement vague, décidé par le serveur
      }
    },

    /** L'utilisateur connecté (demandé au serveur), ou null. */
    async courant() {
      if (utilisateur) return utilisateur;
      try {
        utilisateur = await Api.lire("/api/moi");
      } catch {
        utilisateur = null;            // 401 : personne n'est connecté
      }
      return utilisateur;
    },

    /** Ferme la session sur le serveur, puis retour à la page de connexion. */
    async deconnecter() {
      try {
        await Api.envoyer("/api/deconnexion");
      } finally {
        utilisateur = null;
        window.location.href = "connexion.html";
      }
    },

    /**
     * Garde d'accès d'une page privée : si personne n'est connecté, ou si le
     * profil ne correspond pas à la page, on renvoie vers la bonne page.
     * (Confort d'affichage : la vraie protection est faite par le serveur.)
     */
    async exigerProfil(profilAttendu) {
      const u = await this.courant();
      if (!u) {
        window.location.replace("connexion.html");
        return null;
      }
      if (u.profil !== profilAttendu) {
        window.location.replace(PROFILS[u.profil].page);   // chacun dans son espace
        return null;
      }
      return u;
    }
  };
})();
