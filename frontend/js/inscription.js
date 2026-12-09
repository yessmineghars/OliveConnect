/* =====================================================================
   OliveConnect — Page « Demander une inscription »
   Cas d'utilisation « Demander une inscription » (fiche 2.4.1)
   - étape 3 : saisie des informations et description des vergers
   - étape 4 : acceptation des conditions d'utilisation
   - étape 5 / E1 : validation, message explicite, saisie conservée
   - étape 7 : confirmation « compte activé après validation »
   Étape 5 : la demande est envoyée au serveur (POST /api/inscriptions) :
   statut « En attente », administrateurs prévenus. Le mot de passe choisi
   est chiffré par le serveur (BCrypt) et ne reste pas dans le navigateur.
   ===================================================================== */

document.addEventListener("DOMContentLoaded", () => {
  const formulaire = document.getElementById("form-inscription");

  const regles = {
    nom:          [Regles.obligatoire(), Regles.longueurMin(2)],
    prenom:       [Regles.obligatoire(), Regles.longueurMin(2)],
    cin:          [Regles.obligatoire(), Regles.motif(/^\d{8}$/, "La CIN doit contenir exactement 8 chiffres.")],
    telephone:    [Regles.obligatoire(), Regles.motif(/^[2-9]\d{7}$/, "Numéro tunisien de 8 chiffres attendu (ex. : 98123456).")],
    email:        [Regles.obligatoire(), Regles.email()],
    adresse:      [Regles.obligatoire(), Regles.longueurMin(5)],
    nbVergers:    [Regles.obligatoire(), Regles.motif(/^[1-9]\d{0,2}$/, "Indiquez un nombre de vergers entre 1 et 999.")],
    localisationVergers: [Regles.obligatoire("Indiquez où se trouvent vos vergers."), Regles.longueurMin(3)],
    motDePasse:   [Regles.obligatoire(), Regles.motDePasseFort()],
    confirmation: [Regles.obligatoire(), Regles.identiqueA("motDePasse", "Les deux mots de passe ne sont pas identiques.")],
    conditions:   [Regles.coche("Vous devez accepter les conditions d'utilisation.")]
  };

  brancherValidation(formulaire, regles, async donnees => {
    try {
      await Api.envoyer("/api/inscriptions", {
        nom: donnees.nom, prenom: donnees.prenom, cin: donnees.cin, telephone: donnees.telephone,
        email: donnees.email, adresse: donnees.adresse, nbVergers: Number(donnees.nbVergers),
        localisationVergers: donnees.localisationVergers, motDePasse: donnees.motDePasse
      });
    } catch (e) {
      // E1 : le serveur refuse (règle non respectée) → message, et la saisie est conservée
      afficherToast("Demande non envoyée", e.message, "erreur");
      return;
    }
    formulaire.reset();
    document.getElementById("confirmation-envoi").hidden = false;
    formulaire.hidden = true;
    afficherToast("Demande envoyée",
      `Merci ${echapper(donnees.prenom)} ! Votre compte sera activé après validation par l'administrateur.`);
  });

  // Afficher / masquer le mot de passe
  document.getElementById("voir-mdp").addEventListener("change", e => {
    const type = e.target.checked ? "text" : "password";
    document.getElementById("motDePasse").type = type;
    document.getElementById("confirmation").type = type;
  });
});
