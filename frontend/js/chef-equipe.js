/* =====================================================================
   OliveConnect — Espace Chef d'équipe de récolte
   Cas 2.4.13 « Mettre à jour l'avancement » — classe frontière IHM_Suivi.
   Écran pensé pour le téléphone, au verger : grosses cartes, peu de saisie.
   Étapes : démarrage → verger terminé → départ vers le pressoir → fin de tournée.
   ===================================================================== */

const mesTournees = u => Magasin.lire("tournees").filter(t => t.chefEquipeId === u.id);

/** Capacité totale des bennes affectées à la tournée (contrôle E1). */
function capaciteBennesTournee(tourneeId) {
  return Magasin.lire("affectations").filter(a => a.tourneeId === tourneeId && a.statut !== "ANNULEE")
    .map(a => Magasin.trouver("ressources", a.ressourceId)).filter(r => r?.type === "Benne")
    .reduce((s, b) => s + b.capaciteKg, 0);
}

Espace.enregistrer("accueil", {
  resume(zone, u) {
    const t = mesTournees(u);
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${t.filter(x => x.date === aujourdhui() && x.statut !== "ANNULEE").length}</div><div class="libelle">Tournées aujourd'hui</div></div>
      <div class="tuile"><div class="valeur">${t.filter(x => x.statut === "EN_COURS").length}</div><div class="libelle">En cours</div></div>
      <div class="tuile"><div class="valeur">${t.filter(x => x.statut === "PLANIFIEE").length}</div><div class="libelle">Planifiées</div></div>
      <div class="tuile"><div class="valeur">${t.filter(x => x.statut === "TERMINEE").length}</div><div class="libelle">Terminées</div></div>
    </div>`;
  }
});

let ongletChef = "actives";

Espace.enregistrer("tournees", {
  titre: "Mes tournées",
  aide: `<ol><li><strong>Démarrer</strong> la tournée en arrivant au premier verger.</li>
         <li>Pour chaque verger : <strong>Saisir l'avancement</strong> (bennes, poids, statut du verger).
         Si un verger ne peut pas être récolté (pluie, accès), choisissez « Non récolté » et donnez le motif.</li>
         <li><strong>Départ vers le pressoir</strong>, puis <strong>Terminer</strong>.</li></ol>
         <p>Chaque saisie est visible tout de suite par l'agriculteur et le responsable de collecte.</p>`,
  afficher(conteneur, u) {
    const actives = ongletChef === "actives";
    const liste = mesTournees(u).filter(t => ["PLANIFIEE", "EN_COURS"].includes(t.statut) === actives)
      .sort((a, b) => actives ? a.date.localeCompare(b.date) : b.date.localeCompare(a.date));
    conteneur.innerHTML = `
      <div class="onglets" role="tablist">
        <button role="tab" data-onglet="actives" aria-selected="${actives}">Du jour et à venir</button>
        <button role="tab" data-onglet="historique" aria-selected="${!actives}">Historique</button>
      </div>
      ${liste.length === 0 ? blocVide("route", actives ? "Aucune tournée à venir." : "Aucune tournée terminée.") :
        `<div class="liste-cartes">${liste.map(carteTournee).join("")}</div>`}`;

    conteneur.querySelectorAll("[data-onglet]").forEach(b => b.addEventListener("click", () => { ongletChef = b.dataset.onglet; Espace.rafraichir(); }));
    conteneur.querySelectorAll("[data-demarrer]").forEach(b => b.addEventListener("click", () => demarrer(Number(b.dataset.demarrer))));
    conteneur.querySelectorAll("[data-avancement]").forEach(b => b.addEventListener("click", () => saisirAvancement(Number(b.dataset.avancement))));
    conteneur.querySelectorAll("[data-depart]").forEach(b => b.addEventListener("click", () => departPressoir(Number(b.dataset.depart))));
    conteneur.querySelectorAll("[data-terminer]").forEach(b => b.addEventListener("click", () => terminer(Number(b.dataset.terminer))));
  }
});

function carteTournee(t) {
  const recoltes = Magasin.lire("recoltes").filter(r => r.tourneeId === t.id);
  const ressources = Magasin.lire("affectations").filter(a => a.tourneeId === t.id && a.statut !== "ANNULEE")
    .map(a => Magasin.trouver("ressources", a.ressourceId)?.nom).filter(Boolean);
  const enCours = t.statut === "EN_COURS";
  return `<article class="carte-ui">
    <div class="element-liste">
      <h3>Tournée n°${t.id} — ${formaterDate(t.date)}</h3>${badgeStatut(STATUT_TOURNEE, t.statut)}
    </div>
    <div class="aide-champ" style="margin:.25rem 0 .75rem">${CRENEAUX[t.creneau]} · Pressoir : ${echapper(Magasin.trouver("pressoirs", t.pressoirId)?.nom ?? "—")}
      · Bennes : ${kg(capaciteBennesTournee(t.id))}${t.etapeCourante ? ` · Étape : <strong>${echapper(t.etapeCourante)}</strong>` : ""}<br>
      Ressources : ${ressources.map(echapper).join(", ") || "—"}</div>
    ${recoltes.map(r => {
      const v = Magasin.trouver("vergers", r.vergerId);
      return `<div style="border-top:1px solid var(--bordure);padding:.6rem 0">
        <div class="element-liste">
          <div><strong>${echapper(v?.nom ?? "—")}</strong> ${badgeStatut(STATUT_RECOLTE, r.statut)}
            <div class="aide-champ">${echapper(v?.localisation ?? "")} · ${kg(r.quantiteRecoltee)} / ${kg(r.quantiteEstimee)}
            ${r.nbBennes ? ` · ${r.nbBennes} benne(s)` : ""}${r.motifNonRecolte ? ` · Non récolté : ${echapper(r.motifNonRecolte)}` : ""}</div></div>
          ${enCours && r.statut === "EN_COURS" ? `<button class="btn btn-secondaire btn-petit" data-avancement="${r.id}"><i data-lucide="clipboard-check"></i>Saisir l'avancement</button>` : ""}
        </div>
        <div class="progression" style="margin-top:.4rem"><div style="width:${r.avancement}%"></div></div>
      </div>`;
    }).join("")}
    <div class="ligne-boutons" style="margin-top:.75rem">
      ${t.statut === "PLANIFIEE" ? `<button class="btn btn-principal" data-demarrer="${t.id}"><i data-lucide="play"></i>Démarrer la tournée</button>` : ""}
      ${enCours ? `<button class="btn btn-contour" data-depart="${t.id}"><i data-lucide="truck"></i>Départ vers le pressoir</button>
                   <button class="btn btn-principal" data-terminer="${t.id}"><i data-lucide="flag"></i>Terminer la tournée</button>` : ""}
    </div>
  </article>`;
}

/** E2 : une tournée terminée ou annulée ne peut plus être mise à jour. */
function tourneeEncoreModifiable(id) {
  const t = Magasin.trouver("tournees", id);
  if (["TERMINEE", "ANNULEE"].includes(t.statut)) {
    afficherToast("Mise à jour refusée", `La tournée est « ${STATUT_TOURNEE[t.statut].libelle} ».`, "erreur");
    Espace.rafraichir();
    return null;
  }
  return t;
}

async function demarrer(id) {
  const t = tourneeEncoreModifiable(id);
  if (!t) return;
  if (t.date !== aujourdhui()) {
    const ok = await demanderConfirmation("Tournée d'un autre jour",
      `Cette tournée est prévue le ${formaterDate(t.date)}. Voulez-vous vraiment la démarrer aujourd'hui ?`, "Démarrer");
    if (!ok) return;
  }
  demarrerTournee(id);
  afficherToast("Tournée démarrée", "Les agriculteurs ont été prévenus.");
  Espace.rafraichir();
}

function saisirAvancement(recolteId) {
  const r = Magasin.trouver("recoltes", recolteId);
  if (!tourneeEncoreModifiable(r.tourneeId)) return;
  const v = Magasin.trouver("vergers", r.vergerId);
  const capacite = capaciteBennesTournee(r.tourneeId);
  const autres = Magasin.lire("recoltes").filter(x => x.tourneeId === r.tourneeId && x.id !== r.id)
    .reduce((s, x) => s + x.quantiteRecoltee, 0);

  const champs = `
    <p>${echapper(v.nom)} — estimé : ${kg(r.quantiteEstimee)}. Capacité des bennes de la tournée : ${kg(capacite)}
       (déjà ${kg(autres)} sur les autres vergers).</p>
    <div class="grille-form">
      <div class="champ"><label for="av-bennes">Nombre de bennes remplies</label>
        <input id="av-bennes" name="nbBennes" type="number" min="0" step="1" inputmode="numeric" value="${r.nbBennes ?? 0}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="av-poids">Poids récolté (kg) <span class="obligatoire">*</span></label>
        <input id="av-poids" name="quantiteRecoltee" type="number" min="0" step="1" inputmode="numeric" value="${r.quantiteRecoltee}"><div class="erreur-msg"></div></div>
    </div>
    <div class="champ"><label for="av-statut">Statut du verger <span class="obligatoire">*</span></label>
      <select id="av-statut" name="statutVerger">${options([["PARTIELLEMENT_RECOLTE", "Partiellement récolté"], ["RECOLTE", "Récolté (verger terminé)"], ["NON_RECOLTE", "Non récolté (impossible)"]],
        v.statut === "RECOLTE" ? "RECOLTE" : "PARTIELLEMENT_RECOLTE")}</select><div class="erreur-msg"></div></div>
    <div class="champ" id="bloc-motif-nr" hidden><label for="av-motif">Motif <span class="obligatoire">*</span></label>
      <input id="av-motif" name="motif" placeholder="Ex. pluie, accès impossible"><div class="erreur-msg"></div></div>`;
  const nonRecolte = () => document.getElementById("av-statut").value === "NON_RECOLTE";

  ouvrirFormulaire("Avancement du verger", champs, {
    "av-bennes": [Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")],
    "av-poids": [Regles.obligatoire(), Regles.motif(/^\d+$/, "La quantité doit être un nombre positif."),   // E1 : pas de négatif
      val => (autres + Number(val) > capacite ? `Dépasse la capacité des bennes (${kg(capacite)} au total).` : null)],
    "av-motif": [val => (nonRecolte() && !val.trim() ? "Le motif est obligatoire si le verger n'est pas récolté." : null)]
  }, d => {
    const poids = nonRecolte() ? 0 : Number(d.quantiteRecoltee);
    const avancement = d.statutVerger === "RECOLTE" ? 100 : Math.min(99, Math.round(100 * poids / r.quantiteEstimee));
    Magasin.modifier("recoltes", r.id, {
      quantiteRecoltee: poids, nbBennes: Number(d.nbBennes || 0), avancement: nonRecolte() ? 0 : avancement,
      motifNonRecolte: nonRecolte() ? d.motif.trim() : "", dateMiseAJour: maintenant()
    });
    Magasin.modifier("vergers", v.id, { statut: d.statutVerger, dateMiseAJour: maintenant() });

    if (d.statutVerger === "RECOLTE") {
      changerStatutRecolte(r.id, "RECOLTEE", { avancement: 100 });
      enregistrerEtapeTournee(r.tourneeId, `Verger terminé : ${v.nom}`);
    }
    if (nonRecolte()) {          // A1 : le responsable de collecte est informé
      notifierProfil("ResponsableCollecte", `Tournée n°${r.tourneeId} : ${v.nom} n'a pas pu être récolté (${d.motif.trim()}).`);
    }
    Magasin.notifier(v.agriculteurId, nonRecolte()
      ? `Votre verger ${v.nom} n'a pas pu être récolté (${d.motif.trim()}). Il sera replanifié.`
      : `Avancement sur ${v.nom} : ${kg(poids)} récoltés (${d.statutVerger === "RECOLTE" ? "terminé" : avancement + " %"}).`);
    afficherToast("Avancement enregistré", `${echapper(v.nom)} : ${kg(poids)}.`);
    Espace.rafraichir();
  }, form => {
    const sel = form.querySelector("#av-statut");
    const maj = () => { form.querySelector("#bloc-motif-nr").hidden = !nonRecolte(); form.querySelector("#av-poids").disabled = nonRecolte(); };
    sel.addEventListener("change", maj);
    maj();
  });
}

function departPressoir(id) {
  if (!tourneeEncoreModifiable(id)) return;
  enregistrerEtapeTournee(id, "Départ vers le pressoir");
  const t = Magasin.trouver("tournees", id);
  const responsables = Magasin.lire("utilisateurs").filter(u => u.profil === "ResponsablePressoir" && u.pressoirId === t.pressoirId);
  responsables.forEach(u => Magasin.notifier(u.id, `La tournée n°${id} arrive au pressoir (${kg(Magasin.lire("recoltes").filter(r => r.tourneeId === id).reduce((s, r) => s + r.quantiteRecoltee, 0))} environ).`));
  notifierAgriculteursTournee(id, `Tournée n°${id} : départ des olives vers le pressoir.`);
  afficherToast("Étape enregistrée", "Départ vers le pressoir : le pressoir a été prévenu.");
  Espace.rafraichir();
}

async function terminer(id) {
  if (!tourneeEncoreModifiable(id)) return;
  const sansSaisie = Magasin.lire("recoltes").filter(r => r.tourneeId === id && r.statut === "EN_COURS" && r.quantiteRecoltee === 0);
  const ok = await demanderConfirmation("Terminer la tournée ?",
    sansSaisie.length
      ? `${sansSaisie.length} verger(s) sans quantité récoltée seront remis « à replanifier » : ${sansSaisie.map(r => echapper(nomVerger(r.vergerId))).join(", ")}.`
      : "Toutes les quantités sont saisies. Les ressources seront libérées.", "Terminer");
  if (!ok) return;
  terminerTournee(id);
  afficherToast("Tournée terminée", "Ressources libérées, agriculteurs et responsable prévenus.");
  Espace.rafraichir();
}
