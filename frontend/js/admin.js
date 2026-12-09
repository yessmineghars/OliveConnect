/* =====================================================================
   OliveConnect — Espace Administrateur
   Cas 2.4.16 « Gérer les utilisateurs » (+ validation des inscriptions de 2.4.1)
   et gestion des référentiels : pressoirs, variétés, seuils de planification.
   Paquetage « comptes (comptes et sécurité) ».
   Les espaces des profils de la coopérative forment l'INTRANET ; la page
   d'accueil publique et l'inscription forment la partie Internet.
   ===================================================================== */

/** Journal des opérations sur les comptes (exigence de la fiche 2.4.16). */
function journaliser(operation, cible) {
  const admin = Espace.utilisateur();
  Magasin.ajouter("journalComptes", { date: maintenant(), administrateurId: admin.id, operation, cible });
}

const adminsActifs = () => Magasin.lire("utilisateurs").filter(u => u.profil === "Administrateur" && u.actif);

/** E2 : on ne retire jamais le dernier administrateur actif. */
function estDernierAdmin(u) {
  return u.profil === "Administrateur" && u.actif && adminsActifs().length === 1;
}

Espace.enregistrer("accueil", {
  resume(zone) {
    const u = Magasin.lire("utilisateurs");
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${u.filter(x => x.actif).length}</div><div class="libelle">Comptes actifs</div></div>
      <div class="tuile"><div class="valeur">${u.filter(x => x.profil === "Agriculteur").length}</div><div class="libelle">Agriculteurs</div></div>
      <div class="tuile"><div class="valeur">${Magasin.lire("demandesInscription").filter(d => d.statut === "EN_ATTENTE").length}</div><div class="libelle">Inscriptions en attente</div></div>
      <div class="tuile"><div class="valeur">${Magasin.lire("pressoirs").length}</div><div class="libelle">Pressoirs</div></div>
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
  afficher(conteneur) {
    const liste = Magasin.lire("utilisateurs").filter(u => !filtreProfil || u.profil === filtreProfil)
      .sort((a, b) => a.profil.localeCompare(b.profil) || a.nom.localeCompare(b.nom));
    const journal = Magasin.lire("journalComptes").sort((a, b) => b.date.localeCompare(a.date));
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
          <td>${PROFILS[u.profil].libelle}${u.pressoirId ? `<br><span class="aide-champ">${echapper(Magasin.trouver("pressoirs", u.pressoirId)?.nom ?? "")}</span>` : ""}</td>
          <td>${echapper(u.email ?? "")}</td><td>${echapper(u.telephone ?? "")}</td>
          <td>${u.actif ? '<span class="badge badge-vert">Actif</span>' : '<span class="badge badge-gris">Désactivé</span>'}</td>
          <td><div class="actions">
            <button class="btn btn-contour btn-petit" data-modifier="${u.id}" aria-label="Modifier"><i data-lucide="pencil"></i></button>
            <button class="btn btn-contour btn-petit" data-basculer="${u.id}">${u.actif ? "Désactiver" : "Activer"}</button>
          </div></td></tr>`).join("")}</tbody></table></div>
      <details class="carte-ui" style="margin-top:1.25rem"><summary><strong>Journal des opérations (${journal.length})</strong></summary>
        ${journal.length ? `<ul>${journal.map(j => `<li>${formaterDate(j.date)} — ${echapper(nomUtilisateur(j.administrateurId))} : ${echapper(j.operation)} (${echapper(j.cible)})</li>`).join("")}</ul>` : "<p>Aucune opération.</p>"}
      </details>`;

    conteneur.querySelector("#filtre-profil").addEventListener("change", e => { filtreProfil = e.target.value; Espace.rafraichir(); });
    conteneur.querySelector("#creer").addEventListener("click", () => formulaireCompte());
    conteneur.querySelectorAll("[data-modifier]").forEach(b => b.addEventListener("click", () => formulaireCompte(Magasin.trouver("utilisateurs", b.dataset.modifier))));
    conteneur.querySelectorAll("[data-basculer]").forEach(b => b.addEventListener("click", () => basculerActif(Number(b.dataset.basculer))));
  }
});

/** Un e-mail ou un identifiant déjà pris par un autre compte (E1). */
const dejaPris = (champ, valeur, idIgnore) => Magasin.lire("utilisateurs")
  .some(u => (u[champ] ?? "").toLowerCase() === valeur.trim().toLowerCase() && u.id !== idIgnore);

/** A1 : création d'un compte ; A2 : modification des informations et du profil. */
function formulaireCompte(compte = null) {
  const c = compte ?? {};
  const pressoirs = Magasin.lire("pressoirs");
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
        <input id="cpt-mdp" name="motDePasse" type="text" autocomplete="off"><div class="aide-champ">À transmettre à la personne ; elle pourra le changer.</div><div class="erreur-msg"></div></div>`}
    </div>`;
  const estPressoir = () => document.getElementById("cpt-profil").value === "ResponsablePressoir";
  const regles = {
    "cpt-prenom": [Regles.obligatoire()], "cpt-nom": [Regles.obligatoire()],
    "cpt-login": [Regles.obligatoire(), Regles.motif(/^[a-z0-9._-]{3,}$/, "3 caractères minimum : minuscules, chiffres, point, tiret."),
      v => (dejaPris("login", v, c.id) ? "Cet identifiant est déjà utilisé." : null)],
    "cpt-email": [Regles.obligatoire(), Regles.email(), v => (dejaPris("email", v, c.id) ? "Cet e-mail est déjà utilisé par un autre compte." : null)],   // E1
    "cpt-tel": [Regles.obligatoire(), Regles.motif(/^\d{8}$/, "Le numéro doit contenir 8 chiffres.")],
    "cpt-pressoir": [v => (estPressoir() && !v ? "Choisissez le pressoir de ce responsable." : null)]
  };
  if (!compte) regles["cpt-mdp"] = [Regles.obligatoire(), Regles.motDePasseFort()];

  ouvrirFormulaire(compte ? "Modifier le compte" : "Créer un compte", champs, regles, d => {
    const donnees = {
      prenom: d.prenom.trim(), nom: d.nom.trim(), login: d.login.trim(), email: d.email.trim(), telephone: d.telephone.trim(),
      profil: d.profil, pressoirId: d.profil === "ResponsablePressoir" ? Number(d.pressoirId) : undefined
    };
    if (compte) {
      if (compte.profil !== d.profil && estDernierAdmin(compte)) return "Impossible : c'est le dernier administrateur actif.";     // E2
      Magasin.modifier("utilisateurs", compte.id, donnees);
      journaliser(compte.profil !== d.profil ? `Changement de profil → ${PROFILS[d.profil].libelle}` : "Modification du compte", d.login);
      afficherToast("Compte modifié", `${echapper(donnees.prenom)} ${echapper(donnees.nom)}.`);
    } else {
      Magasin.ajouter("utilisateurs", { ...donnees, motDePasse: d.motDePasse, actif: true });
      journaliser(`Création du compte (${PROFILS[d.profil].libelle})`, d.login);
      afficherToast("Compte créé", `${echapper(donnees.login)} peut se connecter.`);
    }
    Espace.rafraichir();
  }, form => {
    const maj = () => { form.querySelector("#bloc-pressoir").hidden = !estPressoir(); };
    form.querySelector("#cpt-profil").addEventListener("change", maj);
    maj();
  });
}

async function basculerActif(id) {
  const u = Magasin.trouver("utilisateurs", id);
  if (u.actif && estDernierAdmin(u)) {                  // E2
    afficherToast("Opération refusée", "Le dernier administrateur actif ne peut pas être désactivé.", "erreur");
    return;
  }
  if (u.actif) {
    const ok = await demanderConfirmation("Désactiver ce compte ?",
      `${echapper(u.prenom)} ${echapper(u.nom)} ne pourra plus se connecter. Ses données sont conservées.`, "Désactiver");
    if (!ok) return;
  }
  Magasin.modifier("utilisateurs", id, { actif: !u.actif });
  journaliser(u.actif ? "Désactivation" : "Réactivation", u.login);
  afficherToast(u.actif ? "Compte désactivé" : "Compte réactivé", echapper(u.login));
  Espace.rafraichir();
}

/* =====================================================================
   Demandes d'inscription (fiche 2.4.1 côté administrateur)
   ===================================================================== */

/** Identifiant libre construit à partir du prénom et du nom : « y.hammami », « y.hammami2 »… */
function genererLogin(prenom, nom) {
  const base = `${prenom.trim()[0]}.${nom.trim()}`.toLowerCase()
    .normalize("NFD").replace(/[̀-ͯ]/g, "").replace(/[^a-z0-9.]/g, "");
  let login = base, n = 2;
  while (dejaPris("login", login)) login = `${base}${n++}`;
  return login;
}

/** Mot de passe provisoire : 8 caractères avec lettres et chiffres. */
function motDePasseProvisoire() {
  return `Olive${Math.floor(1000 + Math.random() * 9000)}`;
}

Espace.enregistrer("inscriptions", {
  titre: "Demandes d'inscription",
  aide: `<p>Les agriculteurs qui demandent un compte. <strong>Valider</strong> crée un compte Agriculteur avec un mot de passe provisoire
         et envoie un e-mail d'activation (simulé dans ce prototype). <strong>Refuser</strong> demande un motif.</p>`,
  afficher(conteneur) {
    const demandes = Magasin.lire("demandesInscription");
    const enAttente = demandes.filter(d => d.statut === "EN_ATTENTE");
    const traitees = demandes.filter(d => d.statut !== "EN_ATTENTE");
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
        `<li>${echapper(d.prenom)} ${echapper(d.nom)} — ${d.statut === "ACCEPTEE" ? `acceptée (identifiant ${echapper(d.login ?? "")})` : `refusée : ${echapper(d.motifRefus ?? "")}`}</li>`).join("")}</ul></details>` : ""}`;
    conteneur.querySelectorAll("[data-valider]").forEach(b => b.addEventListener("click", () => validerInscription(Number(b.dataset.valider))));
    conteneur.querySelectorAll("[data-refuser]").forEach(b => b.addEventListener("click", () => refuserInscription(Number(b.dataset.refuser))));
  }
});

