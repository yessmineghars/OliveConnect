/* =====================================================================
   OliveConnect — Cadre commun des espaces privés
   - construit le menu latéral selon le PROFIL de l'utilisateur connecté
   - affiche la « vue » (l'écran) demandée dans l'adresse : page.html#vergers
   - gère la cloche des notifications, l'aide contextuelle, la visite guidée
   Chaque espace (agriculteur.js, collecte.js…) enregistre ses vues avec
   Espace.enregistrer("vergers", { titre, aide, afficher(conteneur, utilisateur) }).
   Une vue = une classe frontière de la conception.
   ===================================================================== */

/** Menu de chaque profil : identifiant de vue, libellé, icône Lucide. */
const MENUS = {
  Agriculteur: [
    ["accueil", "Accueil", "house"],
    ["vergers", "Mes vergers", "trees"],
    ["declarer", "Déclarer une récolte", "wheat"],
    ["signaler", "Signaler une alerte", "siren"],
    ["recoltes", "Mes récoltes", "clipboard-list"],
    ["alertes", "Mes alertes", "triangle-alert"],
    ["tournees", "Mes tournées", "route"],
    ["notifications", "Notifications", "bell"]
  ],
  ResponsableCollecte: [
    ["accueil", "Accueil", "house"],
    ["demandes", "Demandes de récolte", "inbox"],
    ["alertes", "Alertes terrain", "siren"],
    ["planifier", "Planifier une tournée", "calendar-days"],
    ["tournees", "Tournées", "route"],
    ["carte", "Carte des vergers", "map-pinned"],
    ["indicateurs", "Tableau de bord", "chart-column"],
    ["notifications", "Notifications", "bell"]
  ],
  ChefEquipe: [
    ["accueil", "Accueil", "house"],
    ["tournees", "Mes tournées", "route"],
    ["notifications", "Notifications", "bell"]
  ],
  ResponsableLogistique: [
    ["accueil", "Accueil", "house"],
    ["ouvriers", "Ouvriers", "users"],
    ["materiels", "Matériels", "tractor"],
    ["calendrier", "Calendrier des ressources", "calendar-days"],
    ["approvisionnements", "Approvisionnements", "package"],
    ["notifications", "Notifications", "bell"]
  ],
  ResponsablePressoir: [
    ["accueil", "Accueil", "house"],
    ["receptions", "Réceptions", "scale"],
    ["notifications", "Notifications", "bell"]
  ],
  Administrateur: [
    ["accueil", "Accueil", "house"],
    ["utilisateurs", "Utilisateurs", "user-cog"],
    ["inscriptions", "Demandes d'inscription", "user-plus"],
    ["referentiels", "Référentiels", "database"],
    ["indicateurs", "Tableau de bord", "chart-column"],
    ["notifications", "Notifications", "bell"]
  ]
};

