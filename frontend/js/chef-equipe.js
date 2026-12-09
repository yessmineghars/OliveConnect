/* =====================================================================
   OliveConnect — Espace Chef d'équipe de récolte
   Cas 2.4.13 « Mettre à jour l'avancement » — classe frontière IHM_Suivi.
   Écran pensé pour le téléphone, au verger : grosses cartes, peu de saisie.
   Étapes : démarrage → verger terminé → départ vers le pressoir → fin de tournée.
   Étape 5 : API /api/suivi/… (GestionnaireSuivi). Le serveur contrôle les
   transitions, la capacité des bennes et prévient les bonnes personnes.
   ===================================================================== */

/** Mes tournées (GET /api/suivi/tournees), chacune avec son détail (GET /api/tournees/{id}). */
async function lireMesTourneesDetaillees() {
  const tournees = await Api.lire("/api/suivi/tournees");
  return Promise.all(tournees.map(t => Api.lire(`/api/tournees/${t.id}`)));
}

/** Capacité totale des bennes affectées à la tournée (contrôle E1). */
const capaciteBennes = detail => detail.ressources.filter(r => r.type === "Benne").reduce((s, b) => s + b.capaciteKg, 0);

Espace.enregistrer("accueil", {
  async resume(zone) {
    const t = await Api.lire("/api/suivi/tournees");
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${t.filter(x => x.date === aujourdhui() && x.statut !== "ANNULEE").length}</div><div class="libelle">Tournées aujourd'hui</div></div>
      <div class="tuile"><div class="valeur">${t.filter(x => x.statut === "EN_COURS").length}</div><div class="libelle">En cours</div></div>
      <div class="tuile"><div class="valeur">${t.filter(x => x.statut === "PLANIFIEE").length}</div><div class="libelle">Planifiées</div></div>
      <div class="tuile"><div class="valeur">${t.filter(x => x.statut === "TERMINEE").length}</div><div class="libelle">Terminées</div></div>
    </div>`;
  }
});

let ongletChef = "actives";
let detailsAffiches = [];          // détails des tournées affichées (pour les boutons)

Espace.enregistrer("tournees", {
  titre: "Mes tournées",
  aide: `<ol><li><strong>Démarrer</strong> la tournée en arrivant au premier verger.</li>
         <li>Pour chaque verger : <strong>Saisir l'avancement</strong> (bennes, poids, statut du verger).
         Si un verger ne peut pas être récolté (pluie, accès), choisissez « Non récolté » et donnez le motif.</li>
         <li><strong>Départ vers le pressoir</strong>, puis <strong>Terminer</strong>.</li></ol>
         <p>Chaque saisie est enregistrée sur le serveur : l'agriculteur et le responsable de collecte la voient tout de suite.</p>`,
  async afficher(conteneur) {
    const actives = ongletChef === "actives";
    const [details, pressoirs] = await Promise.all([lireMesTourneesDetaillees(), Api.lire("/api/pressoirs")]);
    detailsAffiches = details.filter(d => ["PLANIFIEE", "EN_COURS"].includes(d.tournee.statut) === actives)
      .sort((a, b) => actives ? a.tournee.date.localeCompare(b.tournee.date) : b.tournee.date.localeCompare(a.tournee.date));
    conteneur.innerHTML = `
      <div class="onglets" role="tablist">
        <button role="tab" data-onglet="actives" aria-selected="${actives}">Du jour et à venir</button>
        <button role="tab" data-onglet="historique" aria-selected="${!actives}">Historique</button>
      </div>
      ${detailsAffiches.length === 0 ? blocVide("route", actives ? "Aucune tournée à venir." : "Aucune tournée terminée.") :
        `<div class="liste-cartes">${detailsAffiches.map(d => carteTournee(d, pressoirs)).join("")}</div>`}`;

    const detailDe = id => detailsAffiches.find(d => d.tournee.id === id);
    conteneur.querySelectorAll("[data-onglet]").forEach(b => b.addEventListener("click", () => { ongletChef = b.dataset.onglet; Espace.rafraichir(); }));
    conteneur.querySelectorAll("[data-demarrer]").forEach(b => b.addEventListener("click", () => demarrer(detailDe(Number(b.dataset.demarrer)).tournee)));
    conteneur.querySelectorAll("[data-avancement]").forEach(b => b.addEventListener("click", () => {
      const [tourneeId, recolteId] = b.dataset.avancement.split(":").map(Number);
      saisirAvancement(detailDe(tourneeId), recolteId);
    }));
    conteneur.querySelectorAll("[data-depart]").forEach(b => b.addEventListener("click", () => departPressoir(Number(b.dataset.depart))));
    conteneur.querySelectorAll("[data-terminer]").forEach(b => b.addEventListener("click", () => terminer(detailDe(Number(b.dataset.terminer)))));
  }
});

function carteTournee(d, pressoirs) {
  const t = d.tournee;
  const enCours = t.statut === "EN_COURS";
  return `<article class="carte-ui">
    <div class="element-liste">
      <h3>Tournée n°${t.id} — ${formaterDate(t.date)}</h3>${badgeStatut(STATUT_TOURNEE, t.statut)}
    </div>
    <div class="aide-champ" style="margin:.25rem 0 .75rem">${CRENEAUX[t.creneau]} · Pressoir : ${echapper(pressoirs.find(p => p.id === t.pressoirId)?.nom ?? "—")}
      · Bennes : ${kg(capaciteBennes(d))}${t.etapeCourante ? ` · Étape : <strong>${echapper(t.etapeCourante)}</strong>` : ""}<br>
      Ressources : ${d.ressources.map(r => echapper(r.nom)).join(", ") || "—"}</div>
    ${d.recoltes.map(r => {
      const v = vergerConnu(r.vergerId);
      return `<div style="border-top:1px solid var(--bordure);padding:.6rem 0">
        <div class="element-liste">
          <div><strong>${echapper(v?.nom ?? "—")}</strong> ${badgeStatut(STATUT_RECOLTE, r.statut)}
            <div class="aide-champ">${echapper(v?.localisation ?? "")} · ${kg(r.quantiteRecoltee)} / ${kg(r.quantiteEstimee)}
            ${r.nbBennes ? ` · ${r.nbBennes} benne(s)` : ""}${r.motifNonRecolte ? ` · Non récolté : ${echapper(r.motifNonRecolte)}` : ""}</div></div>
          ${enCours && r.statut === "EN_COURS" ? `<button class="btn btn-secondaire btn-petit" data-avancement="${t.id}:${r.id}"><i data-lucide="clipboard-check"></i>Saisir l'avancement</button>` : ""}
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

async function demarrer(t) {
  if (t.date !== aujourdhui()) {
    const ok = await demanderConfirmation("Tournée d'un autre jour",
      `Cette tournée est prévue le ${formaterDate(t.date)}. Voulez-vous vraiment la démarrer aujourd'hui ?`, "Démarrer");
    if (!ok) return;
  }
  // E2 (tournée annulée entre-temps…) : le serveur refuse, tenter() affiche son message
  if (await tenter(() => Api.envoyer(`/api/suivi/tournees/${t.id}/demarrage`))) {
    afficherToast("Tournée démarrée", "Les agriculteurs ont été prévenus.");
  }
  Espace.rafraichir();
}

function saisirAvancement(detail, recolteId) {
  const r = detail.recoltes.find(x => x.id === recolteId);
  const v = vergerConnu(r.vergerId);
  const capacite = capaciteBennes(detail);
  const autres = detail.recoltes.filter(x => x.id !== r.id).reduce((s, x) => s + x.quantiteRecoltee, 0);

  const champs = `
    <p>${echapper(v?.nom ?? "")} — estimé : ${kg(r.quantiteEstimee)}. Capacité des bennes de la tournée : ${kg(capacite)}
       (déjà ${kg(autres)} sur les autres vergers).</p>
    <div class="grille-form">
      <div class="champ"><label for="av-bennes">Nombre de bennes remplies</label>
        <input id="av-bennes" name="nbBennes" type="number" min="0" step="1" inputmode="numeric" value="${r.nbBennes ?? 0}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="av-poids">Poids récolté (kg) <span class="obligatoire">*</span></label>
        <input id="av-poids" name="quantiteRecoltee" type="number" min="0" step="1" inputmode="numeric" value="${r.quantiteRecoltee}"><div class="erreur-msg"></div></div>
    </div>
    <div class="champ"><label for="av-statut">Statut du verger <span class="obligatoire">*</span></label>
      <select id="av-statut" name="statutVerger">${options([["PARTIELLEMENT_RECOLTE", "Partiellement récolté"], ["RECOLTE", "Récolté (verger terminé)"], ["NON_RECOLTE", "Non récolté (impossible)"]],
        v?.statut === "RECOLTE" ? "RECOLTE" : "PARTIELLEMENT_RECOLTE")}</select><div class="erreur-msg"></div></div>
    <div class="champ" id="bloc-motif-nr" hidden><label for="av-motif">Motif <span class="obligatoire">*</span></label>
      <input id="av-motif" name="motif" placeholder="Ex. pluie, accès impossible"><div class="erreur-msg"></div></div>`;
  const nonRecolte = () => document.getElementById("av-statut").value === "NON_RECOLTE";

  // Les contrôles du formulaire aident l'utilisateur ; le SERVEUR refait les mêmes contrôles (E1)
  ouvrirFormulaire("Avancement du verger", champs, {
    "av-bennes": [Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")],
    "av-poids": [Regles.obligatoire(), Regles.motif(/^\d+$/, "La quantité doit être un nombre positif."),
      val => (!nonRecolte() && autres + Number(val) > capacite ? `Dépasse la capacité des bennes (${kg(capacite)} au total).` : null)],
    "av-motif": [val => (nonRecolte() && !val.trim() ? "Le motif est obligatoire si le verger n'est pas récolté." : null)]
  }, async d => {
    const poids = nonRecolte() ? 0 : Number(d.quantiteRecoltee);
    try {
      await Api.envoyer(`/api/suivi/recoltes/${r.id}/avancement`, {
        nbBennes: Number(d.nbBennes || 0), quantiteRecoltee: poids,
        statutVerger: d.statutVerger, motif: nonRecolte() ? d.motif.trim() : null
      });
    } catch (e) { return e.message; }
    afficherToast("Avancement enregistré", `${echapper(v?.nom ?? "")} : ${kg(poids)}.`);
    Espace.rafraichir();
  }, form => {
    const sel = form.querySelector("#av-statut");
    const maj = () => { form.querySelector("#bloc-motif-nr").hidden = !nonRecolte(); form.querySelector("#av-poids").disabled = nonRecolte(); };
    sel.addEventListener("change", maj);
    maj();
  });
}

async function departPressoir(id) {
  if (await tenter(() => Api.envoyer(`/api/suivi/tournees/${id}/depart-pressoir`))) {
    afficherToast("Étape enregistrée", "Départ vers le pressoir : le pressoir a été prévenu.");
  }
  Espace.rafraichir();
}

async function terminer(detail) {
  const sansSaisie = detail.recoltes.filter(r => r.statut === "EN_COURS" && r.quantiteRecoltee === 0);
  const ok = await demanderConfirmation("Terminer la tournée ?",
    sansSaisie.length
      ? `${sansSaisie.length} verger(s) sans quantité récoltée seront remis « à replanifier » : ${sansSaisie.map(r => echapper(nomVerger(r.vergerId))).join(", ")}.`
      : "Toutes les quantités sont saisies. Les ressources seront libérées.", "Terminer");
  if (!ok) return;
  if (await tenter(() => Api.envoyer(`/api/suivi/tournees/${detail.tournee.id}/fin`))) {
    afficherToast("Tournée terminée", "Ressources libérées, agriculteurs et responsable prévenus.");
  }
  Espace.rafraichir();
}
