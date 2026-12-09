/* =====================================================================
   OliveConnect — Visite guidée (exigence de l'énoncé : « visite guidée
   proposée aux nouveaux utilisateurs »)
   Une visite = une liste d'étapes { cible, titre, texte }. À chaque
   étape, l'élément ciblé est mis en évidence et une bulle l'explique.
   ===================================================================== */

const Visite = (() => {
  let etapes = [];
  let index = 0;
  let bulle = null;
  let cibleCourante = null;

  /** Un élément est « visible » s'il occupe de la place à l'écran. */
  function estVisible(el) {
    return el && el.getClientRects().length > 0 && getComputedStyle(el).visibility !== "hidden";
  }

  function nettoyer() {
    cibleCourante?.classList.remove("visite-cible", "visite-statique");
    bulle?.remove();
    bulle = null;
  }

  function terminer() {
    nettoyer();
    document.removeEventListener("keydown", clavier);
  }

  function clavier(e) {
    if (e.key === "Escape") terminer();
    if (e.key === "ArrowRight") afficher(index + 1);
    if (e.key === "ArrowLeft") afficher(index - 1);
  }

  /** Place la bulle sous l'élément ciblé (ou au-dessus s'il n'y a pas la place). */
  function positionner(el) {
    const r = el.getBoundingClientRect();
    const hauteurBulle = bulle.offsetHeight;
    let haut = r.bottom + 12;
    if (haut + hauteurBulle > window.innerHeight) haut = Math.max(12, r.top - hauteurBulle - 12);
    const gauche = Math.min(Math.max(12, r.left), window.innerWidth - bulle.offsetWidth - 12);
    bulle.style.top = `${haut}px`;
    bulle.style.left = `${gauche}px`;
  }

  function afficher(i) {
    if (i < 0) return;
    if (i >= etapes.length) { terminer(); return; }
    nettoyer();
    index = i;
    const etape = etapes[i];
    const el = document.querySelector(etape.cible);
    if (!estVisible(el)) { afficher(i + 1); return; }   // élément caché (ex. sur téléphone) : on passe

    cibleCourante = el;
    el.classList.add("visite-cible");
    if (getComputedStyle(el).position === "static") el.classList.add("visite-statique");
    el.scrollIntoView({ block: "nearest" });     // défilement immédiat : la bulle se place au bon endroit

    bulle = document.createElement("div");
    bulle.className = "bulle-visite";
    bulle.setAttribute("role", "dialog");
    bulle.setAttribute("aria-label", "Visite guidée");
    bulle.innerHTML = `
      <h3>${etape.titre}</h3>
      <p>${etape.texte}</p>
      <div class="pied-bulle">
        <span class="etape">${i + 1} / ${etapes.length}</span>
        <span class="ligne-boutons">
          <button type="button" class="btn btn-contour btn-petit" data-action="passer">Passer</button>
          <button type="button" class="btn btn-principal btn-petit" data-action="suivant">${i === etapes.length - 1 ? "Terminer" : "Suivant"}</button>
        </span>
      </div>`;
    bulle.querySelector('[data-action="passer"]').addEventListener("click", terminer);
    bulle.querySelector('[data-action="suivant"]').addEventListener("click", () => afficher(i + 1));
    document.body.appendChild(bulle);
    positionner(el);
    window.onresize = () => bulle && positionner(el);
    bulle.querySelector('[data-action="suivant"]').focus();
  }

  return {
    /** Lance la visite. */
    demarrer(listeEtapes) {
      etapes = listeEtapes;
      document.addEventListener("keydown", clavier);
      afficher(0);
    },

    /** Lance la visite seulement au premier accès de cet utilisateur. */
    demarrerSiPremiereFois(listeEtapes, login) {
      const cle = `oliveconnect-visite-${login}`;
      if (localStorage.getItem(cle)) return;
      localStorage.setItem(cle, "faite");
      setTimeout(() => this.demarrer(listeEtapes), 600);   // petite pause : la page finit de s'afficher
    }
  };
})();
