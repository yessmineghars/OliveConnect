/* =====================================================================
   OliveConnect — Espace Responsable du pressoir
   Cas 2.4.15 « Enregistrer les informations d'une réception d'olives »
   Classe frontière IHM_Reception ; classe ReceptionOlives.
   Association ResponsablePressoir → Pressoir (⚠ ajoutée) : utilisateur.pressoirId.
   Étape 5 : API /api/receptions/… (GestionnaireReceptions). Le serveur vérifie que
   la tournée va vers MON pressoir, que la benne en fait partie et n'est pas déjà reçue,
   met à jour la capacité et termine la tournée quand toutes les bennes sont reçues.
   ===================================================================== */

const CATEGORIES = ["Extra", "Première", "Seconde"];
const ETATS_SANITAIRES = ["Sain", "Légèrement abîmé", "Abîmé"];

const lireMonPressoir = () => Api.lire("/api/receptions/mon-pressoir");

/** Détail d'une tournée : récoltes, bennes et leur réception (GET /api/tournees/{id}). */
const lireDetail = id => Api.lire(`/api/tournees/${id}`);

/** Tournées EN_COURS ou TERMINEE vers mon pressoir, avec leur détail (pour la recherche A1). */
async function tourneesVersMonPressoir(pressoirId) {
  const [avenir, historique] = await Promise.all([Api.lire("/api/tournees?vue=avenir"), Api.lire("/api/tournees?vue=historique")]);
  const miennes = [...avenir, ...historique].filter(t => t.pressoirId === pressoirId && ["EN_COURS", "TERMINEE"].includes(t.statut));
  return Promise.all(miennes.map(t => lireDetail(t.id)));
}

