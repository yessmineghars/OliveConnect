/* =====================================================================
   OliveConnect — Validation des formulaires (réutilisable)
   Principe : pour chaque champ, une liste de RÈGLES. Une règle est une
   fonction qui reçoit la valeur saisie et renvoie :
     - null            si la valeur est correcte,
     - un message      (texte de l'erreur) sinon.
   Le premier message d'erreur trouvé est affiché sous le champ.
   (Le serveur revérifiera tout à l'étape 4 : on ne fait jamais
    confiance au seul navigateur.)
   ===================================================================== */

/** Bibliothèque de règles prêtes à l'emploi. */
const Regles = {
  obligatoire: (message = "Ce champ est obligatoire.") =>
    valeur => (valeur.trim() === "" ? message : null),

  longueurMin: (min, message) =>
    valeur => (valeur.trim().length < min ? (message ?? `Au moins ${min} caractères.`) : null),

  motif: (expression, message) =>
    valeur => (valeur.trim() !== "" && !expression.test(valeur.trim()) ? message : null),

  email: () =>
    Regles.motif(/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/, "Adresse e-mail mal formée (exemple : nom@domaine.tn)."),

  /** Mot de passe « fort » : 8 caractères minimum, au moins une lettre et un chiffre. */
  motDePasseFort: () =>
    valeur => (valeur.length < 8 || !/[A-Za-z]/.test(valeur) || !/\d/.test(valeur)
      ? "Mot de passe trop faible : 8 caractères minimum, avec au moins une lettre et un chiffre."
      : null),

  /** La valeur doit être identique à celle d'un autre champ (confirmation). */
  identiqueA: (idAutreChamp, message) =>
    valeur => (valeur !== document.getElementById(idAutreChamp).value ? message : null),

  coche: (message) =>
    (valeur, champ) => (!champ.checked ? message : null)
};

/** Affiche (ou efface) le message d'erreur sous un champ. */
function afficherErreurChamp(champ, message) {
  const bloc = champ.closest(".champ, .case-a-cocher");
  const zoneMessage = bloc.querySelector(".erreur-msg");
  bloc.classList.toggle("invalide", Boolean(message));
  champ.setAttribute("aria-invalid", Boolean(message));      // annoncé par les lecteurs d'écran
  if (zoneMessage) zoneMessage.textContent = message ?? "";
}

/** Vérifie un champ avec ses règles ; renvoie true s'il est valide. */
function validerChamp(champ, regles) {
  for (const regle of regles) {
    const message = regle(champ.value, champ);
    if (message) {
      afficherErreurChamp(champ, message);
      return false;
    }
  }
  afficherErreurChamp(champ, null);
  return true;
}

/**
 * Branche la validation sur un formulaire.
 * @param {HTMLFormElement} formulaire
 * @param {Object} reglesParChamp  { idDuChamp: [règle1, règle2…], … }
 * @param {Function} siValide      appelée avec les données quand TOUT est correct
 */
function brancherValidation(formulaire, reglesParChamp, siValide) {
  formulaire.noValidate = true;     // on remplace les bulles du navigateur par nos messages en français

  // Vérification d'un champ dès qu'on le quitte (« blur »), puis à chaque modification
  for (const [id, regles] of Object.entries(reglesParChamp)) {
    const champ = document.getElementById(id);
    champ.addEventListener("blur", () => validerChamp(champ, regles));
    champ.addEventListener("input", () => {
      if (champ.getAttribute("aria-invalid") === "true") validerChamp(champ, regles);
    });
  }

  formulaire.addEventListener("submit", evenement => {
    evenement.preventDefault();     // empêche le navigateur de recharger la page
    let premierInvalide = null;
    for (const [id, regles] of Object.entries(reglesParChamp)) {
      const champ = document.getElementById(id);
      if (!validerChamp(champ, regles) && !premierInvalide) premierInvalide = champ;
    }
    if (premierInvalide) {
      premierInvalide.focus();      // on amène l'utilisateur sur la première erreur
      afficherToast("Formulaire incomplet", "Corrigez les champs signalés en rouge.", "erreur");
      return;                       // la saisie est conservée (exception E1 des fiches)
    }
    siValide(Object.fromEntries(new FormData(formulaire)));
  });
}
