/* =====================================================================
   OliveConnect — Page de connexion
   « S'authentifier » (DS1) : identifiant + mot de passe → espace du profil.
   Étape 5 : la vérification est faite par le serveur (POST /api/connexion).
   ===================================================================== */

/** Comptes de démonstration (chargés par le serveur au démarrage, mot de passe « olive2026 »). */
const COMPTES_DEMO = [
  ["agri1", "Agriculteur", "Mohamed Trabelsi"],
  ["agri2", "Agriculteur", "Fatma Ben Salah"],
  ["collecte", "ResponsableCollecte", "Sami Karray"],
  ["chef", "ChefEquipe", "Hedi Jemli"],
  ["logistique", "ResponsableLogistique", "Leila Masmoudi"],
  ["pressoir", "ResponsablePressoir", "Nabil Ellouze"],
  ["admin", "Administrateur", "Amel Gharbi"]
];

document.addEventListener("DOMContentLoaded", async () => {
  // Le formulaire est branché TOUT DE SUITE (avant toute attente du serveur) : sinon, un envoi
  // très rapide serait fait par le navigateur lui-même, avec le mot de passe dans l'adresse.
  const formulaire = document.getElementById("form-connexion");
  const zoneErreur = document.getElementById("erreur-connexion");

  brancherValidation(formulaire, {
    login:      [Regles.obligatoire("Saisissez votre identifiant.")],
    motDePasse: [Regles.obligatoire("Saisissez votre mot de passe.")]
  }, async donnees => {
    const resultat = await Session.connecter(donnees.login, donnees.motDePasse);
    if (resultat.erreur) {
      zoneErreur.textContent = resultat.erreur;
      zoneErreur.hidden = false;
      document.getElementById("motDePasse").value = "";
      return;
    }
    window.location.href = PROFILS[resultat.utilisateur.profil].page;
  });

  // Liste des comptes de démonstration
  const liste = document.getElementById("liste-comptes");
  COMPTES_DEMO.forEach(([login, profil, nom]) => {
    const bouton = document.createElement("button");
    bouton.type = "button";
    bouton.className = "compte-demo";
    bouton.innerHTML = `<strong>${echapper(login)}</strong><span>${PROFILS[profil].libelle} — ${echapper(nom)}</span>`;
    bouton.addEventListener("click", () => {
      document.getElementById("login").value = login;
      document.getElementById("motDePasse").value = "olive2026";
      zoneErreur.hidden = true;
      document.getElementById("motDePasse").focus();
    });
    liste.appendChild(bouton);
  });

  // Déjà connecté ? On va directement dans son espace.
  const dejaConnecte = await Session.courant();
  if (dejaConnecte) window.location.replace(PROFILS[dejaConnecte.profil].page);
});