Espace.enregistrer("accueil", {
  async resume(zone) {
    const [p, attendues, receptions] = await Promise.all([lireMonPressoir(), Api.lire("/api/receptions/attendues"), Api.lire("/api/receptions")]);
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${kg(p.capaciteDisponibleKg)}</div><div class="libelle">Capacité disponible (${echapper(p.nom)})</div></div>
      <div class="tuile"><div class="valeur">${attendues.length}</div><div class="libelle">Tournées attendues</div></div>
      <div class="tuile"><div class="valeur">${receptions.filter(x => x.dateReception.startsWith(aujourdhui())).length}</div><div class="libelle">Réceptions aujourd'hui</div></div>
      <div class="tuile"><div class="valeur">${kg(receptions.reduce((s, x) => s + x.poids, 0))}</div><div class="libelle">Total reçu</div></div>
    </div>`;
  }
});

Espace.enregistrer("receptions", {
  titre: "Réceptions",
  aide: `<ol><li>Les tournées attendues à votre pressoir s'affichent avec leurs bennes.</li>
         <li>« Réceptionner » une benne : poids net, catégorie, état sanitaire, taux d'impuretés et capacité restante du pressoir.</li>
         <li>Une benne inconnue ? Cherchez la tournée par son numéro ou par le nom de la benne.</li></ol>
         <p>Quand toutes les bennes sont reçues, la tournée passe « Terminée ». Un bon de réception est affiché.</p>`,
  async afficher(conteneur) {
    const [p, attendues, historique] = await Promise.all([lireMonPressoir(), Api.lire("/api/receptions/attendues"), Api.lire("/api/receptions")]);
    const details = await Promise.all(attendues.map(t => lireDetail(t.id)));
    // Noms des bennes de l'historique : on les trouve dans le détail des tournées concernées
    const detailsHisto = await Promise.all([...new Set(historique.map(x => x.tourneeId))].map(lireDetail));
    const nomBenne = id => detailsHisto.flatMap(d => d.bennes).find(b => b.benne.id === id)?.benne.nom ?? "—";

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
          ${details.length ? `<div class="liste-cartes">${details.map(carteTourneeAttendue).join("")}</div>` : blocVide("truck", "Aucune tournée en route vers votre pressoir.")}
        </section>

        <section>
          <h2 style="font-size:1.1rem">Historique des réceptions</h2>
          ${historique.length ? `<div class="tableau-conteneur"><table class="tableau">
            <thead><tr><th>Date</th><th>Tournée</th><th>Benne</th><th>Poids net</th><th>Qualité</th><th>Conformité</th><th></th></tr></thead>
            <tbody>${historique.map(x => `<tr>
              <td>${formaterDate(x.dateReception)}</td><td>n°${x.tourneeId}</td><td>${echapper(nomBenne(x.benneId))}</td>
              <td>${kg(x.poids)}</td><td>${echapper(x.qualite)}${x.etatSanitaire ? ` · ${echapper(x.etatSanitaire)}` : ""}</td>
              <td>${x.conforme === false ? '<span class="badge badge-rouge">Non conforme</span>' : '<span class="badge badge-vert">Conforme</span>'}</td>
              <td><button class="btn btn-contour btn-petit" data-bon="${x.id}">Bon</button></td></tr>`).join("")}</tbody></table></div>` : blocVide("scale", "Aucune réception enregistrée.")}
        </section>
      </div>`;

    brancherBoutonsReception(conteneur, p, details);
    conteneur.querySelector("#maj-capacite").addEventListener("click", () => modifierCapacite(p));
    conteneur.querySelectorAll("[data-bon]").forEach(b => b.addEventListener("click", () => bonDeReception(Number(b.dataset.bon), p)));

    // A1 : recherche d'une tournée par son numéro ou par le nom d'une benne
    let candidates = null;               // chargées au premier caractère tapé
    const recherche = conteneur.querySelector("#recherche");
    recherche.addEventListener("input", async () => {
      const texte = recherche.value.trim().toLowerCase();
      const zone = conteneur.querySelector("#resultats-recherche");
      if (!texte) { zone.innerHTML = ""; return; }
      candidates ??= await tourneesVersMonPressoir(p.id);
      const trouvees = candidates.filter(d => String(d.tournee.id) === texte.replace(/^n°?\s*/, "")
        || d.bennes.some(x => x.benne.nom.toLowerCase().includes(texte)));
      zone.innerHTML = trouvees.length ? `<div class="liste-cartes">${trouvees.map(carteTourneeAttendue).join("")}</div>`
        : '<p class="aide-champ">Aucune tournée en cours ou terminée ne correspond.</p>';
      brancherBoutonsReception(zone, p, trouvees);
      if (window.lucide) lucide.createIcons();
    });
  }
});

function carteTourneeAttendue(d) {
  const t = d.tournee;
  const recolte = d.recoltes.reduce((s, r) => s + r.quantiteRecoltee, 0);
  return `<article class="carte-ui">
    <div class="element-liste"><h3>Tournée n°${t.id} — ${formaterDate(t.date)}</h3>${badgeStatut(STATUT_TOURNEE, t.statut)}</div>
    <div class="aide-champ">Chef d'équipe : ${echapper(nomUtilisateur(t.chefEquipeId))} · Récolté annoncé : ${kg(recolte)}
      ${t.etapeCourante ? ` · ${echapper(t.etapeCourante)}` : ""}</div>
    ${d.bennes.length === 0 ? "<p>Aucune benne affectée.</p>" : d.bennes.map(({ benne, reception }) => `
      <div class="element-liste" style="border-top:1px solid var(--bordure);padding:.5rem 0;margin-top:.5rem">
        <span><strong>${echapper(benne.nom)}</strong> (capacité ${kg(benne.capaciteKg)})</span>
        ${reception ? `<span class="badge badge-vert">Reçue : ${kg(reception.poids)}</span>`
          : `<button class="btn btn-principal btn-petit" data-receptionner="${t.id}:${benne.id}"><i data-lucide="scale"></i>Réceptionner</button>`}
      </div>`).join("")}
  </article>`;
}

