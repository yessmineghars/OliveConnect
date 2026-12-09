/* =====================================================================
   OliveConnect — Espace Responsable de collecte
   Cas d'utilisation du rapport :
     2.4.8  Gérer les demandes de récolte   → vue « demandes »
     2.4.12 Traiter une alerte              → vue « alertes »
     2.4.10 Planifier une tournée (+ 2.4.11) → vue « planifier »  (IHM_Planification)
     2.4.9  Gérer les récoltes (tournées)   → vue « tournees »
            Carte des vergers               → vue « carte »
            Tableau de bord                 → vue « indicateurs » (js/indicateurs.js)
   Étape 5 : les données viennent du serveur ; les règles (transitions,
   disponibilités, capacité, météo) sont appliquées par le serveur Java
   (GestionnaireDemandes, GestionnaireSignalements…). L'écran affiche ses réponses.
   ===================================================================== */

/** Ordre d'affichage des demandes : urgentes d'abord, puis par date souhaitée. */
const parPriorite = (a, b) => (b.prioritaire - a.prioritaire) || a.dateSouhaitee.localeCompare(b.dateSouhaitee);

/** Badge de maturité d'un verger (connu grâce à chargerNoms, dans espace.js). */
function badgeMaturite(vergerId) {
  const v = vergerConnu(vergerId);
  return v ? `<span class="badge badge-${v.niveauMaturite}">${NIVEAU_MAT[v.niveauMaturite].libelle}</span>` : "—";
}

/* =====================================================================
   Accueil : résumé chiffré
   ===================================================================== */