const Espace = (() => {
  const vues = {};
  let utilisateur = null;
  let vueCourante = null;

  /* ---------- Construction du cadre (menu, barre du haut, contenu) ---------- */
  function construireCadre() {
    const menu = MENUS[utilisateur.profil];
    document.body.insertAdjacentHTML("afterbegin", `
      <aside class="menu-lateral" id="menu-lateral" aria-label="Menu de l'espace">
        <a class="logo" href="index.html"><img src="img/logo.svg" alt=""><span>Olive<b>Connect</b></span></a>
        <nav>
          ${menu.map(([id, libelle, icone]) =>
            `<a href="#${id}" data-vue="${id}"><i data-lucide="${icone}"></i>${libelle}</a>`).join("")}
        </nav>
        <div class="profil-menu">
          <strong>${echapper(utilisateur.prenom)} ${echapper(utilisateur.nom)}</strong><br>
          ${PROFILS[utilisateur.profil].libelle}
        </div>
      </aside>
      <div class="voile" id="voile" hidden></div>
      <div class="zone-principale">
        <header class="barre-haut">
          <button class="bouton-icone burger-espace" id="bouton-menu" aria-label="Ouvrir le menu" aria-expanded="false"><i data-lucide="menu"></i></button>
          <h1 id="titre-vue">OliveConnect</h1>
          <a class="bouton-icone" id="cloche" href="#notifications" aria-label="Notifications">
            <i data-lucide="bell"></i><span class="pastille-compteur" id="compteur-notifs" hidden></span>
          </a>
          <div class="profil-utilisateur" id="profil-utilisateur">
            <strong>${echapper(utilisateur.prenom)} ${echapper(utilisateur.nom)}</strong><br>
            <span>${PROFILS[utilisateur.profil].libelle}</span>
          </div>
          <button class="bouton-icone" id="bouton-deconnexion" aria-label="Se déconnecter" title="Se déconnecter"><i data-lucide="log-out"></i></button>
        </header>
        <main class="contenu" id="contenu" tabindex="-1"></main>
      </div>`);

    // Menu ☰ sur téléphone
    const lateral = document.getElementById("menu-lateral");
    const voile = document.getElementById("voile");
    const boutonMenu = document.getElementById("bouton-menu");
    const basculer = ouvrir => {
      lateral.classList.toggle("ouvert", ouvrir);
      voile.hidden = !ouvrir;
      boutonMenu.setAttribute("aria-expanded", ouvrir);
    };
    boutonMenu.addEventListener("click", () => basculer(!lateral.classList.contains("ouvert")));
    voile.addEventListener("click", () => basculer(false));
    lateral.querySelectorAll("nav a").forEach(a => a.addEventListener("click", () => basculer(false)));

    document.getElementById("bouton-deconnexion").addEventListener("click", () => Session.deconnecter());
    construireAide();
  }

  /* ---------- Aide contextuelle : le texte change avec la vue ---------- */
  function construireAide() {
    const bouton = document.createElement("button");
    bouton.className = "aide-flottante";
    bouton.textContent = "?";
    bouton.title = "Aide sur cet écran";
    bouton.setAttribute("aria-label", "Aide sur cet écran");
    const fenetre = document.createElement("dialog");
    fenetre.className = "fenetre-aide";
    bouton.addEventListener("click", () => {
      const vue = vues[vueCourante];
      fenetre.innerHTML = `
        <h2>Aide — ${vue?.titre ?? "OliveConnect"}</h2>
        ${vue?.aide ?? "<p>Utilisez le menu pour accéder à vos différentes actions.</p>"}
        <div class="ligne-boutons" style="margin-top:1rem">
          <button class="btn btn-principal" data-fermer>J'ai compris</button>
          <button class="btn btn-contour" data-visite>Revoir la visite guidée</button>
        </div>`;
      fenetre.querySelector("[data-fermer]").addEventListener("click", () => fenetre.close());
      fenetre.querySelector("[data-visite]").addEventListener("click", () => { fenetre.close(); Visite.demarrer(etapesVisite()); });
      fenetre.showModal();
    });
    document.body.append(bouton, fenetre);
  }

  /* ---------- Visite guidée du cadre ---------- */
  function etapesVisite() {
    return [
      { cible: "#contenu", titre: `Bienvenue, ${echapper(utilisateur.prenom)} !`, texte: "Voici votre espace OliveConnect. Cette visite rapide vous montre où trouver chaque chose." },
      { cible: "#menu-lateral nav", titre: "Votre menu", texte: "Chaque rubrique correspond à une de vos actions. Le menu ne montre que ce que votre profil a le droit de faire." },
      { cible: "#bouton-menu", titre: "Le menu sur téléphone", texte: "Sur téléphone, touchez ce bouton pour ouvrir le menu." },
      { cible: "#cloche", titre: "Vos notifications", texte: "Le nombre rouge indique les notifications non lues : nouvelle demande, tournée planifiée, alerte…" },
      { cible: ".aide-flottante", titre: "Aide permanente", texte: "Ce bouton affiche l'aide de l'écran où vous vous trouvez. Vous pouvez aussi y relancer cette visite." },
      { cible: "#bouton-deconnexion", titre: "Déconnexion", texte: "Pensez à vous déconnecter, surtout sur un appareil partagé." }
    ];
  }

  /* ---------- Notifications ---------- */
  /** Le serveur ne renvoie que MES notifications, les plus récentes d'abord. */
  function mesNotifications() {
    return Api.lire("/api/notifications");
  }

  async function majCompteurNotifications() {
    let nonLues;
    try {
      nonLues = (await Api.lire("/api/notifications/non-lues")).nombre;
    } catch {
      return;                          // serveur momentanément injoignable : on réessaiera
    }
    const pastille = document.getElementById("compteur-notifs");
    pastille.hidden = nonLues === 0;
    pastille.textContent = nonLues;
    document.getElementById("cloche").setAttribute("aria-label", `Notifications (${nonLues} non lue(s))`);
  }

  /* ---------- Affichage d'une vue selon l'adresse (#vue) ---------- */
  async function afficherVue() {
    const menu = MENUS[utilisateur.profil];
    const demande = location.hash.slice(1) || "accueil";
    const id = menu.some(([v]) => v === demande) ? demande : "accueil";   // vue inconnue → accueil
    vueCourante = id;

    // Le lien de la vue affichée est marqué « page courante » (mis en valeur par le CSS)
    document.querySelectorAll("#menu-lateral nav a").forEach(a => {
      if (a.dataset.vue === id) a.setAttribute("aria-current", "page");
      else a.removeAttribute("aria-current");
    });

    const libelleMenu = menu.find(([v]) => v === id)[1];
    const vue = vues[id];
    document.getElementById("titre-vue").textContent = vue?.titre ?? libelleMenu;
    document.title = `${vue?.titre ?? libelleMenu} — OliveConnect`;

    const contenu = document.getElementById("contenu");
    contenu.innerHTML = "";
    contenu.classList.remove("apparition");
    void contenu.offsetWidth;            // relance l'animation d'apparition
    contenu.classList.add("apparition");

    if (vue) {
      // Les vues lisent leurs données sur le serveur : on attend la réponse (« await »)
      try {
        if (utilisateur.profil !== "Agriculteur") await chargerNoms();   // noms des personnes et des vergers
        await vue.afficher(contenu, utilisateur);
      } catch (e) {
        contenu.innerHTML = blocVide("triangle-alert", echapper(e.message));
      }
    } else {
      contenu.innerHTML = `<div class="carte-ui vide"><i data-lucide="pencil"></i>
        <p><strong>${libelleMenu}</strong> : écran prévu dans la suite de l'étape 2.</p></div>`;
    }
    majCompteurNotifications();
    if (window.lucide) lucide.createIcons();
  }

  /* ---------- Vues communes à tous les profils ---------- */
  function enregistrerVuesCommunes() {
    // On garde ce que l'espace a déjà enregistré (ex. le résumé de l'accueil) : fusion à la fin
    const dejaEnregistrees = { accueil: vues.accueil, notifications: vues.notifications };
    vues.accueil = {
      titre: "Accueil",
      aide: "<p>L'accueil résume votre activité et donne accès rapidement à vos actions.</p>",
      async afficher(conteneur) {
        const raccourcis = MENUS[utilisateur.profil].filter(([v]) => v !== "accueil");
        conteneur.innerHTML = `
          <div class="entete-vue"><div>
            <h2>Bonjour ${echapper(utilisateur.prenom)} 👋</h2>
            <p>${PROFILS[utilisateur.profil].libelle} — ${formaterDate(aujourdhui())}</p>
          </div></div>
          <div id="resume-accueil"></div>
          <div class="grille grille-3" style="margin-top:1.25rem">
            ${raccourcis.map(([id, libelle, icone]) => `
              <a class="carte-ui survolable" href="#${id}" style="text-decoration:none;color:inherit">
                <div class="icone-ronde"><i data-lucide="${icone}"></i></div><h3>${libelle}</h3>
              </a>`).join("")}
          </div>`;
        await vues.accueil.resume?.(conteneur.querySelector("#resume-accueil"), utilisateur);
      }
    };

    vues.notifications = {
      titre: "Notifications",
      aide: "<p>Retrouvez ici les messages qui vous concernent. Ils sont marqués comme lus quand vous ouvrez cet écran.</p>",
      async afficher(conteneur) {
        const liste = await mesNotifications();
        conteneur.innerHTML = liste.length === 0
          ? `<div class="carte-ui vide"><i data-lucide="bell"></i><p>Aucune notification pour le moment.</p></div>`
          : `<div class="liste-cartes">${liste.map(n => `
              <article class="carte-ui element-liste">
                <div><p style="color:var(--anthracite);margin:0">${echapper(n.message)}</p>
                     <div class="details">${formaterDate(n.dateEnvoi)}</div></div>
                ${n.lue ? "" : '<span class="badge badge-rouge">Nouvelle</span>'}
              </article>`).join("")}</div>`;
        if (liste.some(n => !n.lue)) await Api.envoyer("/api/notifications/lues");   // tout marquer comme lu
      }
    };
    for (const id of ["accueil", "notifications"]) vues[id] = { ...vues[id], ...dejaEnregistrees[id] };
  }

  return {
    /** Enregistre une vue (un écran) de l'espace. */
    enregistrer(id, definition) {
      vues[id] = { ...vues[id], ...definition };
    },

    /** Point d'entrée d'une page d'espace. */
    async demarrer(profil) {
      utilisateur = await Session.exigerProfil(profil);    // demande au serveur « qui suis-je ? »
      if (!utilisateur) return;
      Api.siNonConnecte(() => window.location.replace("connexion.html"));   // session expirée
      setInterval(majCompteurNotifications, 30000);          // nouvelles notifications : toutes les 30 s
      enregistrerVuesCommunes();
      construireCadre();
      window.addEventListener("hashchange", afficherVue);
      afficherVue();
      Visite.demarrerSiPremiereFois(etapesVisite(), utilisateur.login);
    },

    /** Réaffiche la vue courante (après une modification des données). */
    rafraichir() { afficherVue(); },

    /** Change de vue par programme, ex. Espace.aller("recoltes"). */
    aller(id) {
      if (location.hash === `#${id}`) afficherVue(); else location.hash = id;
    },

    utilisateur() { return utilisateur; }
  };
})();

