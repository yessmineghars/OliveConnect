/* =====================================================================
   OliveConnect — Fonctions communes à toutes les pages
   - afficherToast() : message de confirmation ou d'erreur
   - menu ☰ sur téléphone
   - fenêtre d'aide contextuelle (bouton « ? »)
   - affichage des icônes Lucide
   ===================================================================== */

/**
 * Affiche un petit message (toast) en haut à droite, qui disparaît seul.
 * @param {string} titre   ex. « Demande envoyée »
 * @param {string} texte   ex. « Votre compte sera activé après validation. »
 * @param {"ok"|"erreur"} type
 */
function afficherToast(titre, texte, type = "ok") {
  let zone = document.getElementById("zone-toasts");
  if (!zone) {                                   // on crée la zone la première fois
    zone = document.createElement("div");
    zone.id = "zone-toasts";
    zone.setAttribute("aria-live", "polite");   // les lecteurs d'écran annoncent le message
    document.body.appendChild(zone);
  }
  const toast = document.createElement("div");
  toast.className = "toast " + type;
  toast.innerHTML = `<strong>${type === "ok" ? "✓" : "!"}</strong>
                     <div><strong>${titre}</strong><br>${texte}</div>`;
  zone.appendChild(toast);

  setTimeout(() => {                             // après 4,5 s : animation de sortie…
    toast.classList.add("disparait");
    toast.addEventListener("animationend", () => toast.remove());   // …puis suppression
  }, 4500);
}

/**
 * Neutralise les caractères spéciaux HTML (< > & " ') d'un texte avant de
 * l'insérer dans la page. Empêche qu'un texte saisi par un utilisateur
 * (ex. un nom de verger) soit interprété comme du code (faille « XSS »).
 */
function echapper(texte) {
  const div = document.createElement("div");
  div.textContent = texte ?? "";
  return div.innerHTML;
}

/** Menu ☰ : ouvre / ferme le menu principal sur téléphone. */
function initialiserMenu() {
  const bouton = document.querySelector(".burger");
  const menu = document.querySelector(".menu-principal");
  if (!bouton || !menu) return;

  bouton.addEventListener("click", () => {
    const ouvert = menu.classList.toggle("ouvert");   // ajoute la classe si absente, l'enlève sinon
    bouton.setAttribute("aria-expanded", ouvert);
  });
  // Un clic sur un lien du menu le referme (utile sur téléphone)
  menu.querySelectorAll("a").forEach(lien =>
    lien.addEventListener("click", () => menu.classList.remove("ouvert")));
}

/**
 * Aide contextuelle : chaque page contient un <template id="aide-page">
 * avec son propre texte d'aide. Le bouton « ? » l'affiche dans une fenêtre.
 */
function initialiserAide() {
  const modele = document.getElementById("aide-page");
  if (!modele) return;

  const bouton = document.createElement("button");
  bouton.className = "aide-flottante";
  bouton.textContent = "?";
  bouton.title = "Aide sur cette page";
  bouton.setAttribute("aria-label", "Aide sur cette page");

  const fenetre = document.createElement("dialog");
  fenetre.className = "fenetre-aide";
  fenetre.appendChild(modele.content.cloneNode(true));          // copie le texte d'aide de la page
  const fermer = document.createElement("button");
  fermer.className = "btn btn-principal";
  fermer.textContent = "J'ai compris";
  fermer.addEventListener("click", () => fenetre.close());
  fenetre.appendChild(fermer);

  bouton.addEventListener("click", () => fenetre.showModal());
  document.body.append(bouton, fenetre);
}

// Quand le HTML de la page est entièrement chargé, on lance les initialisations
document.addEventListener("DOMContentLoaded", () => {
  initialiserMenu();
  initialiserAide();
  if (window.lucide) lucide.createIcons();   // remplace les <i data-lucide="…"> par des icônes
});