Espace.enregistrer("accueil", {
  async resume(zone) {
    const [demandes, modifs, alertes, tournees] = await Promise.all([
      Api.lire("/api/demandes"), Api.lire("/api/demandes-modification"),
      Api.lire("/api/alertes"), Api.lire("/api/tournees?vue=avenir")]);
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${demandes.length}</div><div class="libelle">Demandes en attente (dont ${demandes.filter(r => r.prioritaire).length} urgente(s))</div></div>
      <div class="tuile"><div class="valeur">${modifs.length}</div><div class="libelle">Demandes de modification / annulation</div></div>
      <div class="tuile"><div class="valeur">${alertes.filter(s => s.statut === "NOUVELLE").length}</div><div class="libelle">Nouvelles alertes</div></div>
      <div class="tuile"><div class="valeur">${tournees.filter(t => t.date === aujourdhui()).length}</div><div class="libelle">Tournées aujourd'hui</div></div>
    </div>`;
  }
});

/* =====================================================================
   2.4.8 Gérer les demandes de récolte
   ===================================================================== */
let ongletDemandes = "recoltes";

Espace.enregistrer("demandes", {
  titre: "Demandes de récolte",
  aide: `<p>Les demandes en attente, <strong>les urgentes en tête</strong> (bordure rouge), avec la maturité connue du verger.</p>
         <ul><li><strong>Accepter</strong> : la récolte devient « Validée » et pourra être intégrée à une tournée.</li>
         <li><strong>Refuser</strong> : le motif est obligatoire. L'agriculteur est prévenu dans les deux cas.</li>
         <li>L'onglet « Modifications / annulations » montre les anciennes et les nouvelles valeurs demandées.</li></ul>`,
  async afficher(conteneur) {
    // GET /api/demandes : le serveur renvoie déjà les urgentes d'abord
    const [enAttente, modifs] = await Promise.all([Api.lire("/api/demandes"), Api.lire("/api/demandes-modification")]);
    conteneur.innerHTML = `
      <div class="onglets" role="tablist">
        <button role="tab" data-onglet="recoltes" aria-selected="${ongletDemandes === "recoltes"}">Nouvelles demandes (${enAttente.length})</button>
        <button role="tab" data-onglet="modifs" aria-selected="${ongletDemandes === "modifs"}">Modifications / annulations (${modifs.length})</button>
      </div>
      <div id="zone-onglet"></div>`;
    conteneur.querySelectorAll("[data-onglet]").forEach(b => b.addEventListener("click", () => {
      ongletDemandes = b.dataset.onglet; Espace.rafraichir();
    }));
    const zone = conteneur.querySelector("#zone-onglet");
    if (ongletDemandes === "recoltes") afficherNouvellesDemandes(zone, enAttente);
    else await afficherDemandesModification(zone, modifs);
  }
});

function afficherNouvellesDemandes(zone, demandes) {
  if (demandes.length === 0) { zone.innerHTML = blocVide("inbox", "Aucune demande en attente."); return; }
  zone.innerHTML = `<div class="tableau-conteneur"><table class="tableau">
    <caption class="visuellement-cache">Demandes de récolte en attente</caption>
    <thead><tr><th>Verger</th><th>Agriculteur</th><th>Type</th><th>Quantité</th><th>Date souhaitée</th><th>Maturité</th><th>Actions</th></tr></thead>
    <tbody>${demandes.map(r => `<tr class="${r.prioritaire ? "prioritaire" : ""}">
        <td><strong>${echapper(nomVerger(r.vergerId))}</strong><br><span class="aide-champ">${echapper(r.variete)}</span></td>
        <td>${echapper(nomUtilisateur(r.agriculteurId))}</td>
        <td>${badgeStatut(TYPE_RECOLTE, r.type)}${r.motifUrgence ? `<br><span class="aide-champ">${echapper(r.motifUrgence)}</span>` : ""}</td>
        <td>${kg(r.quantiteEstimee)}</td>
        <td>${formaterDate(r.dateSouhaitee)}</td>
        <td>${badgeMaturite(r.vergerId)}</td>
        <td><div class="actions">
          <button class="btn btn-principal btn-petit" data-accepter="${r.id}">Accepter</button>
          <button class="btn btn-contour btn-petit" data-refuser="${r.id}">Refuser</button>
        </div></td></tr>`).join("")}</tbody></table></div>`;
  zone.querySelectorAll("[data-accepter]").forEach(b => b.addEventListener("click", () => accepterDemande(demandes.find(r => r.id === Number(b.dataset.accepter)))));
  zone.querySelectorAll("[data-refuser]").forEach(b => b.addEventListener("click", () => refuserDemande(demandes.find(r => r.id === Number(b.dataset.refuser)))));
}

/** E2 (demande annulée entre-temps…) : le serveur refuse avec un message, affiché par tenter(). */
async function accepterDemande(r) {
  const ok = await tenter(() => Api.envoyer(`/api/demandes/${r.id}/acceptation`), "Demande déjà traitée");
  if (ok) afficherToast("Demande acceptée", `${echapper(nomVerger(r.vergerId))} peut maintenant être planifié.`);
  Espace.rafraichir();
}

function refuserDemande(r) {
  ouvrirFormulaire("Refuser la demande", `
    <p>Demande du verger <strong>${echapper(nomVerger(r.vergerId))}</strong> (${kg(r.quantiteEstimee)}).</p>
    <div class="champ"><label for="refus-motif">Motif du refus <span class="obligatoire">*</span></label>
      <textarea id="refus-motif" name="motif" rows="3"></textarea><div class="erreur-msg"></div></div>`,
  { "refus-motif": [Regles.obligatoire("Le motif du refus est obligatoire.")] },        // E1
  async d => {
    try {
      await Api.envoyer(`/api/demandes/${r.id}/refus`, { motif: d.motif.trim() });
    } catch (e) { return e.message; }
    afficherToast("Demande refusée", "L'agriculteur a été prévenu.");
    Espace.rafraichir();
  });
}

/* ---------- A2 : demandes de modification / d'annulation ---------- */
async function afficherDemandesModification(zone, demandes) {
  if (demandes.length === 0) { zone.innerHTML = blocVide("inbox", "Aucune demande de modification ou d'annulation."); return; }
  // Les récoltes concernées (anciennes valeurs) : GET /api/recoltes/{id}
  const recoltes = await Promise.all(demandes.map(dm => Api.lire(`/api/recoltes/${dm.recolteId}`)));
  zone.innerHTML = `<div class="liste-cartes">${demandes.map((dm, i) => {
    const r = recoltes[i];
    const comparaison = dm.type === "ANNULATION" ? "<p><strong>Annulation demandée</strong></p>" : `
      <table class="tableau" style="font-size:.88rem;margin:.5rem 0">
        <thead><tr><th></th><th>Ancienne valeur</th><th>Nouvelle valeur</th></tr></thead>
        <tbody>
          <tr><td>Date</td><td>${formaterDate(r.dateSouhaitee)}</td><td>${dm.nouvelleDate ? formaterDate(dm.nouvelleDate) : "inchangée"}</td></tr>
          <tr><td>Quantité</td><td>${kg(r.quantiteEstimee)}</td><td>${dm.nouvelleQuantite ? kg(dm.nouvelleQuantite) : "inchangée"}</td></tr>
        </tbody></table>`;
    return `<article class="carte-ui">
      <div class="element-liste">
        <h3>${echapper(nomVerger(r.vergerId))} — ${dm.type === "ANNULATION" ? "Annulation" : "Modification"}</h3>
        ${badgeStatut(STATUT_RECOLTE, r.statut)}
      </div>
      <div class="aide-champ">Demandée le ${formaterDate(dm.dateDemande)} par ${echapper(nomUtilisateur(dm.agriculteurId))}
        ${r.tourneeId ? ` · tournée n°${r.tourneeId}` : ""}</div>
      ${comparaison}
      <p style="margin:.25rem 0 .75rem">Motif : ${echapper(dm.motif)}</p>
      <div class="ligne-boutons">
        <button class="btn btn-principal btn-petit" data-accepter-modif="${dm.id}">Accepter</button>
        <button class="btn btn-contour btn-petit" data-refuser-modif="${dm.id}">Refuser</button>
      </div></article>`;
  }).join("")}</div>`;
  zone.querySelectorAll("[data-accepter-modif]").forEach(b => b.addEventListener("click", () => accepterDemandeModification(Number(b.dataset.accepterModif))));
  zone.querySelectorAll("[data-refuser-modif]").forEach(b => b.addEventListener("click", () => refuserDemandeModification(Number(b.dataset.refuserModif))));
}

/** Le serveur revérifie la règle : si la tournée a démarré entre-temps, la demande est refusée automatiquement. */
async function accepterDemandeModification(id) {
  const dm = await tenter(() => Api.envoyer(`/api/demandes-modification/${id}/acceptation`));
  if (dm?.statut === "ACCEPTEE") afficherToast("Demande acceptée", "La récolte a été mise à jour et l'agriculteur prévenu.");
  if (dm?.statut === "REFUSEE") afficherToast("Demande impossible", `Refusée automatiquement : ${echapper(dm.motifRefus)}`, "erreur");
  Espace.rafraichir();
}

function refuserDemandeModification(id) {
  ouvrirFormulaire("Refuser la demande", `
    <div class="champ"><label for="refus-modif">Motif du refus <span class="obligatoire">*</span></label>
      <textarea id="refus-modif" name="motif" rows="3"></textarea><div class="erreur-msg"></div></div>`,
  { "refus-modif": [Regles.obligatoire("Le motif du refus est obligatoire.")] }, async d => {
    try {
      await Api.envoyer(`/api/demandes-modification/${id}/refus`, { motif: d.motif.trim() });
    } catch (e) { return e.message; }
    afficherToast("Demande refusée", "L'agriculteur a été prévenu.");
    Espace.rafraichir();
  });
}

/* =====================================================================
   2.4.12 Traiter une alerte
   ===================================================================== */
const DECISIONS_ALERTE = {
  RECOLTE_URGENTE: "Programmer une récolte urgente",
  INTERVENTION: "Intervention / traitement effectué",
  PRECISION: "Demander des précisions à l'agriculteur",
  REJET: "Rejeter l'alerte"
};

/** Alertes à mettre en évidence : maturité optimale ou gravité élevée. */
const alerteImportante = s => s.type === "Maturité optimale" || s.gravite === "Élevée";
const alerteOuverte = s => ["NOUVELLE", "EN_COURS"].includes(s.statut);

Espace.enregistrer("alertes", {
  titre: "Alertes terrain",
  aide: `<p>Les alertes envoyées par les agriculteurs, les plus récentes d'abord, avec leur position sur la carte.
         Les alertes de maturité optimale ou de gravité élevée ont une bordure rouge.</p>
         <ol><li>« Prendre en charge » : l'alerte passe « En cours » et vous est attribuée.</li>
         <li>« Saisir la décision » : récolte urgente, intervention, demande de précisions ou rejet, avec un commentaire.</li></ol>`,
  async afficher(conteneur) {
    const alertes = (await Api.lire("/api/alertes"))
      .sort((a, b) => b.dateSignalement.localeCompare(a.dateSignalement) || a.type.localeCompare(b.type));
    conteneur.innerHTML = `
      <div class="pile">
        <div id="carte-alertes" class="carte-geo" style="min-height:300px"></div>
        ${alertes.length === 0 ? blocVide("siren", "Aucune alerte.") : `<div class="liste-cartes">${alertes.map(s => `
          <article class="carte-ui element-liste" style="${alerteImportante(s) && alerteOuverte(s) ? "box-shadow:inset 4px 0 0 var(--erreur),var(--ombre)" : ""}">
            <div style="flex:1;min-width:220px">
              <h3>${echapper(s.type)} — ${echapper(nomVerger(s.vergerId))}</h3>
              <div class="details"><span>${formaterDate(s.dateSignalement)}</span><span>Gravité : ${echapper(s.gravite ?? "—")}</span>
                <span>${echapper(nomUtilisateur(s.agriculteurId))}</span>${s.photo ? "<span>📷 photo</span>" : ""}</div>
            </div>
            <div class="ligne-boutons" style="align-items:center">${badgeStatut(STATUT_SIGNALEMENT, s.statut)}
              <button class="btn btn-contour btn-petit" data-alerte="${s.id}">Détails</button></div>
          </article>`).join("")}</div>`}
      </div>`;

    if (typeof L !== "undefined") {
      const carte = creerFondDeCarte("carte-alertes", { satellite: true });
      const groupe = L.featureGroup().addTo(carte);
      alertes.forEach(s => L.circleMarker([s.latitude, s.longitude], {
        radius: 9, weight: 2, color: "#fff",
        fillColor: alerteOuverte(s) ? "#9B2C2C" : "#5F6368", fillOpacity: .9
      }).bindPopup(`<h4>${echapper(s.type)}</h4>${echapper(nomVerger(s.vergerId))}<br>${badgeStatut(STATUT_SIGNALEMENT, s.statut)}`).addTo(groupe));
      if (alertes.length) carte.fitBounds(groupe.getBounds(), { padding: [40, 40], maxZoom: 12 });
    } else conteneur.querySelector("#carte-alertes").hidden = true;

    conteneur.querySelectorAll("[data-alerte]").forEach(b => b.addEventListener("click", () => detailAlerte(Number(b.dataset.alerte))));
  }
});

async function detailAlerte(id) {
  const moi = Espace.utilisateur();
  const [s, historique] = await Promise.all([Api.lire(`/api/alertes/${id}`), Api.lire(`/api/alertes/${id}/historique`)]);
  const priseParAutre = s.statut === "EN_COURS" && s.responsableId && s.responsableId !== moi.id;   // E1
  let boutons = "";
  if (s.statut === "NOUVELLE") boutons = `<button class="btn btn-principal" data-prendre>Prendre en charge</button>`;
  if (s.statut === "EN_COURS" && !priseParAutre) boutons = `<button class="btn btn-principal" data-decider>Saisir la décision</button>`;

  const fenetre = ouvrirFenetre(`${echapper(s.type)} — ${echapper(nomVerger(s.vergerId))}`, `
    <p>${badgeStatut(STATUT_SIGNALEMENT, s.statut)} · ${formaterDate(s.dateSignalement)} · Gravité : ${echapper(s.gravite ?? "—")}<br>
       Agriculteur : ${echapper(nomUtilisateur(s.agriculteurId))} · Position : ${s.latitude}, ${s.longitude}</p>
    <p>${echapper(s.description)}</p>
    ${s.photo ? `<img src="${s.photo}" alt="Photo jointe à l'alerte" style="width:100%;max-height:260px;object-fit:cover;border-radius:var(--rayon-petit)">` : ""}
    ${priseParAutre ? `<p class="message-erreur-global">Alerte prise en charge par ${echapper(nomUtilisateur(s.responsableId))} : lecture seule.</p>` : ""}
    ${s.decision ? `<p><strong>Décision :</strong> ${echapper(DECISIONS_ALERTE[s.decision] ?? s.decision)}</p>` : ""}
    <h3 style="font-size:1rem;margin-top:1rem">Historique</h3>
    ${historique.length ? `<ul>${historique.map(x => `<li>${formaterDate(x.date)} — ${echapper(x.commentaire)}</li>`).join("")}</ul>` : "<p>Aucun traitement pour le moment.</p>"}`,
    boutons);

  fenetre.querySelector("[data-prendre]")?.addEventListener("click", async () => {
    fenetre.close();
    if (await tenter(() => Api.envoyer(`/api/alertes/${id}/prise-en-charge`))) {
      afficherToast("Alerte prise en charge", "Analysez la situation puis saisissez votre décision.");
      detailAlerte(id);
    }
    Espace.rafraichir();
  });
  fenetre.querySelector("[data-decider]")?.addEventListener("click", () => { fenetre.close(); deciderAlerte(s); });
}

function deciderAlerte(s) {
  const champs = `
    <div class="champ"><label for="dec-type">Décision <span class="obligatoire">*</span></label>
      <select id="dec-type" name="decision"><option value="">— Choisir —</option>
        ${options(Object.entries(DECISIONS_ALERTE))}</select><div class="erreur-msg"></div></div>
    <div class="champ" id="bloc-qte" hidden><label for="dec-qte">Quantité estimée de la récolte urgente (kg) <span class="obligatoire">*</span></label>
      <input id="dec-qte" name="quantite" type="number" min="1"><div class="erreur-msg"></div></div>
    <div class="champ"><label for="dec-commentaire">Commentaire <span class="obligatoire">*</span></label>
      <textarea id="dec-commentaire" name="commentaire" rows="3"></textarea><div class="erreur-msg"></div></div>
    <label class="case-a-cocher"><input type="checkbox" id="dec-notifier" name="notifier" checked> Envoyer une notification à l'agriculteur</label>`;
  const estUrgente = () => document.getElementById("dec-type").value === "RECOLTE_URGENTE";

  ouvrirFormulaire("Décision sur l'alerte", champs, {
    "dec-type": [Regles.obligatoire("Choisissez une décision.")],                 // E2
    "dec-qte": [v => (estUrgente() && !v ? "Indiquez la quantité estimée." : null), nombrePositif("Quantité supérieure à 0.")],
    "dec-commentaire": [Regles.obligatoire("Le commentaire est obligatoire.")]
  }, async d => {
    // A1 (récolte urgente créée), A2 (précisions : l'alerte reste « En cours »), rejet… : tout est fait par le serveur
    try {
      await Api.envoyer(`/api/alertes/${s.id}/decision`, {
        decision: d.decision, commentaire: d.commentaire.trim(),
        quantiteKg: d.decision === "RECOLTE_URGENTE" ? Number(d.quantite) : null,
        notifier: Boolean(d.notifier)
      });
    } catch (e) { return e.message; }
    afficherToast(d.decision === "PRECISION" ? "Demande de précision envoyée" : "Alerte traitée",
      d.decision === "PRECISION" ? "L'alerte reste en cours." : "La décision a été enregistrée dans l'historique.");
    Espace.rafraichir();
  }, form => {
    form.querySelector("#dec-type").addEventListener("change", () => { form.querySelector("#bloc-qte").hidden = !estUrgente(); });
  });
}

/* =====================================================================
   2.4.10 Planifier une tournée — classe frontière IHM_Planification
   (sert aussi à MODIFIER une tournée planifiée, fiche 2.4.9)
   ===================================================================== */
let tourneeEnModification = null;

Espace.enregistrer("planifier", {
  titre: "Planifier une tournée",
  aide: `<ol><li>Cochez les récoltes acceptées à regrouper (urgentes en tête).</li>
         <li>Choisissez la date, le créneau et le chef d'équipe : le serveur vérifie la maturité, la météo et la capacité du pressoir.</li>
         <li>Cochez les ouvriers, tracteurs et bennes <strong>disponibles à cette date</strong>.</li>
         <li>Choisissez le pressoir puis confirmez. Vous pouvez prévenir les agriculteurs.</li></ol>
         <p>Les conflits (ressource déjà prise, pressoir saturé, pluie) sont signalés en rouge ou en orange.</p>`,
  async afficher(conteneur) {
    const id = tourneeEnModification;
    tourneeEnModification = null;
    // Modification : la tournée, ses récoltes et ses ressources actuelles (GET /api/tournees/{id})
    const detail = id ? await Api.lire(`/api/tournees/${id}`) : null;
    const [validees, pressoirs] = await Promise.all([Api.lire("/api/recoltes?statut=VALIDEE"), Api.lire("/api/pressoirs")]);
    await formulaireTournee(conteneur, detail, [...(detail?.recoltes ?? []), ...validees].sort(parPriorite), pressoirs);
  }
});

async function formulaireTournee(conteneur, detail, recoltes, pressoirs) {
  const tournee = detail?.tournee ?? null;
  const idIgnore = tournee?.id ?? null;
  if (recoltes.length === 0) {           // E3
    conteneur.innerHTML = `<div class="carte-ui vide"><i data-lucide="inbox"></i>
      <p>Aucune demande de récolte acceptée à planifier.</p><a class="btn btn-principal" href="#demandes">Voir les demandes</a></div>`;
    return;
  }
  const chefs = [...Noms.personnes.values()].filter(x => x.profil === "ChefEquipe" && x.actif);
  let preselection = new Set((detail?.ressources ?? []).map(r => r.id));    // ressources déjà affectées
  const dateInitiale = tournee?.date ?? recoltes[0].dateSouhaitee;

  conteneur.innerHTML = `
    ${tournee ? `<p class="message-erreur-global" style="background:var(--olive-clair);color:var(--olive-fonce)">
      Modification de la tournée n°${tournee.id} du ${formaterDate(tournee.date)}</p>` : ""}
    <form id="form-tournee" class="pile">
      <section class="carte-ui">
        <h2 style="font-size:1.1rem">1. Récoltes à regrouper</h2>
        <div class="tableau-conteneur" style="box-shadow:none"><table class="tableau">
          <thead><tr><th></th><th>Verger</th><th>Type</th><th>Quantité</th><th>Souhaitée le</th><th>Maturité</th></tr></thead>
          <tbody>${recoltes.map(r => `<tr class="${r.prioritaire ? "prioritaire" : ""}">
              <td><input type="checkbox" name="recolte" value="${r.id}" aria-label="${echapper(nomVerger(r.vergerId))}" ${tournee && r.tourneeId === tournee.id ? "checked" : ""}></td>
              <td><strong>${echapper(nomVerger(r.vergerId))}</strong><br><span class="aide-champ">${echapper(vergerConnu(r.vergerId)?.localisation ?? "")}</span></td>
              <td>${badgeStatut(TYPE_RECOLTE, r.type)}</td><td>${kg(r.quantiteEstimee)}</td><td>${formaterDate(r.dateSouhaitee)}</td>
              <td>${badgeMaturite(r.vergerId)}</td></tr>`).join("")}</tbody></table></div>
      </section>

      <section class="carte-ui">
        <h2 style="font-size:1.1rem">2. Date, créneau et équipe</h2>
        <div class="grille-form">
          <div class="champ"><label for="t-date">Date <span class="obligatoire">*</span></label>
            <input id="t-date" name="date" type="date" min="${aujourdhui()}" value="${dateInitiale < aujourdhui() ? aujourdhui() : dateInitiale}"><div class="erreur-msg"></div></div>
          <div class="champ"><label for="t-creneau">Créneau <span class="obligatoire">*</span></label>
            <select id="t-creneau" name="creneau">${options(Object.entries(CRENEAUX), tournee?.creneau ?? 1)}</select><div class="erreur-msg"></div></div>
          <div class="champ"><label for="t-chef">Chef d'équipe <span class="obligatoire">*</span></label>
            <select id="t-chef" name="chefEquipeId"><option value="">— Choisir —</option>${options(chefs.map(c => [c.id, `${c.prenom} ${c.nom}`]), tournee?.chefEquipeId)}</select><div class="erreur-msg"></div></div>
        </div>
        <div id="verifications" aria-live="polite"></div>
      </section>

      <section class="carte-ui">
        <h2 style="font-size:1.1rem">3. Ressources disponibles à cette date</h2>
        <div id="ressources"></div>
        <div id="verif-ressources" aria-live="polite"></div>
      </section>

      <section class="carte-ui">
        <h2 style="font-size:1.1rem">4. Pressoir de destination</h2>
        <div class="champ"><label for="t-pressoir">Pressoir <span class="obligatoire">*</span></label>
          <select id="t-pressoir" name="pressoirId"></select><div class="erreur-msg"></div></div>
        <div id="verif-pressoir" aria-live="polite"></div>
        ${tournee ? "" : `<label class="case-a-cocher"><input type="checkbox" name="notifier" checked> Notifier les agriculteurs concernés</label>`}
        <button type="submit" class="btn btn-principal" style="margin-top:1rem"><i data-lucide="calendar-check"></i>${tournee ? "Enregistrer la modification" : "Confirmer la planification"}</button>
      </section>
    </form>`;

  const form = conteneur.querySelector("#form-tournee");
  const champDate = form.querySelector("#t-date");
  const selectPressoir = form.querySelector("#t-pressoir");
  const idsCoches = nom => [...form.querySelectorAll(`[name="${nom}"]:checked`)].map(c => Number(c.value));
  const ligne = (ok, texte, avertissement = false) =>
    `<div style="margin:.3rem 0;color:${ok ? "var(--olive-fonce)" : avertissement ? "#8A5A00" : "var(--erreur)"}">${ok ? "✓" : avertissement ? "⚠" : "✗"} ${texte}</div>`;
  const suffixe = idIgnore ? `&tourneeIgnoree=${idIgnore}` : "";

  /* --- Ressources : le serveur dit lesquelles sont libres à la date (GET /api/tournees/ressources) --- */
  async function afficherRessources() {
    const zone = form.querySelector("#ressources");
    const date = champDate.value;
    if (!date) { zone.innerHTML = "<p>Choisissez d'abord une date.</p>"; return; }
    const dejaCochees = new Set([...idsCoches("ressource"), ...preselection]);
    preselection = new Set();          // la présélection ne sert qu'au premier affichage
    const etats = await Api.lire(`/api/tournees/ressources?date=${date}${suffixe}`);
    const groupes = [["Ouvrier", "Ouvriers"], ["Tracteur", "Tracteurs"], ["Benne", "Bennes"]];
    zone.innerHTML = `<div class="grille grille-3">${groupes.map(([type, titre]) => `
      <fieldset style="border:1px solid var(--bordure);border-radius:var(--rayon-petit);padding:.75rem">
        <legend style="font-weight:600;padding:0 .3rem">${titre}</legend>
        ${etats.filter(e => e.ressource.type === type).map(({ ressource: r, raison }) => `
          <label class="case-a-cocher" style="${raison ? "opacity:.55" : ""}">
            <input type="checkbox" name="ressource" value="${r.id}" ${raison ? "disabled" : ""} ${!raison && dejaCochees.has(r.id) ? "checked" : ""}>
            ${echapper(r.nom)}${r.capaciteKg ? ` (${kg(r.capaciteKg)})` : ""}${raison ? `<br><span class="aide-champ">${echapper(raison)}</span>` : ""}</label>`).join("")}
      </fieldset>`).join("")}</div>`;
    form.querySelectorAll('[name="ressource"]').forEach(c => c.addEventListener("change", verifier));
  }

  /* --- Pressoirs avec leur capacité restante à la date (GET /api/pressoirs/{id}/capacite) --- */
  async function afficherPressoirs() {
    const choisi = selectPressoir.value || tournee?.pressoirId || "";
    const date = champDate.value;
    const restes = date ? await Promise.all(pressoirs.map(p => Api.lire(`/api/pressoirs/${p.id}/capacite?date=${date}${suffixe}`))) : [];
    selectPressoir.innerHTML = `<option value="">— Choisir —</option>` + pressoirs.map((p, i) =>
      `<option value="${p.id}" ${String(p.id) === String(choisi) ? "selected" : ""}>${echapper(p.nom)} — reste ${kg(restes[i]?.capaciteRestanteKg ?? p.capaciteDisponibleKg)}</option>`).join("");
  }

  /* --- « include » Vérifier maturité, météo, capacité + ressources : POST /api/tournees/verification --- */
  let numeroVerification = 0;
  async function verifier() {
    const zone = form.querySelector("#verifications");
    const zoneRess = form.querySelector("#verif-ressources");
    const zoneP = form.querySelector("#verif-pressoir");
    const recolteIds = idsCoches("recolte");
    if (recolteIds.length === 0 || !champDate.value) {
      zone.innerHTML = "<p class='aide-champ'>Cochez des récoltes et choisissez une date pour lancer les vérifications.</p>";
      zoneRess.innerHTML = zoneP.innerHTML = "";
      return;
    }
    const numero = ++numeroVerification;      // si l'utilisateur clique vite, seule la DERNIÈRE réponse compte
    const v = await Api.envoyer("/api/tournees/verification", {
      recolteIds, date: champDate.value, pressoirId: selectPressoir.value ? Number(selectPressoir.value) : null,
      ressourceIds: idsCoches("ressource"), tourneeIgnoree: idIgnore
    });
    if (numero !== numeroVerification) return;

    zone.innerHTML = `<h3 style="font-size:.95rem;margin-top:.5rem">Vérifications du serveur (météo simulée)</h3>
      ${ligne(true, `Quantité totale estimée : <strong>${kg(v.totalKg)}</strong>`)}
      ${v.maturite.map(m => ligne(m.suffisante, `${echapper(m.verger)} : ${NIVEAU_MAT[m.niveau].libelle}${m.suffisante ? "" : " — maturité insuffisante"}`, true)).join("")}
      ${v.meteo ? ligne(v.meteoFavorable, `Météo du ${formaterDate(v.meteo.date)} : ${echapper(v.meteo.libelle)}`, true) : ""}
      ${v.dateFavorableProposee ? `<button type="button" class="btn btn-contour btn-petit" id="autre-date">Utiliser le ${formaterDate(v.dateFavorableProposee)} (temps sec)</button>` : ""}`;
    zone.querySelector("#autre-date")?.addEventListener("click", () => { champDate.value = v.dateFavorableProposee; toutActualiser(); });

    zoneRess.innerHTML = `<div style="margin-top:.5rem">
      ${ligne(v.nbOuvriers > 0, `${v.nbOuvriers} ouvrier(s)`)}
      ${ligne(v.nbTracteurs > 0, `${v.nbTracteurs} tracteur(s)`)}
      ${ligne(v.capaciteBennesKg > 0 && v.capaciteBennesKg >= v.totalKg, `Bennes : ${kg(v.capaciteBennesKg)} pour ${kg(v.totalKg)}${v.capaciteBennesKg < v.totalKg ? " — insuffisant : ajoutez une benne, retirez un verger ou changez de date" : ""}`)}</div>`;

    // Pressoir (E2 : capacité insuffisante → le serveur propose un autre pressoir)
    if (v.capaciteRestantePressoir !== null) {
      const ok = v.capaciteRestantePressoir >= v.totalKg;
      const propose = pressoirs.find(p => p.id === v.pressoirPropose);
      zoneP.innerHTML = ligne(ok, `Capacité restante le ${formaterDate(champDate.value)} : ${kg(v.capaciteRestantePressoir)}${ok ? "" :
        ` — insuffisante${propose ? `, proposition : ${echapper(propose.nom)}` : ""}`}`);
    } else zoneP.innerHTML = "";
  }

  async function toutActualiser() {
    try {
      await Promise.all([afficherRessources(), afficherPressoirs()]);
      await verifier();
    } catch (e) { afficherToast("Vérification impossible", echapper(e.message), "erreur"); }
  }
  champDate.addEventListener("change", toutActualiser);
  selectPressoir.addEventListener("change", verifier);
  form.querySelectorAll('[name="recolte"]').forEach(c => c.addEventListener("change", verifier));
  await toutActualiser();

  brancherValidation(form, {
    "t-date": [Regles.obligatoire("Choisissez une date."), pasDansLePasse("La date ne peut pas être dans le passé.")],
    "t-chef": [Regles.obligatoire("Choisissez le chef d'équipe.")],
    "t-pressoir": [Regles.obligatoire("Choisissez le pressoir de destination.")]
  }, async d => {
    const corps = confirmer => ({
      date: d.date, creneau: Number(d.creneau), chefEquipeId: Number(d.chefEquipeId), pressoirId: Number(d.pressoirId),
      recolteIds: idsCoches("recolte"), ressourceIds: idsCoches("ressource"),
      notifierAgriculteurs: Boolean(form.querySelector('[name="notifier"]')?.checked), confirmer
    });
    // Erreurs bloquantes → message du serveur ; avertissements (A1 : pluie, maturité) → on demande de confirmer
    const t = await tenter(() => Api.avecConfirmation(
      confirmer => tournee ? Api.modifier(`/api/tournees/${tournee.id}`, corps(confirmer)) : Api.envoyer("/api/tournees", corps(confirmer)),
      "Conditions défavorables : planifier quand même ?"), "Planification impossible");
    if (!t) return;
    const quand = `le ${formaterDate(t.date)} (${CRENEAUX[t.creneau]})`;
    afficherToast(tournee ? "Tournée modifiée" : "Tournée planifiée", `Tournée n°${t.id} ${quand}.`);
    Espace.aller("tournees");
    setTimeout(() => detailTournee(t.id), 300);
  });
}

/* =====================================================================
   2.4.9 Gérer les récoltes : liste et calendrier des tournées
   ===================================================================== */
let ongletTournees = "avenir";

Espace.enregistrer("tournees", {
  titre: "Tournées",
  aide: `<p>Les tournées triées par date (« À venir » ou « Historique »).</p>
         <ul><li><strong>Détails</strong> : vergers, avancement, ressources et historique.</li>
         <li><strong>Modifier</strong> ou <strong>Annuler</strong> : seulement si la tournée est encore « Planifiée ».
         L'annulation libère les ressources et remet les récoltes « Validées ».</li></ul>`,
  async afficher(conteneur) {
    const avenir = ongletTournees === "avenir";
    // Le serveur trie déjà : à venir de la plus proche à la plus lointaine, historique du plus récent au plus ancien
    const [liste, recoltes, pressoirs] = await Promise.all([
      Api.lire(`/api/tournees?vue=${ongletTournees}`), Api.lire("/api/recoltes"), Api.lire("/api/pressoirs")]);
    conteneur.innerHTML = `
      <div class="entete-vue">
        <div class="onglets" role="tablist" style="margin:0">
          <button role="tab" data-onglet="avenir" aria-selected="${avenir}">À venir</button>
          <button role="tab" data-onglet="historique" aria-selected="${!avenir}">Historique</button>
        </div>
        <a class="btn btn-principal" href="#planifier"><i data-lucide="plus"></i>Planifier une tournée</a>
      </div>
      ${liste.length === 0 ? blocVide("route", avenir ? "Aucune tournée à venir." : "Aucune tournée dans l'historique.") : `
      <div class="tableau-conteneur"><table class="tableau">
        <caption class="visuellement-cache">Tournées</caption>
        <thead><tr><th>Date</th><th>Vergers</th><th>Poids estimé</th><th>Pressoir</th><th>Chef d'équipe</th><th>Statut</th><th>Actions</th></tr></thead>
        <tbody>${liste.map(t => {
          const vergers = recoltes.filter(r => r.tourneeId === t.id).map(r => nomVerger(r.vergerId));
          return `<tr>
            <td><strong>${formaterDate(t.date)}</strong><br><span class="aide-champ">${CRENEAUX[t.creneau]}</span></td>
            <td>${vergers.map(echapper).join("<br>") || "—"}</td>
            <td>${kg(t.poidsEstimeKg)}</td>
            <td>${echapper(pressoirs.find(p => p.id === t.pressoirId)?.nom ?? "—")}</td>
            <td>${echapper(nomUtilisateur(t.chefEquipeId))}</td>
            <td>${badgeStatut(STATUT_TOURNEE, t.statut)}</td>
            <td><div class="actions">
              <button class="btn btn-contour btn-petit" data-detail="${t.id}" aria-label="Détails"><i data-lucide="eye"></i></button>
              ${t.statut === "PLANIFIEE" ? `<button class="btn btn-contour btn-petit" data-modifier="${t.id}" aria-label="Modifier"><i data-lucide="pencil"></i></button>
              <button class="btn btn-contour btn-petit" data-annuler="${t.id}" aria-label="Annuler la tournée"><i data-lucide="x"></i></button>` : ""}
            </div></td></tr>`;
        }).join("")}</tbody></table></div>`}`;

    conteneur.querySelectorAll("[data-onglet]").forEach(b => b.addEventListener("click", () => { ongletTournees = b.dataset.onglet; Espace.rafraichir(); }));
    conteneur.querySelectorAll("[data-detail]").forEach(b => b.addEventListener("click", () => detailTournee(Number(b.dataset.detail))));
    conteneur.querySelectorAll("[data-modifier]").forEach(b => b.addEventListener("click", () => modifierTournee(Number(b.dataset.modifier))));
    conteneur.querySelectorAll("[data-annuler]").forEach(b => b.addEventListener("click", () => annulerTournee(liste.find(t => t.id === Number(b.dataset.annuler)))));
  }
});

/** A3 : détail d'une tournée et de son avancement (GET /api/tournees/{id}). */
async function detailTournee(id) {
  const [d, pressoirs] = await Promise.all([Api.lire(`/api/tournees/${id}`), Api.lire("/api/pressoirs")]);
  const t = d.tournee;
  const receptions = d.bennes.filter(b => b.reception).map(b => b.reception);
  ouvrirFenetre(`Tournée n°${id}`, `
    <p>${badgeStatut(STATUT_TOURNEE, t.statut)} · ${formaterDate(t.date)}, ${CRENEAUX[t.creneau]}<br>
       Pressoir : ${echapper(pressoirs.find(p => p.id === t.pressoirId)?.nom ?? "—")} · Chef d'équipe : ${echapper(nomUtilisateur(t.chefEquipeId))}
       · Poids estimé : ${kg(t.poidsEstimeKg)}${t.etapeCourante ? `<br>Étape : <strong>${echapper(t.etapeCourante)}</strong>` : ""}</p>
    <h3 style="font-size:1rem">Vergers</h3>
    ${d.recoltes.length ? d.recoltes.map(r => `<div style="margin-bottom:.5rem">
      <div style="display:flex;justify-content:space-between;font-size:.9rem"><span>${echapper(nomVerger(r.vergerId))} ${badgeStatut(STATUT_RECOLTE, r.statut)}</span>
      <span>${kg(r.quantiteRecoltee)} / ${kg(r.quantiteEstimee)} · ${r.avancement} %</span></div>
      <div class="progression"><div style="width:${r.avancement}%"></div></div></div>`).join("") : "<p>Aucune récolte.</p>"}
    <h3 style="font-size:1rem;margin-top:1rem">Ressources affectées</h3>
    <p>${d.ressources.map(r => echapper(r.nom)).join(" · ") || "—"}</p>
    ${d.historique.length ? `<h3 style="font-size:1rem;margin-top:1rem">Historique</h3><ul>${d.historique.map(s =>
      `<li>${formaterDate(s.dateMiseAJour)} : ${s.ancienStatut ? `${STATUT_TOURNEE[s.ancienStatut].libelle} → ` : ""}${STATUT_TOURNEE[s.nouveauStatut].libelle}${s.etape ? ` — ${echapper(s.etape)}` : ""}</li>`).join("")}</ul>` : ""}
    ${receptions.length ? `<h3 style="font-size:1rem;margin-top:1rem">Réception au pressoir</h3><p>${receptions.map(x =>
      `${kg(x.poids)}, qualité ${echapper(x.qualite)} (${formaterDate(x.dateReception)})`).join("<br>")}</p>` : ""}`);
}

/** E1 « Modifier » : seulement une tournée encore planifiée (le serveur le revérifie à l'enregistrement). */
function modifierTournee(id) {
  tourneeEnModification = id;
  Espace.aller("planifier");
}

/** A2 « Supprimer une tournée » : d'après le diagramme 3.12 la tournée passe « Annulée » (historique conservé). */
async function annulerTournee(t) {
  const ok = await demanderConfirmation("Annuler la tournée ?",
    `La tournée n°${t.id} du ${formaterDate(t.date)} sera annulée, ses ressources libérées et ses récoltes remises « Validées ».
     Les agriculteurs et le chef d'équipe seront prévenus.`, "Annuler la tournée");
  if (!ok) return;
  if (await tenter(() => Api.envoyer(`/api/tournees/${t.id}/annulation`))) {
    afficherToast("Tournée annulée", "Ressources libérées, agriculteurs prévenus.");
  }
  Espace.rafraichir();
}

/* =====================================================================
   Carte de tous les vergers (maturité) et des alertes ouvertes
   ===================================================================== */
Espace.enregistrer("carte", {
  titre: "Carte des vergers",
  aide: "<p>Tous les vergers de la coopérative, colorés selon leur maturité. Les points rouges sont les alertes ouvertes. Filtrez par maturité pour repérer les vergers à récolter.</p>",
  async afficher(conteneur) {
    const alertes = (await Api.lire("/api/alertes")).filter(alerteOuverte);
    conteneur.innerHTML = `
      <div class="entete-vue">
        <div class="champ" style="margin:0;min-width:220px"><label for="filtre-mat">Maturité</label>
          <select id="filtre-mat"><option value="">Toutes</option>${options(Object.entries(NIVEAU_MAT).map(([k, m]) => [k, m.libelle]))}</select></div>
        <p id="compteur-carte"></p>
      </div>
      <div id="carte-collecte" class="carte-geo" style="min-height:520px"></div>`;
    if (typeof L === "undefined") { conteneur.querySelector("#carte-collecte").innerHTML = "<p class='message-vide'>Carte indisponible.</p>"; return; }
    const carte = creerFondDeCarte("carte-collecte", { satellite: true });
    ajouterLegende(carte);
    const groupe = L.featureGroup().addTo(carte);
    const filtre = conteneur.querySelector("#filtre-mat");
    function dessiner() {
      groupe.clearLayers();
      const vergers = [...Noms.vergers.values()].filter(v => !filtre.value || v.niveauMaturite === filtre.value);
      vergers.forEach(v => L.marker([v.latitude, v.longitude], { icon: iconeVerger(v.niveauMaturite), title: v.nom })
        .bindPopup(contenuFenetre(v) + `<div>Agriculteur : ${echapper(nomUtilisateur(v.agriculteurId))}</div>`).addTo(groupe));
      alertes.forEach(s =>
        L.circleMarker([s.latitude, s.longitude], { radius: 7, color: "#fff", weight: 2, fillColor: "#9B2C2C", fillOpacity: .95 })
          .bindPopup(`<h4>Alerte : ${echapper(s.type)}</h4>${echapper(nomVerger(s.vergerId))}`).addTo(groupe));
      conteneur.querySelector("#compteur-carte").textContent = `${vergers.length} verger(s) affiché(s)`;
      if (groupe.getLayers().length) carte.fitBounds(groupe.getBounds(), { padding: [40, 40], maxZoom: 12 });
    }
    filtre.addEventListener("change", dessiner);
    dessiner();
  }
});