/* ---------------------------------------------------------------------
   Outils communs aux écrans des espaces
   --------------------------------------------------------------------- */

/** Fenêtre de confirmation ; renvoie une promesse : true si l'utilisateur confirme. */
function demanderConfirmation(titre, texte, libelleOui = "Confirmer") {
  return new Promise(resoudre => {
    const fenetre = document.createElement("dialog");
    fenetre.className = "fenetre";
    fenetre.innerHTML = `<h2>${titre}</h2><p>${texte}</p>
      <div class="ligne-boutons" style="justify-content:flex-end;margin-top:1rem">
        <button class="btn btn-contour" value="non">Annuler</button>
        <button class="btn btn-principal" value="oui">${libelleOui}</button>
      </div>`;
    // La réponse est donnée dès le clic (sans attendre l'événement « close ») ; Échap = « Annuler »
    const repondre = oui => { resoudre(oui); fenetre.close(); fenetre.remove(); };
    fenetre.querySelectorAll("button").forEach(b => b.addEventListener("click", () => repondre(b.value === "oui")));
    fenetre.addEventListener("cancel", e => { e.preventDefault(); repondre(false); });
    document.body.appendChild(fenetre);
    fenetre.showModal();
  });
}

/**
 * Ouvre une fenêtre contenant un formulaire.
 * @param {string} titre
 * @param {string} champsHtml  le HTML des champs (sans la balise <form>)
 * @param {Object} regles      règles de validation par identifiant de champ
 * @param {Function} siValide  reçoit les données ; renvoie un message d'erreur (texte) pour garder la fenêtre ouverte
 *                             (peut être « async » et attendre une confirmation)
 * @param {Function} [apresOuverture] appelée avec le formulaire une fois affiché (ex. pour une carte)
 */
