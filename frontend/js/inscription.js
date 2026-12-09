/* =====================================================================
   OliveConnect — Page « Demander une inscription »
   Cas d'utilisation « Demander une inscription » (fiche 2.4.1)
   - étape 3 : saisie des informations et description des vergers
   - étape 4 : acceptation des conditions d'utilisation
   - étape 5 / E1 : validation, message explicite, saisie conservée
   - étape 7 : confirmation « compte activé après validation »
   À l'étape 5 du projet, la demande sera envoyée au serveur (statut
   « En attente », notification de l'Administrateur, contrôle des
   doublons e-mail / CIN = exception E2).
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

  brancherValidation(formulaire, regles, donnees => {
    // Étape 5 du projet : ici, envoi de la demande au serveur (fetch POST).
    // Le mot de passe ne sera JAMAIS conservé dans le navigateur.
    // En attendant le serveur, la demande est rangée dans le magasin local :
    // l'administrateur la verra dans « Demandes d'inscription ».
    Magasin.ajouter("demandesInscription", {
      nom: donnees.nom, prenom: donnees.prenom, cin: donnees.cin, telephone: donnees.telephone,
      email: donnees.email, adresse: donnees.adresse, nbVergers: Number(donnees.nbVergers),
      localisationVergers: donnees.localisationVergers, dateDemande: aujourdhui(), statut: "EN_ATTENTE"
    });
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