function validerInscription(id) {
  const d = Magasin.trouver("demandesInscription", id);
  if (dejaPris("email", d.email)) {
    afficherToast("Validation impossible", `L'e-mail ${echapper(d.email)} est déjà utilisé par un compte.`, "erreur");
    return;
  }
  const login = genererLogin(d.prenom, d.nom);
  const motDePasse = motDePasseProvisoire();
  const compte = Magasin.ajouter("utilisateurs", {
    nom: d.nom, prenom: d.prenom, login, motDePasse, profil: "Agriculteur", email: d.email, telephone: d.telephone, actif: true
  });
  Magasin.modifier("demandesInscription", id, { statut: "ACCEPTEE", login, utilisateurId: compte.id, dateDecision: maintenant() });
  Magasin.notifier(compte.id, "Bienvenue sur OliveConnect ! Commencez par enregistrer vos vergers dans « Mes vergers ».");
  journaliser("Validation d'une inscription (Agriculteur)", login);
  Espace.rafraichir();
  // Pas d'envoi réel d'e-mail dans ce prototype (décision 8) : on affiche ce qui serait envoyé
  ouvrirFenetre("Compte créé", `
    <p>Le compte de <strong>${echapper(d.prenom)} ${echapper(d.nom)}</strong> est actif avec le profil Agriculteur.</p>
    <p>Identifiant : <strong>${echapper(login)}</strong><br>Mot de passe provisoire : <strong>${motDePasse}</strong></p>
    <p class="aide-champ">E-mail d'activation simulé, adressé à ${echapper(d.email)} (aucun envoi réel dans ce prototype).</p>`);
}

