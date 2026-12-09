/* =====================================================================
   OliveConnect — Session (qui est connecté ?) — version FACTICE
   La session est gardée dans le sessionStorage : elle disparaît quand
   on ferme l'onglet. À l'étape 4, la vraie authentification sera faite
   par le serveur (Spring Security, mots de passe chiffrés).
   ===================================================================== */

const Session = (() => {
  const CLE = "oliveconnect-session";

  return {
    /** Vérifie l'identifiant et le mot de passe ; renvoie l'utilisateur ou un message d'erreur. */
    connecter(login, motDePasse) {
      const utilisateur = Magasin.lire("utilisateurs").find(u => u.login === login.trim());
      if (!utilisateur || utilisateur.motDePasse !== motDePasse) {
        return { erreur: "Identifiant ou mot de passe incorrect." };   // message volontairement vague (sécurité)
      }
      if (!utilisateur.actif) {
        return { erreur: "Ce compte est désactivé. Contactez l'administrateur." };
      }
      // On ne garde JAMAIS le mot de passe dans la session
      const { motDePasse: _, ...sansMotDePasse } = utilisateur;
      sessionStorage.setItem(CLE, JSON.stringify(sansMotDePasse));
      return { utilisateur: sansMotDePasse };
    },

    /** L'utilisateur connecté, ou null. */
    courant() {
      const texte = sessionStorage.getItem(CLE);
      return texte ? JSON.parse(texte) : null;
    },

    deconnecter() {
      sessionStorage.removeItem(CLE);
      window.location.href = "connexion.html";
    },

    /**
     * Garde d'accès d'une page privée : si personne n'est connecté, ou si le
     * profil ne correspond pas à la page, on renvoie vers la connexion.
     * (Droits par profil exigés par l'énoncé ; le serveur les imposera aussi.)
     */
    exigerProfil(profilAttendu) {
      const u = this.courant();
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
