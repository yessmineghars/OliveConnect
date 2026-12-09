/* =====================================================================
   OliveConnect — Espace Responsable logistique
   Cas 2.4.14 « Gérer les ressources » : trois rubriques (points d'extension)
   ouvriers (FormulaireOuvrier), matériels, calendrier de disponibilité,
   + approvisionnements (filets, vibreurs = classe Materiel avec une quantité).
   Hiérarchie : Ressource (abstraite) → Ouvrier ; Materiel → Tracteur, Benne.
   Étape 5 : API /api/ouvriers, /api/materiels, /api/ressources (GestionnaireOuvriers,
   GestionnaireMateriels, GestionnaireAffectations). Le cycle de vie du matériel
   (fig. 3.15 : panne → maintenance → réparé ou hors service) est appliqué par le serveur.
   ===================================================================== */

const SEUIL_STOCK = 5;            // même seuil que GestionnaireMateriels.SEUIL_STOCK

/** Ressources, affectations et indisponibilités en UNE requête (GET /api/ressources/calendrier). */
const lireCalendrier = () => Api.lire("/api/ressources/calendrier");

/** Prochaine indisponibilité déclarée (aujourd'hui ou plus tard). */
function prochaineIndispo(cal, ressourceId) {
  return cal.indisponibilites.filter(d => d.ressourceId === ressourceId && d.dateFin >= aujourdhui())
    .sort((a, b) => a.dateDebut.localeCompare(b.dateDebut))[0];
}

/** ?confirmer=true est ajouté quand l'utilisateur a accepté l'avertissement E2 (ressource affectée à des tournées). */
const avecParametre = (chemin, confirmer) => `${chemin}${chemin.includes("?") ? "&" : "?"}confirmer=${confirmer}`;