function refuserInscription(id) {
  const d = Magasin.trouver("demandesInscription", id);
  ouvrirFormulaire("Refuser la demande", `
    <p>Demande de ${echapper(d.prenom)} ${echapper(d.nom)}.</p>
    <div class="champ"><label for="ins-motif">Motif <span class="obligatoire">*</span></label>
      <textarea id="ins-motif" name="motif" rows="3"></textarea><div class="erreur-msg"></div></div>`,
  { "ins-motif": [Regles.obligatoire("Le motif est obligatoire.")] }, f => {
    Magasin.modifier("demandesInscription", id, { statut: "REFUSEE", motifRefus: f.motif.trim(), dateDecision: maintenant() });
    journaliser("Refus d'une inscription", `${d.prenom} ${d.nom}`);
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
  afficher(conteneur) {
    const pressoirs = Magasin.lire("pressoirs");
    const p = parametres();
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
          <div class="ligne-boutons" style="margin-bottom:.75rem">${listeVarietes().map(v =>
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

    conteneur.querySelector("#ajouter-pressoir").addEventListener("click", () => formulairePressoir());
    conteneur.querySelectorAll("[data-modifier-pressoir]").forEach(b => b.addEventListener("click", () => formulairePressoir(Magasin.trouver("pressoirs", b.dataset.modifierPressoir))));
    conteneur.querySelectorAll("[data-supprimer-pressoir]").forEach(b => b.addEventListener("click", () => supprimerPressoir(Number(b.dataset.supprimerPressoir))));

    // Variétés : enregistrées dans les paramètres
    const enregistrerVarietes = liste => {
      Magasin.modifier("parametres", 1, { varietes: liste });
      journaliser("Mise à jour des variétés", liste.join(", "));
      Espace.rafraichir();
    };
    conteneur.querySelectorAll("[data-retirer]").forEach(b => b.addEventListener("click", () =>
      enregistrerVarietes(listeVarietes().filter(v => v !== b.dataset.retirer))));
    brancherValidation(conteneur.querySelector("#form-variete"), {
      "nouvelle-variete": [Regles.obligatoire("Saisissez un nom de variété."),
        v => (listeVarietes().some(x => x.toLowerCase() === v.trim().toLowerCase()) ? "Cette variété existe déjà." : null)]
    }, d => { enregistrerVarietes([...listeVarietes(), d.variete.trim()]); afficherToast("Variété ajoutée", echapper(d.variete.trim())); });

    brancherValidation(conteneur.querySelector("#form-seuils"), {
      "seuil-pluie": [Regles.obligatoire(), Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")]
    }, d => {
      Magasin.modifier("parametres", 1, { maturiteMinimale: d.maturiteMinimale, pluieMaxMm: Number(d.pluieMaxMm) });
      journaliser("Mise à jour des seuils", `maturité ≥ ${NIVEAU_MAT[d.maturiteMinimale].libelle}, pluie ≤ ${d.pluieMaxMm} mm`);
      afficherToast("Seuils enregistrés", "Ils s'appliquent aux prochaines planifications.");
      Espace.rafraichir();
    });
  }
});

function formulairePressoir(p = null) {
  const x = p ?? {};
  ouvrirFormulaire(p ? "Modifier le pressoir" : "Ajouter un pressoir", `
    <div class="champ"><label for="pr-nom">Nom <span class="obligatoire">*</span></label><input id="pr-nom" name="nom" value="${echapper(x.nom ?? "")}"><div class="erreur-msg"></div></div>
    <div class="champ"><label for="pr-loc">Localisation <span class="obligatoire">*</span></label><input id="pr-loc" name="localisation" value="${echapper(x.localisation ?? "")}"><div class="erreur-msg"></div></div>
    <div class="champ"><label for="pr-cap">Capacité disponible (kg) <span class="obligatoire">*</span></label><input id="pr-cap" name="capacite" type="number" min="0" step="1" value="${x.capaciteDisponibleKg ?? ""}"><div class="erreur-msg"></div></div>`,
  {
    "pr-nom": [Regles.obligatoire(), v => (Magasin.lire("pressoirs").some(o => o.nom.toLowerCase() === v.trim().toLowerCase() && o.id !== x.id) ? "Ce nom est déjà utilisé." : null)],
    "pr-loc": [Regles.obligatoire()],
    "pr-cap": [Regles.obligatoire(), Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")]
  }, d => {
    const donnees = { nom: d.nom.trim(), localisation: d.localisation.trim(), capaciteDisponibleKg: Number(d.capacite) };
    if (p) Magasin.modifier("pressoirs", p.id, donnees); else Magasin.ajouter("pressoirs", donnees);
    journaliser(p ? "Modification d'un pressoir" : "Ajout d'un pressoir", donnees.nom);
    afficherToast(p ? "Pressoir modifié" : "Pressoir ajouté", echapper(donnees.nom));
    Espace.rafraichir();
  });
}

async function supprimerPressoir(id) {
  const p = Magasin.trouver("pressoirs", id);
  const tournees = Magasin.lire("tournees").filter(t => t.pressoirId === id && ["PLANIFIEE", "EN_COURS"].includes(t.statut));
  const responsables = Magasin.lire("utilisateurs").filter(u => u.pressoirId === id && u.actif);
  if (tournees.length || responsables.length) {
    afficherToast("Suppression refusée", `${echapper(p.nom)} est utilisé par ${tournees.length} tournée(s) active(s) et ${responsables.length} responsable(s) actif(s).`, "erreur");
    return;
  }
  if (!(await demanderConfirmation("Supprimer ce pressoir ?", `<strong>${echapper(p.nom)}</strong> sera retiré du référentiel.`, "Supprimer"))) return;
  Magasin.supprimer("pressoirs", id);
  journaliser("Suppression d'un pressoir", p.nom);
  afficherToast("Pressoir supprimé", echapper(p.nom));
  Espace.rafraichir();
}
