/* =====================================================================
   OliveConnect — Espace Responsable du pressoir
   Cas 2.4.15 « Enregistrer les informations d'une réception d'olives »
   Classe frontière IHM_Reception ; classe ReceptionOlives.
   Association ResponsablePressoir → Pressoir (⚠ ajoutée) : utilisateur.pressoirId.
   ===================================================================== */

const CATEGORIES = ["Extra", "Première", "Seconde"];
const ETATS_SANITAIRES = ["Sain", "Légèrement abîmé", "Abîmé"];

const monPressoir = u => Magasin.trouver("pressoirs", u.pressoirId);

/** Bennes affectées à une tournée, avec leur éventuelle réception. */
function bennesDeTournee(tourneeId) {
  const receptions = Magasin.lire("receptions").filter(x => x.tourneeId === tourneeId);
  return Magasin.lire("affectations").filter(a => a.tourneeId === tourneeId && a.statut !== "ANNULEE")
    .map(a => Magasin.trouver("ressources", a.ressourceId)).filter(r => r?.type === "Benne")
    .map(b => ({ benne: b, reception: receptions.find(x => x.benneId === b.id) }));
}

/** Tournées attendues : en route vers mon pressoir, ou terminées avec des bennes pas encore reçues. */
function tourneesAttendues(u) {
  return Magasin.lire("tournees").filter(t => t.pressoirId === u.pressoirId &&
    (t.statut === "EN_COURS" || (t.statut === "TERMINEE" && bennesDeTournee(t.id).some(x => !x.reception))))
    .sort((a, b) => a.date.localeCompare(b.date));
}