Espace.enregistrer("accueil", {
  async resume(zone) {
    const r = (await lireCalendrier()).ressources;
    const compter = (type, statut) => r.filter(x => x.type === type && (!statut || x.statut === statut)).length;
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${compter("Ouvrier", "DISPONIBLE")} / ${compter("Ouvrier")}</div><div class="libelle">Ouvriers disponibles</div></div>
      <div class="tuile"><div class="valeur">${compter("Tracteur", "DISPONIBLE")} / ${compter("Tracteur")}</div><div class="libelle">Tracteurs disponibles</div></div>
      <div class="tuile"><div class="valeur">${compter("Benne", "DISPONIBLE")} / ${compter("Benne")}</div><div class="libelle">Bennes disponibles</div></div>
      <div class="tuile"><div class="valeur">${r.filter(x => ["EN_MAINTENANCE", "HORS_SERVICE", "INDISPONIBLE"].includes(x.statut)).length}</div><div class="libelle">Indisponibles / en maintenance</div></div>
    </div>`;
  }
});

/* =====================================================================
   Tableau générique d'une famille de ressources
   ===================================================================== */
function tableauRessources(cal, liste, colonnes) {
  if (liste.length === 0) return blocVide("package", "Aucune ressource enregistrée.");
  return `<div class="tableau-conteneur"><table class="tableau">
    <thead><tr>${colonnes.map(c => `<th>${c[0]}</th>`).join("")}<th>Statut</th><th>Prochaine indisponibilité</th><th>Actions</th></tr></thead>
    <tbody>${liste.map(r => {
      const indispo = prochaineIndispo(cal, r.id);
      const materiel = r.type !== "Ouvrier";
      return `<tr>${colonnes.map(c => `<td>${c[1](r)}</td>`).join("")}
        <td>${badgeStatut(STATUT_RESSOURCE, r.statut)}</td>
        <td>${indispo ? `${formaterDate(indispo.dateDebut)} → ${formaterDate(indispo.dateFin)}<br><span class="aide-champ">${echapper(indispo.motif)}</span>` : "—"}</td>
        <td><div class="actions">
          <button class="btn btn-contour btn-petit" data-consulter="${r.id}" aria-label="Consulter ${echapper(r.nom)}"><i data-lucide="eye"></i></button>
          <button class="btn btn-contour btn-petit" data-modifier="${r.id}" aria-label="Modifier ${echapper(r.nom)}"><i data-lucide="pencil"></i></button>
          <button class="btn btn-contour btn-petit" data-indispo="${r.id}" aria-label="Déclarer une indisponibilité"><i data-lucide="calendar-x"></i></button>
          ${materiel && ["DISPONIBLE", "AFFECTE"].includes(r.statut) ? `<button class="btn btn-contour btn-petit" data-panne="${r.id}">Panne</button>` : ""}
          ${materiel && r.statut === "EN_MAINTENANCE" ? `<button class="btn btn-contour btn-petit" data-reparee="${r.id}">Réparé</button>
            <button class="btn btn-contour btn-petit" data-irreparable="${r.id}">Irréparable</button>` : ""}
          ${!materiel || r.statut === "HORS_SERVICE" ? `<button class="btn btn-contour btn-petit" data-supprimer="${r.id}" aria-label="Supprimer ${echapper(r.nom)}"><i data-lucide="trash-2"></i></button>` : ""}
        </div></td></tr>`;
    }).join("")}</tbody></table></div>`;
}

function brancherActions(conteneur, cal) {
  const r = (b, cle) => cal.ressources.find(x => x.id === Number(b.dataset[cle]));
  const brancher = (cle, action) => conteneur.querySelectorAll(`[data-${cle}]`).forEach(b => b.addEventListener("click", () => action(r(b, cle))));
  brancher("consulter", consulterRessource);
  brancher("modifier", x => formulaireRessource(x.type, cal, x));
  brancher("indispo", declarerIndisponibilite);
  brancher("supprimer", supprimerRessource);
  brancher("panne", signalerPanne);
  brancher("reparee", x => changerEtatMateriel(x, "fin-maintenance", "Fin de maintenance", "est de nouveau disponible."));
  brancher("irreparable", x => changerEtatMateriel(x, "irreparable", "Matériel hors service", "est hors service : il peut maintenant être supprimé."));
}

/* ---------- Ouvriers ---------- */
Espace.enregistrer("ouvriers", {
  titre: "Ouvriers",
  aide: `<p>Les ouvriers saisonniers : nom, compétences, contact et disponibilités.</p>
         <p>L'icône calendrier barré déclare une absence. Si l'ouvrier est déjà affecté à une tournée planifiée,
         un avertissement liste les tournées concernées.</p>`,
  async afficher(conteneur) {
    const cal = await lireCalendrier();
    const ouvriers = cal.ressources.filter(r => r.type === "Ouvrier");
    conteneur.innerHTML = `
      <div class="entete-vue"><p>${ouvriers.length} ouvrier(s)</p>
        <button class="btn btn-principal" id="ajouter"><i data-lucide="plus"></i>Ajouter un ouvrier</button></div>
      ${tableauRessources(cal, ouvriers, [
        ["Nom", r => `<strong>${echapper(r.nom)}</strong>`], ["Compétences", r => echapper(r.fonction ?? "")], ["Téléphone", r => echapper(r.telephone ?? "")]])}`;
    conteneur.querySelector("#ajouter").addEventListener("click", () => formulaireRessource("Ouvrier", cal));
    brancherActions(conteneur, cal);
  }
});

/* ---------- Matériels : tracteurs et bennes ---------- */
let ongletMateriel = "Tracteur";

Espace.enregistrer("materiels", {
  titre: "Matériels",
  aide: `<p>Tracteurs et bennes : identifiant (unique), état et capacité des bennes.</p>
         <p>Cycle de vie : <strong>Panne</strong> → « En maintenance » ; puis <strong>Réparé</strong> (de nouveau disponible)
         ou <strong>Irréparable</strong> (« Hors service »). Seul un matériel hors service peut être supprimé.
         Un matériel en maintenance ou hors service ne peut pas être affecté à une tournée.</p>`,
  async afficher(conteneur) {
    const cal = await lireCalendrier();
    const deType = type => cal.ressources.filter(r => r.type === type);
    const tracteurs = ongletMateriel === "Tracteur";
    conteneur.innerHTML = `
      <div class="entete-vue">
        <div class="onglets" role="tablist" style="margin:0">
          <button role="tab" data-onglet="Tracteur" aria-selected="${tracteurs}">Tracteurs (${deType("Tracteur").length})</button>
          <button role="tab" data-onglet="Benne" aria-selected="${!tracteurs}">Bennes (${deType("Benne").length})</button>
        </div>
        <button class="btn btn-principal" id="ajouter"><i data-lucide="plus"></i>Ajouter ${tracteurs ? "un tracteur" : "une benne"}</button>
      </div>
      ${tableauRessources(cal, deType(ongletMateriel), tracteurs
        ? [["Nom", r => `<strong>${echapper(r.nom)}</strong>`], ["Identifiant", r => r.reference], ["Modèle", r => echapper(r.modele ?? "")]]
        : [["Nom", r => `<strong>${echapper(r.nom)}</strong>`], ["Identifiant", r => r.reference], ["Capacité", r => kg(r.capaciteKg)]])}`;
    conteneur.querySelectorAll("[data-onglet]").forEach(b => b.addEventListener("click", () => { ongletMateriel = b.dataset.onglet; Espace.rafraichir(); }));
    conteneur.querySelector("#ajouter").addEventListener("click", () => formulaireRessource(ongletMateriel, cal));
    brancherActions(conteneur, cal);
  }
});

/* ---------- Formulaire commun (ajout / modification) ---------- */
function formulaireRessource(type, cal, r = null) {
  const x = r ?? {};
  const champ = (id, libelle, nom, attributs = "", obligatoire = true) =>
    `<div class="champ"><label for="${id}">${libelle}${obligatoire ? ' <span class="obligatoire">*</span>' : ""}</label>
      <input id="${id}" name="${nom}" value="${echapper(String(x[nom] ?? ""))}" ${attributs}><div class="erreur-msg"></div></div>`;
  let champs = champ("res-nom", "Nom", "nom");
  const regles = { "res-nom": [Regles.obligatoire(), Regles.longueurMin(2)] };

  if (type === "Ouvrier") {
    champs += champ("res-fonction", "Compétences", "fonction", 'placeholder="Ex. cueilleur, conducteur"')
            + champ("res-tel", "Téléphone", "telephone", 'inputmode="tel" placeholder="8 chiffres"');
    regles["res-fonction"] = [Regles.obligatoire()];
    regles["res-tel"] = [Regles.obligatoire(), Regles.motif(/^\d{8}$/, "Le numéro doit contenir 8 chiffres.")];
  } else {
    // E1 : identifiant de matériel unique (contrôlé aussi par le serveur)
    const identifiantLibre = val => cal.ressources.some(o => o.type !== "Ouvrier" && o.reference === Number(val) && o.id !== x.id)
      ? "Cet identifiant est déjà utilisé par un autre matériel." : null;
    champs += champ("res-ref", "Identifiant", "reference", 'type="number" min="1" step="1"');
    regles["res-ref"] = [Regles.obligatoire(), Regles.motif(/^[1-9]\d*$/, "Nombre entier positif."), identifiantLibre];
    if (type === "Tracteur") { champs += champ("res-modele", "Modèle", "modele", "", false); }
    if (type === "Benne") {
      champs += champ("res-cap", "Capacité (kg)", "capaciteKg", 'type="number" min="1" step="1"');
      regles["res-cap"] = [Regles.obligatoire(), nombrePositif("La capacité doit être supérieure à 0.")];      // E1 : capacité nulle
    }
    if (type === "Materiel") {
      champs += `<div class="champ"><label for="res-typemat">Type <span class="obligatoire">*</span></label>
          <select id="res-typemat" name="typeMateriel">${options([["Filet", "Filet"], ["Vibreur", "Vibreur"], ["Autre", "Autre"]], x.typeMateriel)}</select><div class="erreur-msg"></div></div>`
        + champ("res-qte", "Quantité en stock", "quantite", 'type="number" min="0" step="1"');
      regles["res-qte"] = [Regles.obligatoire(), Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")];
    }
  }
  const libelles = { Ouvrier: "un ouvrier", Tracteur: "un tracteur", Benne: "une benne", Materiel: "un matériel" };

  ouvrirFormulaire(r ? `Modifier ${echapper(r.nom)}` : `Ajouter ${libelles[type]}`, `<div class="grille-form">${champs}</div>`, regles, async d => {
    const chemin = type === "Ouvrier" ? "/api/ouvriers" : "/api/materiels";
    const corps = type === "Ouvrier"
      ? { nom: d.nom.trim(), fonction: d.fonction.trim(), telephone: d.telephone.trim() }
      : { type, nom: d.nom.trim(), reference: Number(d.reference), modele: d.modele?.trim() ?? null,
          capaciteKg: type === "Benne" ? Number(d.capaciteKg) : null,
          typeMateriel: type === "Materiel" ? d.typeMateriel : null, quantite: type === "Materiel" ? Number(d.quantite) : null };
    try {
      if (r) await Api.modifier(`${chemin}/${r.id}`, corps); else await Api.envoyer(chemin, corps);
    } catch (e) { return e.message; }
    afficherToast(r ? "Ressource modifiée" : "Ressource ajoutée",
      r ? `${echapper(corps.nom)} a été mis à jour.` : `${echapper(corps.nom)} est disponible pour les tournées.`);
    Espace.rafraichir();
  });
}

/** Consultation : affectations et indisponibilités (GET /api/ressources/{id}) ; une indisponibilité peut être levée. */
async function consulterRessource(r) {
  const d = await Api.lire(`/api/ressources/${r.id}`);
  const fenetre = ouvrirFenetre(echapper(r.nom), `
    <p>${echapper(r.type)} ${badgeStatut(STATUT_RESSOURCE, d.ressource.statut)}${d.ressource.dateMiseAJour ? ` · modifié le ${formaterDate(d.ressource.dateMiseAJour)}` : ""}</p>
    <h3 style="font-size:1rem">Affectations</h3>
    ${d.affectations.length ? `<ul>${d.affectations.map(a => `<li>${formaterDate(a.dateDebut)} — tournée n°${a.tourneeId} ${badgeStatut(STATUT_AFFECTATION, a.statut)}</li>`).join("")}</ul>` : "<p>Aucune.</p>"}
    <h3 style="font-size:1rem">Indisponibilités</h3>
    ${d.indisponibilites.length ? `<ul>${d.indisponibilites.map(p => `<li>${formaterDate(p.dateDebut)} → ${formaterDate(p.dateFin)} : ${echapper(p.motif)}
      <button class="btn btn-contour btn-petit" data-lever="${p.id}">Lever</button></li>`).join("")}</ul>` : "<p>Aucune.</p>"}`);
  fenetre.querySelectorAll("[data-lever]").forEach(b => b.addEventListener("click", async () => {
    fenetre.close();
    // DELETE répond « 204 No Content » (corps vide) : on renvoie true pour dire « réussi »
    if (await tenter(() => Api.supprimer(`/api/indisponibilites/${b.dataset.lever}`).then(() => true))) {
      afficherToast("Indisponibilité levée", `${echapper(r.nom)} est de nouveau planifiable sur cette période.`);
    }
    Espace.rafraichir();
  }));
}

/** A2 : déclarer une indisponibilité temporaire (panne prévue, absence). */
function declarerIndisponibilite(r) {
  ouvrirFormulaire(`Indisponibilité — ${echapper(r.nom)}`, `
    <div class="grille-form">
      <div class="champ"><label for="ind-debut">Du <span class="obligatoire">*</span></label><input id="ind-debut" name="dateDebut" type="date" min="${aujourdhui()}" value="${aujourdhui()}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="ind-fin">Au <span class="obligatoire">*</span></label><input id="ind-fin" name="dateFin" type="date" min="${aujourdhui()}"><div class="erreur-msg"></div></div>
    </div>
    <div class="champ"><label for="ind-motif">Motif <span class="obligatoire">*</span></label><input id="ind-motif" name="motif" placeholder="Ex. panne, absence, maladie"><div class="erreur-msg"></div></div>`,
  {
    "ind-debut": [Regles.obligatoire(), pasDansLePasse("La date de début ne peut pas être passée.")],
    "ind-fin": [Regles.obligatoire(), v => (v < document.getElementById("ind-debut").value ? "La fin doit être après le début." : null)],
    "ind-motif": [Regles.obligatoire()]
  }, async d => {
    // E2 : si l'ouvrier est affecté sur la période, le serveur demande une confirmation (409 CONFIRMATION_REQUISE)
    let ok;
    try {
      ok = await Api.avecConfirmation(confirmer => Api.envoyer(avecParametre(`/api/ressources/${r.id}/indisponibilites`, confirmer),
        { dateDebut: d.dateDebut, dateFin: d.dateFin, motif: d.motif.trim() }), "Ressource affectée à des tournées");
    } catch (e) { return e.message; }
    if (!ok) return "Opération annulée.";
    afficherToast("Indisponibilité enregistrée", `${echapper(r.nom)} : du ${formaterDate(d.dateDebut)} au ${formaterDate(d.dateFin)}.`);
    Espace.rafraichir();
  });
}

/** Cycle de vie du matériel (fig. 3.15) : panne → « En maintenance » (avec avertissement E2 s'il est affecté). */
async function signalerPanne(r) {
  const ok = await tenter(() => Api.avecConfirmation(
    confirmer => Api.envoyer(avecParametre(`/api/materiels/${r.id}/panne`, confirmer)), "Matériel affecté à des tournées"));
  if (ok) afficherToast("Panne enregistrée", `${echapper(r.nom)} est en maintenance.`);
  Espace.rafraichir();
}

async function changerEtatMateriel(r, action, titre, texte) {
  if (await tenter(() => Api.envoyer(`/api/materiels/${r.id}/${action}`))) afficherToast(titre, `${echapper(r.nom)} ${texte}`);
  Espace.rafraichir();
}

async function supprimerRessource(r) {
  const ok = await demanderConfirmation("Supprimer cette ressource ?", `<strong>${echapper(r.nom)}</strong> sera retiré du référentiel.`, "Supprimer");
  if (!ok) return;
  // Ouvrier affecté → avertissement E2 du serveur ; matériel → seulement s'il est « Hors service » (règle du serveur)
  const resultat = await tenter(() => r.type === "Ouvrier"
    ? Api.avecConfirmation(confirmer => Api.supprimer(avecParametre(`/api/ouvriers/${r.id}`, confirmer)).then(() => true),
      "Ouvrier affecté à des tournées")
    : Api.supprimer(`/api/materiels/${r.id}`).then(() => true), "Suppression refusée");
  if (resultat) afficherToast("Ressource supprimée", `${echapper(r.nom)} a été supprimé.`);
  Espace.rafraichir();
}

/* =====================================================================
   Approvisionnements : filets, vibreurs… (Materiel avec quantité)
   ===================================================================== */
Espace.enregistrer("approvisionnements", {
  titre: "Approvisionnements",
  aide: `<p>Le petit matériel distribué aux équipes (filets, vibreurs…). Utilisez « Entrée / sortie » pour mettre à jour le stock.
         Un stock inférieur à ${SEUIL_STOCK} est signalé.</p>`,
  async afficher(conteneur) {
    const [liste, cal] = await Promise.all([Api.lire("/api/materiels/approvisionnements"), lireCalendrier()]);
    conteneur.innerHTML = `
      <div class="entete-vue"><p>${liste.length} article(s)</p>
        <button class="btn btn-principal" id="ajouter"><i data-lucide="plus"></i>Ajouter un article</button></div>
      ${liste.length === 0 ? blocVide("package", "Aucun article.") : `<div class="tableau-conteneur"><table class="tableau">
        <thead><tr><th>Article</th><th>Type</th><th>Identifiant</th><th>Stock</th><th>Actions</th></tr></thead>
        <tbody>${liste.map(m => `<tr>
          <td><strong>${echapper(m.nom)}</strong></td><td>${echapper(m.typeMateriel)}</td><td>${m.reference}</td>
          <td>${m.quantite} ${m.quantite < SEUIL_STOCK ? '<span class="badge badge-ambre">Stock faible</span>' : ""}</td>
          <td><div class="actions">
            <button class="btn btn-secondaire btn-petit" data-stock="${m.id}">Entrée / sortie</button>
            <button class="btn btn-contour btn-petit" data-modifier="${m.id}" aria-label="Modifier"><i data-lucide="pencil"></i></button>
          </div></td></tr>`).join("")}</tbody></table></div>`}`;
    const article = b => liste.find(m => m.id === Number(Object.values(b.dataset)[0]));
    conteneur.querySelector("#ajouter").addEventListener("click", () => formulaireRessource("Materiel", cal));
    conteneur.querySelectorAll("[data-modifier]").forEach(b => b.addEventListener("click", () => formulaireRessource("Materiel", cal, article(b))));
    conteneur.querySelectorAll("[data-stock]").forEach(b => b.addEventListener("click", () => mouvementStock(article(b))));
  }
});

function mouvementStock(m) {
  ouvrirFormulaire(`Stock — ${echapper(m.nom)}`, `
    <p>Stock actuel : <strong>${m.quantite}</strong></p>
    <div class="champ"><label for="mv-qte">Mouvement <span class="obligatoire">*</span></label>
      <input id="mv-qte" name="mouvement" type="number" step="1" placeholder="+10 pour une entrée, -3 pour une sortie">
      <div class="aide-champ">Nombre positif = entrée en stock, négatif = sortie.</div><div class="erreur-msg"></div></div>`,
  { "mv-qte": [Regles.obligatoire(), Regles.motif(/^[+-]?[1-9]\d*$/, "Nombre entier non nul."),
      v => (m.quantite + Number(v) < 0 ? `Sortie impossible : il n'y a que ${m.quantite} en stock.` : null)] },
  async d => {
    let maj;
    try {
      maj = await Api.envoyer(`/api/materiels/${m.id}/stock`, { variation: Number(d.mouvement) });
    } catch (e) { return e.message; }
    afficherToast("Stock mis à jour", `${echapper(m.nom)} : ${maj.quantite} en stock.`);
    Espace.rafraichir();
  });
}

/* =====================================================================
   A1 : calendrier de disponibilité, par ressource et par jour
   ===================================================================== */
let filtreCalendrier = "";

Espace.enregistrer("calendrier", {
  titre: "Calendrier des ressources",
  aide: "<p>Les 14 prochains jours : pour chaque ressource, la tournée à laquelle elle est affectée (n°) ou son indisponibilité. Une case vide = libre.</p>",
  async afficher(conteneur) {
    const cal = await lireCalendrier();
    const jours = Array.from({ length: 14 }, (_, i) => {
      const d = new Date(`${aujourdhui()}T12:00`); d.setDate(d.getDate() + i); return d.toISOString().slice(0, 10);
    });
    const ressources = cal.ressources.filter(r => r.type !== "Materiel" && (!filtreCalendrier || r.type === filtreCalendrier));
    const affectations = cal.affectations.filter(a => ["PLANIFIEE", "EN_COURS", "TERMINEE"].includes(a.statut));
    const cellule = (r, jour) => {
      if (["EN_MAINTENANCE", "HORS_SERVICE"].includes(r.statut) && jour === aujourdhui())
        return `<td style="background:#FBEFD5" title="${STATUT_RESSOURCE[r.statut].libelle}">Maint.</td>`;
      const ind = cal.indisponibilites.find(d => d.ressourceId === r.id && d.dateDebut <= jour && jour <= d.dateFin);
      if (ind) return `<td style="background:#FBEFD5" title="${echapper(ind.motif)}">Indispo</td>`;
      const aff = affectations.find(a => a.ressourceId === r.id && a.dateDebut <= jour && jour <= a.dateFin);
      if (aff) return `<td style="background:#EFE6F2" title="Tournée n°${aff.tourneeId}">T${aff.tourneeId}</td>`;
      return "<td></td>";
    };
    conteneur.innerHTML = `
      <div class="entete-vue">
        <div class="champ" style="margin:0;min-width:200px"><label for="filtre-type">Type de ressource</label>
          <select id="filtre-type">${options([["", "Toutes"], ["Ouvrier", "Ouvriers"], ["Tracteur", "Tracteurs"], ["Benne", "Bennes"]], filtreCalendrier)}</select></div>
        <p><span class="badge badge-violet">T3</span> affecté à la tournée n°3 · <span class="badge badge-ambre">Indispo</span> indisponible · case vide = libre</p>
      </div>
      <div class="tableau-conteneur"><table class="tableau" style="font-size:.8rem;text-align:center">
        <caption class="visuellement-cache">Calendrier de disponibilité des ressources</caption>
        <thead><tr><th>Ressource</th>${jours.map(j => `<th style="text-align:center">${j.slice(8, 10)}/${j.slice(5, 7)}</th>`).join("")}</tr></thead>
        <tbody>${ressources.map(r => `<tr><td style="text-align:left;white-space:nowrap"><strong>${echapper(r.nom)}</strong></td>${jours.map(j => cellule(r, j)).join("")}</tr>`).join("")}</tbody>
      </table></div>`;
    conteneur.querySelector("#filtre-type").addEventListener("change", e => { filtreCalendrier = e.target.value; Espace.rafraichir(); });
  }
});