function brancherBoutonsReception(zone, p, details) {
  zone.querySelectorAll("[data-receptionner]").forEach(b => b.addEventListener("click", () => {
    const [tourneeId, benneId] = b.dataset.receptionner.split(":").map(Number);
    const benne = details.find(d => d.tournee.id === tourneeId).bennes.find(x => x.benne.id === benneId).benne;
    formulaireReception(p, tourneeId, benne);
  }));
}

function formulaireReception(p, tourneeId, benne) {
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
  }, async d => {
    // A2 (non conforme → responsable de collecte prévenu) et fin de tournée : faits par le serveur
    let reception;
    try {
      reception = await Api.envoyer("/api/receptions", {
        tourneeId, benneId: benne.id, poids: Number(d.poids), qualite: d.qualite, etatSanitaire: d.etatSanitaire,
        tauxImpuretes: Number(d.tauxImpuretes), conforme: !nonConforme(),
        commentaire: nonConforme() ? d.commentaire.trim() : "", nouvelleCapaciteKg: Number(d.capacite)
      });
    } catch (e) { return e.message; }
    afficherToast("Réception enregistrée", `${echapper(benne.nom)} : ${kg(d.poids)}.`);
    Espace.rafraichir();
    bonDeReception(reception.id, p);          // afficher le bon de réception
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

function modifierCapacite(p) {
  ouvrirFormulaire("Capacité de traitement", `
    <div class="champ"><label for="cap-kg">Capacité disponible (kg) <span class="obligatoire">*</span></label>
      <input id="cap-kg" name="capacite" type="number" min="0" step="1" value="${p.capaciteDisponibleKg}"><div class="erreur-msg"></div></div>`,
  { "cap-kg": [Regles.obligatoire(), Regles.motif(/^\d+$/, "Nombre entier positif ou nul.")] }, async d => {
    try {
      await Api.modifier("/api/receptions/capacite", { capaciteKg: Number(d.capacite) });
    } catch (e) { return e.message; }
    afficherToast("Capacité mise à jour", `${echapper(p.nom)} : ${kg(d.capacite)} disponibles.`);
    Espace.rafraichir();
  });
}

/** Bon de réception (imprimable) — traçabilité. GET /api/receptions/{id} + détail de la tournée. */
async function bonDeReception(id, p) {
  const x = await Api.lire(`/api/receptions/${id}`);
  const d = await lireDetail(x.tourneeId);
  const benne = d.bennes.find(b => b.benne.id === x.benneId)?.benne;
  const fenetre = ouvrirFenetre(`Bon de réception n°${x.id}`, `
    <table class="tableau" style="font-size:.9rem">
      <tr><th>Pressoir</th><td>${echapper(p.nom)}</td></tr>
      <tr><th>Date et heure</th><td>${formaterDate(x.dateReception)}</td></tr>
      <tr><th>Tournée</th><td>n°${x.tourneeId} du ${formaterDate(d.tournee.date)} — chef d'équipe ${echapper(nomUtilisateur(d.tournee.chefEquipeId))}</td></tr>
      <tr><th>Vergers</th><td>${d.recoltes.map(r => echapper(nomVerger(r.vergerId))).join(", ") || "—"}</td></tr>
      <tr><th>Benne</th><td>${echapper(benne?.nom ?? "—")}</td></tr>
      <tr><th>Poids net</th><td><strong>${kg(x.poids)}</strong></td></tr>
      <tr><th>Qualité</th><td>${echapper(x.qualite)}${x.etatSanitaire ? ` · ${echapper(x.etatSanitaire)}` : ""} · impuretés ${x.tauxImpuretes} %</td></tr>
      <tr><th>Conformité</th><td>${x.conforme === false ? `Non conforme — ${echapper(x.commentaire)}` : "Conforme"}</td></tr>
    </table>`, `<button class="btn btn-secondaire" data-imprimer><i data-lucide="printer"></i>Imprimer</button>`);
  fenetre.querySelector("[data-imprimer]").addEventListener("click", () => window.print());
}