function ouvrirFormulaire(titre, champsHtml, regles, siValide, apresOuverture) {
  const fenetre = document.createElement("dialog");
  fenetre.className = "fenetre";
  fenetre.innerHTML = `<form><h2>${titre}</h2>${champsHtml}
    <div class="ligne-boutons" style="justify-content:flex-end;margin-top:1rem">
      <button type="button" class="btn btn-contour" data-annuler>Annuler</button>
      <button type="submit" class="btn btn-principal">Enregistrer</button>
    </div></form>`;
  document.body.appendChild(fenetre);
  const formulaire = fenetre.querySelector("form");
  fenetre.querySelector("[data-annuler]").addEventListener("click", () => fenetre.close());
  fenetre.addEventListener("close", () => fenetre.remove());
  brancherValidation(formulaire, regles, async donnees => {
    // « await » : siValide peut attendre une confirmation avant de répondre
    const erreur = await siValide(donnees, formulaire);
    if (erreur) afficherToast("Enregistrement impossible", erreur, "erreur");
    else fenetre.close();
  });
  fenetre.showModal();
  if (window.lucide) lucide.createIcons();
  apresOuverture?.(formulaire);
}

/** Fenêtre d'information (consultation) ; renvoie l'élément <dialog> pour y brancher des boutons. */
function ouvrirFenetre(titre, contenuHtml, boutonsHtml = "") {
  const fenetre = document.createElement("dialog");
  fenetre.className = "fenetre";
  fenetre.innerHTML = `<h2>${titre}</h2>${contenuHtml}
    <div class="ligne-boutons" style="justify-content:flex-end;margin-top:1.25rem">
      ${boutonsHtml}<button class="btn btn-contour" data-fermer>Fermer</button>
    </div>`;
  fenetre.querySelector("[data-fermer]").addEventListener("click", () => fenetre.close());
  fenetre.addEventListener("close", () => fenetre.remove());
  document.body.appendChild(fenetre);
  fenetre.showModal();
  if (window.lucide) lucide.createIcons();
  return fenetre;
}