Espace.enregistrer("accueil", {
  resume(zone, u) {
    const p = monPressoir(u);
    const mesReceptions = Magasin.lire("receptions").filter(x => x.pressoirId === u.pressoirId);
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${kg(p.capaciteDisponibleKg)}</div><div class="libelle">Capacité disponible (${echapper(p.nom)})</div></div>
      <div class="tuile"><div class="valeur">${tourneesAttendues(u).length}</div><div class="libelle">Tournées attendues</div></div>
      <div class="tuile"><div class="valeur">${mesReceptions.filter(x => x.dateReception.startsWith(aujourdhui())).length}</div><div class="libelle">Réceptions aujourd'hui</div></div>
      <div class="tuile"><div class="valeur">${kg(mesReceptions.reduce((s, x) => s + x.poids, 0))}</div><div class="libelle">Total reçu</div></div>
    </div>`;
  }
});

Espace.enregistrer("receptions", {
  titre: "Réceptions",
  aide: `<ol><li>Les tournées attendues à votre pressoir s'affichent avec leurs bennes.</li>
         <li>« Réceptionner » une benne : poids net, catégorie, état sanitaire, taux d'impuretés et capacité restante du pressoir.</li>
         <li>Une benne inconnue ? Cherchez la tournée par son numéro ou par le nom de la benne.</li></ol>
         <p>Quand toutes les bennes sont reçues, la tournée passe « Terminée ». Un bon de réception est affiché.</p>`,
  afficher(conteneur, u) {
    const p = monPressoir(u);
    const attendues = tourneesAttendues(u);
    const historique = Magasin.lire("receptions").filter(x => x.pressoirId === u.pressoirId)
      .sort((a, b) => b.dateReception.localeCompare(a.dateReception));
    conteneur.innerHTML = `
      <div class="pile">
        <section class="carte-ui element-liste">
          <div><h2 style="font-size:1.1rem;margin:0">${echapper(p.nom)} — ${echapper(p.localisation)}</h2>
            <p style="margin:0">Capacité de traitement disponible : <strong>${kg(p.capaciteDisponibleKg)}</strong></p></div>
          <button class="btn btn-contour" id="maj-capacite"><i data-lucide="gauge"></i>Mettre à jour la capacité</button>
        </section>

        <section>
          <div class="champ" style="max-width:420px"><label for="recherche">Rechercher une tournée (n° de tournée ou nom de benne)</label>
            <input id="recherche" type="search" placeholder="Ex. 3 ou Benne B2"></div>
          <div id="resultats-recherche"></div>
        </section>

        <section>
          <h2 style="font-size:1.1rem">Tournées attendues</h2>
          ${attendues.length ? `<div class="liste-cartes">${attendues.map(carteTourneeAttendue).join("")}</div>` : blocVide("truck", "Aucune tournée en route vers votre pressoir.")}
        </section>

        <section>
          <h2 style="font-size:1.1rem">Historique des réceptions</h2>
          ${historique.length ? `<div class="tableau-conteneur"><table class="tableau">
            <thead><tr><th>Date</th><th>Tournée</th><th>Benne</th><th>Poids net</th><th>Qualité</th><th>Conformité</th><th></th></tr></thead>
            <tbody>${historique.map(x => `<tr>
              <td>${formaterDate(x.dateReception)}</td><td>n°${x.tourneeId}</td><td>${echapper(Magasin.trouver("ressources", x.benneId)?.nom ?? "—")}</td>
              <td>${kg(x.poids)}</td><td>${echapper(x.qualite)}${x.etatSanitaire ? ` · ${echapper(x.etatSanitaire)}` : ""}</td>
              <td>${x.conforme === false ? '<span class="badge badge-rouge">Non conforme</span>' : '<span class="badge badge-vert">Conforme</span>'}</td>
              <td><button class="btn btn-contour btn-petit" data-bon="${x.id}">Bon</button></td></tr>`).join("")}</tbody></table></div>` : blocVide("scale", "Aucune réception enregistrée.")}
        </section>
      </div>`;

    brancherBoutonsReception(conteneur, u);
    conteneur.querySelector("#maj-capacite").addEventListener("click", () => modifierCapacite(u));
    conteneur.querySelectorAll("[data-bon]").forEach(b => b.addEventListener("click", () => bonDeReception(Number(b.dataset.bon))));

    // A1 : recherche d'une tournée par son numéro ou par le nom d'une benne
    const recherche = conteneur.querySelector("#recherche");
    recherche.addEventListener("input", () => {
      const texte = recherche.value.trim().toLowerCase();
      const zone = conteneur.querySelector("#resultats-recherche");
      if (!texte) { zone.innerHTML = ""; return; }
      const trouvees = Magasin.lire("tournees").filter(t => ["EN_COURS", "TERMINEE"].includes(t.statut) &&
        (String(t.id) === texte.replace(/^n°?\s*/, "") || bennesDeTournee(t.id).some(x => x.benne.nom.toLowerCase().includes(texte))));
      zone.innerHTML = trouvees.length ? `<div class="liste-cartes">${trouvees.map(carteTourneeAttendue).join("")}</div>`
        : '<p class="aide-champ">Aucune tournée en cours ou terminée ne correspond.</p>';
      brancherBoutonsReception(zone, u);
      if (window.lucide) lucide.createIcons();
    });
  }
});

function carteTourneeAttendue(t) {
  const bennes = bennesDeTournee(t.id);
  const recolte = Magasin.lire("recoltes").filter(r => r.tourneeId === t.id).reduce((s, r) => s + r.quantiteRecoltee, 0);
  return `<article class="carte-ui">
    <div class="element-liste"><h3>Tournée n°${t.id} — ${formaterDate(t.date)}</h3>${badgeStatut(STATUT_TOURNEE, t.statut)}</div>
    <div class="aide-champ">Chef d'équipe : ${echapper(nomUtilisateur(t.chefEquipeId))} · Récolté annoncé : ${kg(recolte)}
      ${t.etapeCourante ? ` · ${echapper(t.etapeCourante)}` : ""}</div>
    ${bennes.length === 0 ? "<p>Aucune benne affectée.</p>" : bennes.map(({ benne, reception }) => `
      <div class="element-liste" style="border-top:1px solid var(--bordure);padding:.5rem 0;margin-top:.5rem">
        <span><strong>${echapper(benne.nom)}</strong> (capacité ${kg(benne.capaciteKg)})</span>
        ${reception ? `<span class="badge badge-vert">Reçue : ${kg(reception.poids)}</span>`
          : `<button class="btn btn-principal btn-petit" data-receptionner="${t.id}:${benne.id}"><i data-lucide="scale"></i>Réceptionner</button>`}
      </div>`).join("")}
  </article>`;
}

function brancherBoutonsReception(zone, u) {
  zone.querySelectorAll("[data-receptionner]").forEach(b => b.addEventListener("click", () => {
    const [tourneeId, benneId] = b.dataset.receptionner.split(":").map(Number);
    formulaireReception(u, tourneeId, benneId);
  }));
}

function formulaireReception(u, tourneeId, benneId) {
  const benne = Magasin.trouver("ressources", benneId);
  const p = monPressoir(u);
  if (Magasin.lire("receptions").some(x => x.tourneeId === tourneeId && x.benneId === benneId)) {
    afficherToast("Déjà reçue", "Cette benne a déjà été réceptionnée.", "erreur");
    return;
  }
  const champs = `
    <p>Tournée n°${tourneeId} · ${echapper(benne.nom)} (capacité ${kg(benne.capaciteKg)})</p>
    <div class="grille-form">
      <div class="champ"><label for="rc-poids">Poids net (kg) <span class="obligatoire">*</span></label>
        <input id="rc-poids" name="poids" type="number" min="1" step="1" inputmode="numeric"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="rc-categorie">Catégorie <span class="obligatoire">*</span></label>
        <select id="rc-categorie" name="qualite">${options(CATEGORIES.map(c => [c, c]), "Extra")}</select><div class="erreur-msg"></div></div>
      <div class="champ"><label for="rc-etat">État sanitaire <span class="obligatoire">*</span></label>
        <select id="rc-etat" name="etatSanitaire">${options(ETATS_SANITAIRES.map(c => [c, c]), "Sain")}</select><div class="erreur-msg"></div></div>
      <div class="champ"><label for="rc-impuretes">Taux d'impuretés (%) <span class="obligatoire">*</span></label>
        <input id="rc-impuretes" name="tauxImpuretes" type="number" min="0" max="100" step="0.1" value="0"><div class="erreur-msg"></div></div>
    </div>
    <label class="case-a-cocher"><input type="checkbox" id="rc-nonconforme" name="nonConforme"> Qualité non conforme</label>
    <div class="champ" id="bloc-commentaire" hidden><label for="rc-commentaire">Commentaire <span class="obligatoire">*</span></label>
      <textarea id="rc-commentaire" name="commentaire" rows="2"></textarea><div class="erreur-msg"></div></div>
    <div class="champ"><label for="rc-capacite">Capacité de traitement restante du pressoir (kg) <span class="obligatoire">*</span></label>
      <input id="rc-capacite" name="capacite" type="number" min="0" step="1" value="${p.capaciteDisponibleKg}">
      <div class="aide-champ">Proposée automatiquement : capacité actuelle moins le poids reçu.</div><div class="erreur-msg"></div></div>`;
  const nonConforme = () => document.getElementById("rc-nonconforme").checked;

  ouvrirFormulaire("Réception d'une benne", champs, {
    "rc-poids": [Regles.obligatoire("Indiquez le poids net."), nombrePositif("Le poids doit être supérieur à 0."),     // E1
      v => (Number(v) > benne.capaciteKg ? `Poids incohérent : la benne contient au plus ${kg(benne.capaciteKg)}.` : null)],
    "rc-impuretes": [Regles.obligatoire(), v => (Number(v) < 0 || Number(v) > 100 ? "Pourcentage entre 0 et 100." : null)],
    "rc-commentaire": [v => (nonConforme() && !v.trim() ? "Le commentaire est obligatoire si la qualité est non conforme." : null)],
    "rc-capacite": [Regles.obligatoire(), Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")]
  }, d => {
    const reception = Magasin.ajouter("receptions", {
      tourneeId, benneId, pressoirId: p.id, dateReception: maintenant(), poids: Number(d.poids),
      qualite: d.qualite, etatSanitaire: d.etatSanitaire, tauxImpuretes: Number(d.tauxImpuretes),
      conforme: !nonConforme(), commentaire: nonConforme() ? d.commentaire.trim() : ""
    });
    Magasin.modifier("pressoirs", p.id, { capaciteDisponibleKg: Number(d.capacite) });
    if (nonConforme()) {         // A2 : le responsable de collecte est prévenu
      notifierProfil("ResponsableCollecte", `Réception NON CONFORME au ${p.nom} (tournée n°${tourneeId}, ${benne.nom}) : ${d.commentaire.trim()}`);
    }
    // Toutes les bennes reçues : la tournée est « Réceptionnée » (= TERMINEE, diagramme 3.12)
    const t = Magasin.trouver("tournees", tourneeId);
    if (t.statut === "EN_COURS" && bennesDeTournee(tourneeId).every(x => x.reception)) terminerTournee(tourneeId);
    afficherToast("Réception enregistrée", `${echapper(benne.nom)} : ${kg(d.poids)}.`);
    Espace.rafraichir();
    bonDeReception(reception.id);          // étape 8 : afficher le bon de réception
  }, form => {
    form.querySelector("#rc-nonconforme").addEventListener("change", () => { form.querySelector("#bloc-commentaire").hidden = !nonConforme(); });
    const capacite = form.querySelector("#rc-capacite");
    let modifieeALaMain = false;
    capacite.addEventListener("input", () => { modifieeALaMain = true; });
    form.querySelector("#rc-poids").addEventListener("input", e => {
      if (!modifieeALaMain) capacite.value = Math.max(0, p.capaciteDisponibleKg - Number(e.target.value || 0));
    });
  });
}

function modifierCapacite(u) {
  const p = monPressoir(u);
  ouvrirFormulaire("Capacité de traitement", `
    <div class="champ"><label for="cap-kg">Capacité disponible (kg) <span class="obligatoire">*</span></label>
      <input id="cap-kg" name="capacite" type="number" min="0" step="1" value="${p.capaciteDisponibleKg}"><div class="erreur-msg"></div></div>`,
  { "cap-kg": [Regles.obligatoire(), Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")] }, d => {
    Magasin.modifier("pressoirs", p.id, { capaciteDisponibleKg: Number(d.capacite) });
    afficherToast("Capacité mise à jour", `${echapper(p.nom)} : ${kg(d.capacite)} disponibles.`);
    Espace.rafraichir();
  });
}

/** Bon de réception (imprimable) — traçabilité. */
function bonDeReception(id) {
  const x = Magasin.trouver("receptions", id);
  const t = Magasin.trouver("tournees", x.tourneeId);
  const vergers = Magasin.lire("recoltes").filter(r => r.tourneeId === x.tourneeId).map(r => nomVerger(r.vergerId));
  const fenetre = ouvrirFenetre(`Bon de réception n°${x.id}`, `
    <table class="tableau" style="font-size:.9rem">
      <tr><th>Pressoir</th><td>${echapper(Magasin.trouver("pressoirs", x.pressoirId)?.nom ?? "—")}</td></tr>
      <tr><th>Date et heure</th><td>${formaterDate(x.dateReception)}</td></tr>
      <tr><th>Tournée</th><td>n°${x.tourneeId} du ${formaterDate(t.date)} — chef d'équipe ${echapper(nomUtilisateur(t.chefEquipeId))}</td></tr>
      <tr><th>Vergers</th><td>${vergers.map(echapper).join(", ") || "—"}</td></tr>
      <tr><th>Benne</th><td>${echapper(Magasin.trouver("ressources", x.benneId)?.nom ?? "—")}</td></tr>
      <tr><th>Poids net</th><td><strong>${kg(x.poids)}</strong></td></tr>
      <tr><th>Qualité</th><td>${echapper(x.qualite)}${x.etatSanitaire ? ` · ${echapper(x.etatSanitaire)}` : ""}${x.tauxImpuretes !== undefined ? ` · impuretés ${x.tauxImpuretes} %` : ""}</td></tr>
      <tr><th>Conformité</th><td>${x.conforme === false ? `Non conforme — ${echapper(x.commentaire)}` : "Conforme"}</td></tr>
    </table>`, `<button class="btn btn-secondaire" data-imprimer><i data-lucide="printer"></i>Imprimer</button>`);
  fenetre.querySelector("[data-imprimer]").addEventListener("click", () => window.print());
}
