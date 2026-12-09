/* =====================================================================
   OliveConnect — Espace Administrateur
   Cas 2.4.16 « Gérer les utilisateurs » (+ validation des inscriptions de 2.4.1)
   et gestion des référentiels : pressoirs, variétés, seuils de planification.
   Paquetage « comptes (comptes et sécurité) ».
   Les espaces des profils de la coopérative forment l'INTRANET ; la page
   d'accueil publique et l'inscription forment la partie Internet.
   Étape 5 : API /api/comptes, /api/inscriptions, /api/pressoirs, /api/parametres
   (GestionnaireComptes, GestionnairePressoirs, GestionnaireParametres). Le serveur
   tient le journal des opérations et protège le dernier administrateur actif (E2).
   ===================================================================== */

Espace.enregistrer("accueil", {
  async resume(zone) {
    const [u, demandes, pressoirs] = await Promise.all([Api.lire("/api/comptes"), Api.lire("/api/inscriptions"), Api.lire("/api/pressoirs")]);
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${u.filter(x => x.actif).length}</div><div class="libelle">Comptes actifs</div></div>
      <div class="tuile"><div class="valeur">${u.filter(x => x.profil === "Agriculteur").length}</div><div class="libelle">Agriculteurs</div></div>
      <div class="tuile"><div class="valeur">${demandes.filter(d => d.statut === "EN_ATTENTE").length}</div><div class="libelle">Inscriptions en attente</div></div>
      <div class="tuile"><div class="valeur">${pressoirs.length}</div><div class="libelle">Pressoirs</div></div>
    </div>`;
  }
});

/* =====================================================================
   Utilisateurs
   ===================================================================== */
let filtreProfil = "";

Espace.enregistrer("utilisateurs", {
  titre: "Utilisateurs",
  aide: `<ul><li><strong>Créer un compte</strong> pour un membre de la coopérative et choisir son profil.</li>
         <li><strong>Modifier</strong> ses informations ou son profil (ses droits).</li>
         <li><strong>Désactiver</strong> : le compte ne peut plus se connecter (ses données sont conservées).
         Le dernier administrateur actif ne peut pas être désactivé.</li></ul>`,
  async afficher(conteneur) {
    const [comptes, journal, pressoirs] = await Promise.all([Api.lire("/api/comptes"), Api.lire("/api/journal"), Api.lire("/api/pressoirs")]);
    const liste = comptes.filter(u => !filtreProfil || u.profil === filtreProfil)
      .sort((a, b) => a.profil.localeCompare(b.profil) || a.nom.localeCompare(b.nom));
    journal.sort((a, b) => b.date.localeCompare(a.date));
    conteneur.innerHTML = `
      <div class="entete-vue">
        <div class="champ" style="margin:0;min-width:240px"><label for="filtre-profil">Profil</label>
          <select id="filtre-profil">${options([["", "Tous les profils"], ...Object.entries(PROFILS).map(([k, p]) => [k, p.libelle])], filtreProfil)}</select></div>
        <button class="btn btn-principal" id="creer"><i data-lucide="user-plus"></i>Créer un compte</button>
      </div>
      <div class="tableau-conteneur"><table class="tableau">
        <caption class="visuellement-cache">Comptes utilisateurs</caption>
        <thead><tr><th>Nom</th><th>Identifiant</th><th>Profil</th><th>E-mail</th><th>Téléphone</th><th>Statut</th><th>Actions</th></tr></thead>
        <tbody>${liste.map(u => `<tr>
          <td><strong>${echapper(u.prenom)} ${echapper(u.nom)}</strong></td><td>${echapper(u.login)}</td>
          <td>${PROFILS[u.profil].libelle}${u.pressoirId ? `<br><span class="aide-champ">${echapper(pressoirs.find(p => p.id === u.pressoirId)?.nom ?? "")}</span>` : ""}</td>
          <td>${echapper(u.email ?? "")}</td><td>${echapper(u.telephone ?? "")}</td>
          <td>${u.actif ? '<span class="badge badge-vert">Actif</span>' : '<span class="badge badge-gris">Désactivé</span>'}</td>
          <td><div class="actions">
            <button class="btn btn-contour btn-petit" data-modifier="${u.id}" aria-label="Modifier"><i data-lucide="pencil"></i></button>
            <button class="btn btn-contour btn-petit" data-basculer="${u.id}">${u.actif ? "Désactiver" : "Activer"}</button>
          </div></td></tr>`).join("")}</tbody></table></div>
      <details class="carte-ui" style="margin-top:1.25rem"><summary><strong>Journal des opérations (${journal.length})</strong></summary>
        ${journal.length ? `<ul>${journal.map(j => `<li>${formaterDate(j.date)} — ${echapper(nomUtilisateur(j.administrateurId))} : ${echapper(j.operation)} (${echapper(j.cible)})</li>`).join("")}</ul>` : "<p>Aucune opération.</p>"}
      </details>`;

    const compte = b => comptes.find(u => u.id === Number(Object.values(b.dataset)[0]));
    conteneur.querySelector("#filtre-profil").addEventListener("change", e => { filtreProfil = e.target.value; Espace.rafraichir(); });
    conteneur.querySelector("#creer").addEventListener("click", () => formulaireCompte(comptes, pressoirs));
    conteneur.querySelectorAll("[data-modifier]").forEach(b => b.addEventListener("click", () => formulaireCompte(comptes, pressoirs, compte(b))));
    conteneur.querySelectorAll("[data-basculer]").forEach(b => b.addEventListener("click", () => basculerActif(compte(b))));
  }
});

/** A1 : création d'un compte ; A2 : modification des informations et du profil. */
function formulaireCompte(comptes, pressoirs, compte = null) {
  const c = compte ?? {};
  // E1 : e-mail ou identifiant déjà pris (aide à la saisie ; le serveur refait le contrôle)
  const dejaPris = (champ, valeur) => comptes.some(u => (u[champ] ?? "").toLowerCase() === valeur.trim().toLowerCase() && u.id !== c.id);
  const champs = `
    <div class="grille-form">
      <div class="champ"><label for="cpt-prenom">Prénom <span class="obligatoire">*</span></label><input id="cpt-prenom" name="prenom" value="${echapper(c.prenom ?? "")}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="cpt-nom">Nom <span class="obligatoire">*</span></label><input id="cpt-nom" name="nom" value="${echapper(c.nom ?? "")}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="cpt-login">Identifiant <span class="obligatoire">*</span></label><input id="cpt-login" name="login" value="${echapper(c.login ?? "")}" autocomplete="off"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="cpt-email">E-mail <span class="obligatoire">*</span></label><input id="cpt-email" name="email" type="email" value="${echapper(c.email ?? "")}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="cpt-tel">Téléphone <span class="obligatoire">*</span></label><input id="cpt-tel" name="telephone" inputmode="tel" value="${echapper(c.telephone ?? "")}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="cpt-profil">Profil <span class="obligatoire">*</span></label>
        <select id="cpt-profil" name="profil">${options(Object.entries(PROFILS).map(([k, p]) => [k, p.libelle]), c.profil ?? "ResponsableCollecte")}</select><div class="erreur-msg"></div></div>
      <div class="champ" id="bloc-pressoir"><label for="cpt-pressoir">Pressoir <span class="obligatoire">*</span></label>
        <select id="cpt-pressoir" name="pressoirId"><option value="">— Choisir —</option>${options(pressoirs.map(p => [p.id, p.nom]), c.pressoirId)}</select><div class="erreur-msg"></div></div>
      ${compte ? "" : `<div class="champ"><label for="cpt-mdp">Mot de passe initial <span class="obligatoire">*</span></label>
        <input id="cpt-mdp" name="motDePasse" type="text" autocomplete="off"><div class="aide-champ">À transmettre à la personne. Il est enregistré chiffré (BCrypt).</div><div class="erreur-msg"></div></div>`}
    </div>`;
  const estPressoir = () => document.getElementById("cpt-profil").value === "ResponsablePressoir";
  const regles = {
    "cpt-prenom": [Regles.obligatoire()], "cpt-nom": [Regles.obligatoire()],
    "cpt-login": [Regles.obligatoire(), Regles.motif(/^[a-z0-9._-]{3,}$/, "3 caractères minimum : minuscules, chiffres, point, tiret."),
      v => (dejaPris("login", v) ? "Cet identifiant est déjà utilisé." : null)],
    "cpt-email": [Regles.obligatoire(), Regles.email(), v => (dejaPris("email", v) ? "Cet e-mail est déjà utilisé par un autre compte." : null)],   // E1
    "cpt-tel": [Regles.obligatoire(), Regles.motif(/^\d{8}$/, "Le numéro doit contenir 8 chiffres.")],
    "cpt-pressoir": [v => (estPressoir() && !v ? "Choisissez le pressoir de ce responsable." : null)]
  };
  if (!compte) regles["cpt-mdp"] = [Regles.obligatoire(), Regles.motDePasseFort()];

  ouvrirFormulaire(compte ? "Modifier le compte" : "Créer un compte", champs, regles, async d => {
    const corps = {
      prenom: d.prenom.trim(), nom: d.nom.trim(), login: d.login.trim(), email: d.email.trim(), telephone: d.telephone.trim(),
      profil: d.profil, pressoirId: d.profil === "ResponsablePressoir" ? Number(d.pressoirId) : null,
      motDePasse: compte ? null : d.motDePasse
    };
    try {
      // E2 (changer le profil du dernier administrateur) : refusé par le serveur, message affiché
      if (compte) await Api.modifier(`/api/comptes/${compte.id}`, corps); else await Api.envoyer("/api/comptes", corps);
    } catch (e) { return e.message; }
    afficherToast(compte ? "Compte modifié" : "Compte créé",
      compte ? `${echapper(corps.prenom)} ${echapper(corps.nom)}.` : `${echapper(corps.login)} peut se connecter.`);
    Espace.rafraichir();
  }, form => {
    const maj = () => { form.querySelector("#bloc-pressoir").hidden = !estPressoir(); };
    form.querySelector("#cpt-profil").addEventListener("change", maj);
    maj();
  });
}

async function basculerActif(u) {
  if (u.actif) {
    const ok = await demanderConfirmation("Désactiver ce compte ?",
      `${echapper(u.prenom)} ${echapper(u.nom)} ne pourra plus se connecter. Ses données sont conservées.`, "Désactiver");
    if (!ok) return;
  }
  // E2 : le dernier administrateur actif ne peut pas être désactivé (règle du serveur)
  if (await tenter(() => Api.envoyer(`/api/comptes/${u.id}/activation`), "Opération refusée")) {
    afficherToast(u.actif ? "Compte désactivé" : "Compte réactivé", echapper(u.login));
  }
  Espace.rafraichir();
}

/* =====================================================================
   Demandes d'inscription (fiche 2.4.1 côté administrateur)
   ===================================================================== */
Espace.enregistrer("inscriptions", {
  titre: "Demandes d'inscription",
  aide: `<p>Les agriculteurs qui demandent un compte. <strong>Valider</strong> crée un compte Agriculteur
         (l'agriculteur se connecte avec le mot de passe qu'il a choisi à l'inscription) et simule l'e-mail d'activation.
         <strong>Refuser</strong> demande un motif.</p>`,
  async afficher(conteneur) {
    const [demandes, comptes] = await Promise.all([Api.lire("/api/inscriptions"), Api.lire("/api/comptes")]);
    const enAttente = demandes.filter(d => d.statut === "EN_ATTENTE");
    const traitees = demandes.filter(d => d.statut !== "EN_ATTENTE");
    const loginDe = id => comptes.find(u => u.id === id)?.login ?? "";
    conteneur.innerHTML = `
      ${enAttente.length === 0 ? blocVide("user-plus", "Aucune demande d'inscription en attente.") : `<div class="liste-cartes">${enAttente.map(d => `
        <article class="carte-ui">
          <div class="element-liste"><h3>${echapper(d.prenom)} ${echapper(d.nom)}</h3><span class="badge badge-ambre">En attente</span></div>
          <div class="details" style="font-size:.9rem;color:var(--gris);margin:.3rem 0 .75rem">
            CIN ${echapper(d.cin)} · ${echapper(d.telephone)} · ${echapper(d.email)}<br>
            ${echapper(d.adresse)} · ${d.nbVergers} verger(s) à ${echapper(d.localisationVergers)} · demande du ${formaterDate(d.dateDemande)}</div>
          <div class="ligne-boutons">
            <button class="btn btn-principal btn-petit" data-valider="${d.id}">Valider</button>
            <button class="btn btn-contour btn-petit" data-refuser="${d.id}">Refuser</button>
          </div>
        </article>`).join("")}</div>`}
      ${traitees.length ? `<details class="carte-ui" style="margin-top:1.25rem"><summary><strong>Demandes traitées (${traitees.length})</strong></summary><ul>${traitees.map(d =>
        `<li>${echapper(d.prenom)} ${echapper(d.nom)} — ${d.statut === "ACCEPTEE" ? `acceptée (identifiant ${echapper(loginDe(d.utilisateurId))})` : `refusée : ${echapper(d.motifRefus ?? "")}`}</li>`).join("")}</ul></details>` : ""}`;
    const demande = b => demandes.find(d => d.id === Number(Object.values(b.dataset)[0]));
    conteneur.querySelectorAll("[data-valider]").forEach(b => b.addEventListener("click", () => validerInscription(demande(b))));
    conteneur.querySelectorAll("[data-refuser]").forEach(b => b.addEventListener("click", () => refuserInscription(demande(b))));
  }
});

async function validerInscription(d) {
  // Le serveur crée le compte (identifiant libre « y.hammami »…), vérifie l'e-mail, écrit le journal
  const cree = await tenter(() => Api.envoyer(`/api/inscriptions/${d.id}/validation`), "Validation impossible");
  Espace.rafraichir();
  if (!cree) return;
  // Pas d'envoi réel d'e-mail dans ce prototype (décision 8) : on affiche ce qui serait envoyé
  ouvrirFenetre("Compte créé", `
    <p>Le compte de <strong>${echapper(d.prenom)} ${echapper(d.nom)}</strong> est actif avec le profil Agriculteur.</p>
    <p>Identifiant : <strong>${echapper(cree.login)}</strong><br>Mot de passe : celui choisi par l'agriculteur lors de son inscription.</p>
    <p class="aide-champ">E-mail d'activation simulé, adressé à ${echapper(cree.emailSimule)} (aucun envoi réel dans ce prototype).</p>`);
}

function refuserInscription(d) {
  ouvrirFormulaire("Refuser la demande", `
    <p>Demande de ${echapper(d.prenom)} ${echapper(d.nom)}.</p>
    <div class="champ"><label for="ins-motif">Motif <span class="obligatoire">*</span></label>
      <textarea id="ins-motif" name="motif" rows="3"></textarea><div class="erreur-msg"></div></div>`,
  { "ins-motif": [Regles.obligatoire("Le motif est obligatoire.")] }, async f => {
    try {
      await Api.envoyer(`/api/inscriptions/${d.id}/refus`, { motif: f.motif.trim() });
    } catch (e) { return e.message; }
    afficherToast("Demande refusée", `Le demandeur sera prévenu par e-mail (${echapper(d.email)}, simulé).`);
    Espace.rafraichir();
  });
}

/* =====================================================================
   Référentiels : pressoirs, variétés, seuils
   ===================================================================== */
Espace.enregistrer("referentiels", {
  titre: "Référentiels",
  aide: `<ul><li><strong>Pressoirs</strong> : nom, localisation, capacité de traitement.</li>
         <li><strong>Variétés</strong> : la liste proposée aux agriculteurs dans leurs formulaires.</li>
         <li><strong>Seuils</strong> : utilisés lors de la vérification avant planification (maturité minimale, pluie maximale).</li></ul>`,
  async afficher(conteneur) {
    const [pressoirs, p] = await Promise.all([Api.lire("/api/pressoirs"), Api.lire("/api/parametres")]);
    conteneur.innerHTML = `
      <div class="pile">
        <section class="carte-ui">
          <div class="element-liste"><h2 style="font-size:1.1rem;margin:0">Pressoirs</h2>
            <button class="btn btn-principal btn-petit" id="ajouter-pressoir"><i data-lucide="plus"></i>Ajouter</button></div>
          <div class="tableau-conteneur" style="box-shadow:none;margin-top:.75rem"><table class="tableau">
            <thead><tr><th>Nom</th><th>Localisation</th><th>Capacité disponible</th><th>Actions</th></tr></thead>
            <tbody>${pressoirs.map(x => `<tr><td><strong>${echapper(x.nom)}</strong></td><td>${echapper(x.localisation)}</td><td>${kg(x.capaciteDisponibleKg)}</td>
              <td><div class="actions">
                <button class="btn btn-contour btn-petit" data-modifier-pressoir="${x.id}" aria-label="Modifier"><i data-lucide="pencil"></i></button>
                <button class="btn btn-contour btn-petit" data-supprimer-pressoir="${x.id}" aria-label="Supprimer"><i data-lucide="trash-2"></i></button>
              </div></td></tr>`).join("")}</tbody></table></div>
        </section>

        <section class="carte-ui">
          <h2 style="font-size:1.1rem">Variétés d'olives</h2>
          <div class="ligne-boutons" style="margin-bottom:.75rem">${p.varietes.map(v =>
            `<span class="badge badge-olive" style="font-size:.85rem">${echapper(v)}
               <button type="button" data-retirer="${echapper(v)}" aria-label="Retirer ${echapper(v)}" style="border:0;background:none;cursor:pointer;color:inherit">✕</button></span>`).join("")}</div>
          <form id="form-variete" class="ligne-boutons" style="align-items:flex-start">
            <div class="champ" style="margin:0;min-width:220px"><label for="nouvelle-variete" class="visuellement-cache">Nouvelle variété</label>
              <input id="nouvelle-variete" name="variete" placeholder="Nouvelle variété"><div class="erreur-msg"></div></div>
            <button class="btn btn-secondaire">Ajouter</button>
          </form>
        </section>

        <section class="carte-ui">
          <h2 style="font-size:1.1rem">Seuils de planification</h2>
          <form id="form-seuils" class="grille-form" style="align-items:end">
            <div class="champ"><label for="seuil-maturite">Maturité minimale pour récolter</label>
              <select id="seuil-maturite" name="maturiteMinimale">${options(Object.entries(NIVEAU_MAT).map(([k, m]) => [k, m.libelle]), p.maturiteMinimale)}</select><div class="erreur-msg"></div></div>
            <div class="champ"><label for="seuil-pluie">Pluie maximale tolérée (mm)</label>
              <input id="seuil-pluie" name="pluieMaxMm" type="number" min="0" step="1" value="${p.pluieMaxMm}"><div class="erreur-msg"></div></div>
            <button class="btn btn-principal" style="margin-bottom:1rem">Enregistrer les seuils</button>
          </form>
        </section>
      </div>`;

    const pressoir = b => pressoirs.find(x => x.id === Number(Object.values(b.dataset)[0]));
    conteneur.querySelector("#ajouter-pressoir").addEventListener("click", () => formulairePressoir(pressoirs));
    conteneur.querySelectorAll("[data-modifier-pressoir]").forEach(b => b.addEventListener("click", () => formulairePressoir(pressoirs, pressoir(b))));
    conteneur.querySelectorAll("[data-supprimer-pressoir]").forEach(b => b.addEventListener("click", () => supprimerPressoir(pressoir(b))));

    // Variétés : POST /api/parametres/varietes et DELETE /api/parametres/varietes/{nom}
    conteneur.querySelectorAll("[data-retirer]").forEach(b => b.addEventListener("click", async () => {
      if (await tenter(() => Api.supprimer(`/api/parametres/varietes/${encodeURIComponent(b.dataset.retirer)}`))) {
        afficherToast("Variété retirée", echapper(b.dataset.retirer));
      }
      Espace.rafraichir();
    }));
    brancherValidation(conteneur.querySelector("#form-variete"), {
      "nouvelle-variete": [Regles.obligatoire("Saisissez un nom de variété."),
        v => (p.varietes.some(x => x.toLowerCase() === v.trim().toLowerCase()) ? "Cette variété existe déjà." : null)]
    }, async d => {
      if (await tenter(() => Api.envoyer("/api/parametres/varietes", { nom: d.variete.trim() }))) {
        afficherToast("Variété ajoutée", echapper(d.variete.trim()));
      }
      Espace.rafraichir();
    });

    brancherValidation(conteneur.querySelector("#form-seuils"), {
      "seuil-pluie": [Regles.obligatoire(), Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")]
    }, async d => {
      if (await tenter(() => Api.modifier("/api/parametres/seuils", { maturiteMinimale: d.maturiteMinimale, pluieMaxMm: Number(d.pluieMaxMm) }))) {
        afficherToast("Seuils enregistrés", "Ils s'appliquent aux prochaines planifications.");
      }
      Espace.rafraichir();
    });
  }
});

function formulairePressoir(pressoirs, p = null) {
  const x = p ?? {};
  ouvrirFormulaire(p ? "Modifier le pressoir" : "Ajouter un pressoir", `
    <div class="champ"><label for="pr-nom">Nom <span class="obligatoire">*</span></label><input id="pr-nom" name="nom" value="${echapper(x.nom ?? "")}"><div class="erreur-msg"></div></div>
    <div class="champ"><label for="pr-loc">Localisation <span class="obligatoire">*</span></label><input id="pr-loc" name="localisation" value="${echapper(x.localisation ?? "")}"><div class="erreur-msg"></div></div>
    <div class="champ"><label for="pr-cap">Capacité disponible (kg) <span class="obligatoire">*</span></label><input id="pr-cap" name="capacite" type="number" min="0" step="1" value="${x.capaciteDisponibleKg ?? ""}"><div class="erreur-msg"></div></div>`,
  {
    "pr-nom": [Regles.obligatoire(), v => (pressoirs.some(o => o.nom.toLowerCase() === v.trim().toLowerCase() && o.id !== x.id) ? "Ce nom est déjà utilisé." : null)],
    "pr-loc": [Regles.obligatoire()],
    "pr-cap": [Regles.obligatoire(), Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")]
  }, async d => {
    const corps = { nom: d.nom.trim(), localisation: d.localisation.trim(), capaciteDisponibleKg: Number(d.capacite) };
    try {
      if (p) await Api.modifier(`/api/pressoirs/${p.id}`, corps); else await Api.envoyer("/api/pressoirs", corps);
    } catch (e) { return e.message; }
    afficherToast(p ? "Pressoir modifié" : "Pressoir ajouté", echapper(corps.nom));
    Espace.rafraichir();
  });
}

async function supprimerPressoir(p) {
  if (!(await demanderConfirmation("Supprimer ce pressoir ?", `<strong>${echapper(p.nom)}</strong> sera retiré du référentiel.`, "Supprimer"))) return;
  // Refusé par le serveur s'il est utilisé par des tournées actives ou des responsables actifs
  if (await tenter(() => Api.supprimer(`/api/pressoirs/${p.id}`).then(() => true), "Suppression refusée")) {
    afficherToast("Pressoir supprimé", echapper(p.nom));
  }
  Espace.rafraichir();
}
