/* =====================================================================
   OliveConnect — Espace Responsable logistique
   Cas 2.4.14 « Gérer les ressources » : trois rubriques (points d'extension)
   ouvriers (FormulaireOuvrier), matériels, calendrier de disponibilité,
   + approvisionnements (filets, vibreurs = classe Materiel avec une quantité).
   Hiérarchie : Ressource (abstraite) → Ouvrier ; Materiel → Tracteur, Benne.
   ===================================================================== */

const ressourcesDeType = type => Magasin.lire("ressources").filter(r => r.type === type);

/** Prochaine indisponibilité déclarée (aujourd'hui ou plus tard). */
function prochaineIndispo(ressourceId) {
  return Magasin.lire("disponibilites").filter(d => d.ressourceId === ressourceId && d.dateFin >= aujourdhui())
    .sort((a, b) => a.dateDebut.localeCompare(b.dateDebut))[0];
}

/**
 * E2 : tournées planifiées touchées si la ressource disparaît (ou devient indisponible sur une période).
 * Renvoie la liste des affectations concernées.
 */
function affectationsTouchees(ressourceId, debut = aujourdhui(), fin = "9999-12-31") {
  return Magasin.lire("affectations").filter(a => a.ressourceId === ressourceId && STATUTS_AFFECTATION_ACTIFS.includes(a.statut)
    && a.dateDebut <= fin && a.dateFin >= debut);
}

/** Avertit, puis (si confirmé) retire la ressource des tournées et prévient le responsable de collecte. */
async function confirmerImpact(ressource, affectations, action) {
  if (affectations.length === 0) return true;
  if (affectations.some(a => a.statut === "EN_COURS")) {
    afficherToast("Opération refusée", `${echapper(ressource.nom)} est utilisé par une tournée en cours.`, "erreur");
    return false;
  }
  const tournees = [...new Set(affectations.map(a => a.tourneeId))];
  const ok = await demanderConfirmation("Ressource affectée à des tournées",
    `${echapper(ressource.nom)} est affecté à : ${tournees.map(id => `tournée n°${id} (${formaterDate(Magasin.trouver("tournees", id).date)})`).join(", ")}.
     Si vous confirmez « ${action} », la ressource sera retirée de ces tournées et le responsable de collecte devra les réaffecter.`, "Confirmer");
  if (!ok) return false;
  affectations.forEach(a => Magasin.modifier("affectations", a.id, { statut: "ANNULEE" }));
  tournees.forEach(id => notifierProfil("ResponsableCollecte",
    `${ressource.nom} n'est plus disponible pour la tournée n°${id} : merci de réaffecter une ressource.`));
  return true;
}