/** Bloc « rien à afficher ». */
function blocVide(icone, texte) {
  return `<div class="carte-ui vide"><i data-lucide="${icone}"></i><p>${texte}</p></div>`;
}

/* ---------------------------------------------------------------------
   Noms affichés : le serveur envoie des IDENTIFIANTS (chefEquipeId: 4, vergerId: 2…).
   Avant chaque écran du personnel, on relit l'annuaire et la liste des vergers
   pour pouvoir écrire « Hedi Jemli » ou « Verger des Oliviers » au lieu d'un numéro.
   --------------------------------------------------------------------- */
const Noms = { personnes: new Map(), vergers: new Map() };

async function chargerNoms() {
  const [personnes, vergers] = await Promise.all([Api.lire("/api/annuaire"), Api.lire("/api/vergers")]);
  Noms.personnes = new Map(personnes.map(p => [p.id, p]));
  Noms.vergers = new Map(vergers.map(v => [v.id, v]));
}

/** Nom complet d'une personne à partir de son identifiant. */
function nomUtilisateur(id) {
  const u = Noms.personnes.get(id);
  return u ? `${u.prenom} ${u.nom}` : "—";
}

/** Le verger (objet complet) à partir de son identifiant. */
const vergerConnu = id => Noms.vergers.get(id);

/**
 * Lance une action sur le serveur (ex. accepter une demande). Si le serveur refuse
 * (règle métier, transition interdite, droits…), on affiche SON message et on renvoie null.
 */
async function tenter(action, titreErreur = "Action refusée") {
  try {
    return await action();
  } catch (e) {
    afficherToast(titreErreur, echapper(e.message), "erreur");
    return null;
  }
}

/** Quantité en kilogrammes, écrite à la française : 12 000 kg */
const kg = n => `${Number(n).toLocaleString("fr-FR")} kg`;

function nomVerger(id) {
  return Noms.vergers.get(id)?.nom ?? "Verger supprimé";
}

/** Nombre strictement positif (superficie, quantité). */
const nombrePositif = message => valeur =>
  valeur.trim() !== "" && !(Number(valeur) > 0) ? message : null;

/** Date qui n'est pas dans le passé. */
const pasDansLePasse = message => valeur =>
  valeur && valeur < aujourdhui() ? message : null;

/** Liste d'options HTML pour un <select>. */
const options = (liste, choisie = "") => liste.map(([valeur, libelle]) =>
  `<option value="${echapper(String(valeur))}" ${String(valeur) === String(choisie) ? "selected" : ""}>${echapper(libelle)}</option>`).join("");