Espace.enregistrer("accueil", {
  resume(zone) {
    const r = Magasin.lire("ressources");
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
function tableauRessources(liste, colonnes) {
  if (liste.length === 0) return blocVide("package", "Aucune ressource enregistrée.");
  return `<div class="tableau-conteneur"><table class="tableau">
    <thead><tr>${colonnes.map(c => `<th>${c[0]}</th>`).join("")}<th>Statut</th><th>Prochaine indisponibilité</th><th>Actions</th></tr></thead>
    <tbody>${liste.map(r => {
      const indispo = prochaineIndispo(r.id);
      return `<tr>${colonnes.map(c => `<td>${c[1](r)}</td>`).join("")}
        <td>${badgeStatut(STATUT_RESSOURCE, r.statut)}</td>
        <td>${indispo ? `${formaterDate(indispo.dateDebut)} → ${formaterDate(indispo.dateFin)}<br><span class="aide-champ">${echapper(indispo.motif)}</span>` : "—"}</td>
        <td><div class="actions">
          <button class="btn btn-contour btn-petit" data-consulter="${r.id}" aria-label="Consulter ${echapper(r.nom)}"><i data-lucide="eye"></i></button>
          <button class="btn btn-contour btn-petit" data-modifier="${r.id}" aria-label="Modifier ${echapper(r.nom)}"><i data-lucide="pencil"></i></button>
          <button class="btn btn-contour btn-petit" data-indispo="${r.id}" aria-label="Déclarer une indisponibilité"><i data-lucide="calendar-x"></i></button>
          <button class="btn btn-contour btn-petit" data-supprimer="${r.id}" aria-label="Supprimer ${echapper(r.nom)}"><i data-lucide="trash-2"></i></button>
        </div></td></tr>`;
    }).join("")}</tbody></table></div>`;
}

function brancherActions(conteneur) {
  const r = b => Magasin.trouver("ressources", b.dataset[Object.keys(b.dataset)[0]]);
  conteneur.querySelectorAll("[data-consulter]").forEach(b => b.addEventListener("click", () => consulterRessource(r(b))));
  conteneur.querySelectorAll("[data-modifier]").forEach(b => b.addEventListener("click", () => formulaireRessource(r(b).type, r(b))));
  conteneur.querySelectorAll("[data-indispo]").forEach(b => b.addEventListener("click", () => declarerIndisponibilite(r(b))));
  conteneur.querySelectorAll("[data-supprimer]").forEach(b => b.addEventListener("click", () => supprimerRessource(r(b))));
}

/* ---------- Ouvriers ---------- */
Espace.enregistrer("ouvriers", {
  titre: "Ouvriers",
  aide: `<p>Les ouvriers saisonniers : nom, compétences, contact et disponibilités.</p>
         <p>L'icône calendrier barré déclare une absence. Si l'ouvrier est déjà affecté à une tournée planifiée,
         un avertissement liste les tournées concernées.</p>`,
  afficher(conteneur) {
    conteneur.innerHTML = `
      <div class="entete-vue"><p>${ressourcesDeType("Ouvrier").length} ouvrier(s)</p>
        <button class="btn btn-principal" id="ajouter"><i data-lucide="plus"></i>Ajouter un ouvrier</button></div>
      ${tableauRessources(ressourcesDeType("Ouvrier"), [
        ["Nom", r => `<strong>${echapper(r.nom)}</strong>`], ["Compétences", r => echapper(r.fonction ?? "")], ["Téléphone", r => echapper(r.telephone ?? "")]])}`;
    conteneur.querySelector("#ajouter").addEventListener("click", () => formulaireRessource("Ouvrier"));
    brancherActions(conteneur);
  }
});

/* ---------- Matériels : tracteurs et bennes ---------- */
let ongletMateriel = "Tracteur";

Espace.enregistrer("materiels", {
  titre: "Matériels",
  aide: `<p>Tracteurs et bennes : identifiant (unique), état et capacité des bennes.</p>
         <p>Un matériel « En maintenance » ou « Hors service » ne peut pas être affecté à une tournée.</p>`,
  afficher(conteneur) {
    const tracteurs = ongletMateriel === "Tracteur";
    conteneur.innerHTML = `
      <div class="entete-vue">
        <div class="onglets" role="tablist" style="margin:0">
          <button role="tab" data-onglet="Tracteur" aria-selected="${tracteurs}">Tracteurs (${ressourcesDeType("Tracteur").length})</button>
          <button role="tab" data-onglet="Benne" aria-selected="${!tracteurs}">Bennes (${ressourcesDeType("Benne").length})</button>
        </div>
        <button class="btn btn-principal" id="ajouter"><i data-lucide="plus"></i>Ajouter ${tracteurs ? "un tracteur" : "une benne"}</button>
      </div>
      ${tableauRessources(ressourcesDeType(ongletMateriel), tracteurs
        ? [["Nom", r => `<strong>${echapper(r.nom)}</strong>`], ["Identifiant", r => r.reference], ["Modèle", r => echapper(r.modele ?? "")]]
        : [["Nom", r => `<strong>${echapper(r.nom)}</strong>`], ["Identifiant", r => r.reference], ["Capacité", r => kg(r.capaciteKg)]])}`;
    conteneur.querySelectorAll("[data-onglet]").forEach(b => b.addEventListener("click", () => { ongletMateriel = b.dataset.onglet; Espace.rafraichir(); }));
    conteneur.querySelector("#ajouter").addEventListener("click", () => formulaireRessource(ongletMateriel));
    brancherActions(conteneur);
  }
});

/* ---------- Formulaire commun (ajout / modification) ---------- */
function formulaireRessource(type, r = null) {
  const x = r ?? {};
  const champ = (id, libelle, nom, attributs = "", obligatoire = true) =>
    `<div class="champ"><label for="${id}">${libelle}${obligatoire ? ' <span class="obligatoire">*</span>' : ""}</label>
      <input id="${id}" name="${nom}" value="${echapper(String(x[nom] ?? ""))}" ${attributs}><div class="erreur-msg"></div></div>`;
  const etats = [["DISPONIBLE", "Disponible"], ["EN_MAINTENANCE", "En maintenance"], ["HORS_SERVICE", "Hors service"]];
  let champs = champ("res-nom", "Nom", "nom");
  const regles = { "res-nom": [Regles.obligatoire(), Regles.longueurMin(2)] };

  if (type === "Ouvrier") {
    champs += champ("res-fonction", "Compétences", "fonction", 'placeholder="Ex. cueilleur, conducteur"')
            + champ("res-tel", "Téléphone", "telephone", 'inputmode="tel" placeholder="8 chiffres"');
    regles["res-fonction"] = [Regles.obligatoire()];
    regles["res-tel"] = [Regles.obligatoire(), Regles.motif(/^\d{8}$/, "Le numéro doit contenir 8 chiffres.")];
  } else {
    // E1 : identifiant de matériel unique
    const identifiantLibre = val => Magasin.lire("ressources").some(o => o.type !== "Ouvrier" && o.reference === Number(val) && o.id !== x.id)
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
    if (type !== "Materiel" && x.statut !== "AFFECTE") {
      champs += `<div class="champ"><label for="res-etat">État</label>
        <select id="res-etat" name="statut">${options(etats, x.statut ?? "DISPONIBLE")}</select><div class="erreur-msg"></div></div>`;
    }
  }
  const libelles = { Ouvrier: "un ouvrier", Tracteur: "un tracteur", Benne: "une benne", Materiel: "un matériel" };

  ouvrirFormulaire(r ? `Modifier ${echapper(r.nom)}` : `Ajouter ${libelles[type]}`, `<div class="grille-form">${champs}</div>`, regles, async d => {
    const donnees = { nom: d.nom.trim(), dateMiseAJour: maintenant() };
    if (type === "Ouvrier") Object.assign(donnees, { fonction: d.fonction.trim(), telephone: d.telephone.trim() });
    else Object.assign(donnees, { reference: Number(d.reference), quantite: type === "Materiel" ? Number(d.quantite) : 1 });
    if (type === "Tracteur") donnees.modele = d.modele?.trim() ?? "";
    if (type === "Benne") donnees.capaciteKg = Number(d.capaciteKg);
    if (type === "Materiel") donnees.typeMateriel = d.typeMateriel;
    if (d.statut) donnees.statut = d.statut;

    if (r) {
      // Passer en maintenance / hors service un matériel affecté : avertissement E2
      if (["EN_MAINTENANCE", "HORS_SERVICE"].includes(d.statut) && !(await confirmerImpact(r, affectationsTouchees(r.id), "mise hors service"))) return "Opération annulée.";
      Magasin.modifier("ressources", r.id, donnees);
      afficherToast("Ressource modifiée", `${echapper(donnees.nom)} a été mis à jour.`);
    } else {
      Magasin.ajouter("ressources", { type, statut: "DISPONIBLE", ...donnees });
      afficherToast("Ressource ajoutée", `${echapper(donnees.nom)} est disponible pour les tournées.`);
    }
    Espace.rafraichir();
  });
}

/** Consultation : affectations et indisponibilités ; une indisponibilité peut être levée. */
function consulterRessource(r) {
  const affectations = Magasin.lire("affectations").filter(a => a.ressourceId === r.id).sort((a, b) => b.dateDebut.localeCompare(a.dateDebut));
  const periodes = Magasin.lire("disponibilites").filter(d => d.ressourceId === r.id);
  const fenetre = ouvrirFenetre(echapper(r.nom), `
    <p>${echapper(r.type)} ${badgeStatut(STATUT_RESSOURCE, r.statut)}${r.dateMiseAJour ? ` · modifié le ${formaterDate(r.dateMiseAJour)}` : ""}</p>
    <h3 style="font-size:1rem">Affectations</h3>
    ${affectations.length ? `<ul>${affectations.map(a => `<li>${formaterDate(a.dateDebut)} — tournée n°${a.tourneeId} ${badgeStatut(STATUT_AFFECTATION, a.statut)}</li>`).join("")}</ul>` : "<p>Aucune.</p>"}
    <h3 style="font-size:1rem">Indisponibilités</h3>
    ${periodes.length ? `<ul>${periodes.map(p => `<li>${formaterDate(p.dateDebut)} → ${formaterDate(p.dateFin)} : ${echapper(p.motif)}
      <button class="btn btn-contour btn-petit" data-lever="${p.id}">Lever</button></li>`).join("")}</ul>` : "<p>Aucune.</p>"}`);
  fenetre.querySelectorAll("[data-lever]").forEach(b => b.addEventListener("click", () => {
    Magasin.supprimer("disponibilites", Number(b.dataset.lever));
    majStatutSelonIndispo(r.id);
    fenetre.close();
    afficherToast("Indisponibilité levée", `${echapper(r.nom)} est de nouveau planifiable sur cette période.`);
    Espace.rafraichir();
  }));
}

/** Le statut « Indisponible » suit les périodes déclarées qui couvrent aujourd'hui. */
function majStatutSelonIndispo(ressourceId) {
  const r = Magasin.trouver("ressources", ressourceId);
  const aujourdHuiIndispo = Magasin.lire("disponibilites").some(d => d.ressourceId === ressourceId && d.dateDebut <= aujourdhui() && aujourdhui() <= d.dateFin);
  if (aujourdHuiIndispo && ["DISPONIBLE", "AFFECTE"].includes(r.statut)) Magasin.modifier("ressources", r.id, { statut: "INDISPONIBLE" });
  if (!aujourdHuiIndispo && r.statut === "INDISPONIBLE") {
    const affectee = Magasin.lire("affectations").some(a => a.ressourceId === r.id && STATUTS_AFFECTATION_ACTIFS.includes(a.statut));
    Magasin.modifier("ressources", r.id, { statut: affectee ? "AFFECTE" : "DISPONIBLE" });
  }
}

/** A2 : déclarer une indisponibilité temporaire (panne, absence). */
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
    if (!(await confirmerImpact(r, affectationsTouchees(r.id, d.dateDebut, d.dateFin), "indisponibilité"))) return "Opération annulée.";
    Magasin.ajouter("disponibilites", { ressourceId: r.id, dateDebut: d.dateDebut, dateFin: d.dateFin, motif: d.motif.trim() });
    majStatutSelonIndispo(r.id);
    afficherToast("Indisponibilité enregistrée", `${echapper(r.nom)} : du ${formaterDate(d.dateDebut)} au ${formaterDate(d.dateFin)}.`);
    Espace.rafraichir();
  });
}

async function supprimerRessource(r) {
  if (!(await confirmerImpact(r, affectationsTouchees(r.id), "suppression"))) return;
  const ok = await demanderConfirmation("Supprimer cette ressource ?", `<strong>${echapper(r.nom)}</strong> sera retiré du référentiel.`, "Supprimer");
  if (!ok) return;
  Magasin.supprimer("ressources", r.id);
  Magasin.lire("disponibilites").filter(d => d.ressourceId === r.id).forEach(d => Magasin.supprimer("disponibilites", d.id));
  afficherToast("Ressource supprimée", `${echapper(r.nom)} a été supprimé.`);
  Espace.rafraichir();
}

/* =====================================================================
   Approvisionnements : filets, vibreurs… (Materiel avec quantité)
   ===================================================================== */
const SEUIL_STOCK = 5;

Espace.enregistrer("approvisionnements", {
  titre: "Approvisionnements",
  aide: `<p>Le petit matériel distribué aux équipes (filets, vibreurs…). Utilisez « Entrée / sortie » pour mettre à jour le stock.
         Un stock inférieur à ${SEUIL_STOCK} est signalé.</p>`,
  afficher(conteneur) {
    const liste = ressourcesDeType("Materiel");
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
            <button class="btn btn-contour btn-petit" data-supprimer="${m.id}" aria-label="Supprimer"><i data-lucide="trash-2"></i></button>
          </div></td></tr>`).join("")}</tbody></table></div>`}`;
    conteneur.querySelector("#ajouter").addEventListener("click", () => formulaireRessource("Materiel"));
    conteneur.querySelectorAll("[data-modifier]").forEach(b => b.addEventListener("click", () => formulaireRessource("Materiel", Magasin.trouver("ressources", b.dataset.modifier))));
    conteneur.querySelectorAll("[data-supprimer]").forEach(b => b.addEventListener("click", () => supprimerRessource(Magasin.trouver("ressources", b.dataset.supprimer))));
    conteneur.querySelectorAll("[data-stock]").forEach(b => b.addEventListener("click", () => mouvementStock(Magasin.trouver("ressources", b.dataset.stock))));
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
  d => {
    const nouveau = m.quantite + Number(d.mouvement);
    Magasin.modifier("ressources", m.id, { quantite: nouveau, dateMiseAJour: maintenant() });
    afficherToast("Stock mis à jour", `${echapper(m.nom)} : ${nouveau} en stock.`);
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
  afficher(conteneur) {
    const jours = Array.from({ length: 14 }, (_, i) => {
      const d = new Date(`${aujourdhui()}T12:00`); d.setDate(d.getDate() + i); return d.toISOString().slice(0, 10);
    });
    const ressources = Magasin.lire("ressources").filter(r => r.type !== "Materiel" && (!filtreCalendrier || r.type === filtreCalendrier));
    const affectations = Magasin.lire("affectations").filter(a => STATUTS_AFFECTATION_ACTIFS.includes(a.statut) || a.statut === "TERMINEE");
    const indispos = Magasin.lire("disponibilites");
    const cellule = (r, jour) => {
      if (["EN_MAINTENANCE", "HORS_SERVICE"].includes(r.statut) && jour === aujourdhui())
        return `<td style="background:#FBEFD5" title="${STATUT_RESSOURCE[r.statut].libelle}">Maint.</td>`;
      const ind = indispos.find(d => d.ressourceId === r.id && d.dateDebut <= jour && jour <= d.dateFin);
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
