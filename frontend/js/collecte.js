/* =====================================================================
   OliveConnect — Espace Responsable de collecte
   Cas d'utilisation du rapport :
     2.4.8  Gérer les demandes de récolte   → vue « demandes »
     2.4.12 Traiter une alerte              → vue « alertes »
     2.4.10 Planifier une tournée (+ 2.4.11) → vue « planifier »  (IHM_Planification)
     2.4.9  Gérer les récoltes (tournées)   → vue « tournees »
            Carte des vergers               → vue « carte »
            Tableau de bord                 → vue « indicateurs » (js/indicateurs.js)
   Les règles (transitions, disponibilités, capacité) sont dans js/regles-metier.js.
   ===================================================================== */

/** Ordre d'affichage des demandes : urgentes d'abord, puis par date souhaitée. */
const parPriorite = (a, b) => (b.prioritaire - a.prioritaire) || a.dateSouhaitee.localeCompare(b.dateSouhaitee);

const nbDemandesModif = () => Magasin.lire("demandesModification").filter(d => d.statut === "EN_ATTENTE").length;

/* =====================================================================
   Accueil : résumé chiffré
   ===================================================================== */
Espace.enregistrer("accueil", {
  resume(zone) {
    const recoltes = Magasin.lire("recoltes");
    const attente = recoltes.filter(r => r.statut === "EN_ATTENTE");
    const alertes = Magasin.lire("signalements").filter(s => s.statut === "NOUVELLE").length;
    const duJour = Magasin.lire("tournees").filter(t => t.date === aujourdhui() && t.statut !== "ANNULEE").length;
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${attente.length}</div><div class="libelle">Demandes en attente (dont ${attente.filter(r => r.prioritaire).length} urgente(s))</div></div>
      <div class="tuile"><div class="valeur">${nbDemandesModif()}</div><div class="libelle">Demandes de modification / annulation</div></div>
      <div class="tuile"><div class="valeur">${alertes}</div><div class="libelle">Nouvelles alertes</div></div>
      <div class="tuile"><div class="valeur">${duJour}</div><div class="libelle">Tournées aujourd'hui</div></div>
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
  afficher(conteneur) {
    const enAttente = Magasin.lire("recoltes").filter(r => r.statut === "EN_ATTENTE").sort(parPriorite);
    conteneur.innerHTML = `
      <div class="onglets" role="tablist">
        <button role="tab" data-onglet="recoltes" aria-selected="${ongletDemandes === "recoltes"}">Nouvelles demandes (${enAttente.length})</button>
        <button role="tab" data-onglet="modifs" aria-selected="${ongletDemandes === "modifs"}">Modifications / annulations (${nbDemandesModif()})</button>
      </div>
      <div id="zone-onglet"></div>`;
    conteneur.querySelectorAll("[data-onglet]").forEach(b => b.addEventListener("click", () => {
      ongletDemandes = b.dataset.onglet; Espace.rafraichir();
    }));
    const zone = conteneur.querySelector("#zone-onglet");
    if (ongletDemandes === "recoltes") afficherNouvellesDemandes(zone, enAttente);
    else afficherDemandesModification(zone);
  }
});

function afficherNouvellesDemandes(zone, demandes) {
  if (demandes.length === 0) { zone.innerHTML = blocVide("inbox", "Aucune demande en attente."); return; }
  zone.innerHTML = `<div class="tableau-conteneur"><table class="tableau">
    <caption class="visuellement-cache">Demandes de récolte en attente</caption>
    <thead><tr><th>Verger</th><th>Agriculteur</th><th>Type</th><th>Quantité</th><th>Date souhaitée</th><th>Maturité</th><th>Actions</th></tr></thead>
    <tbody>${demandes.map(r => {
      const v = Magasin.trouver("vergers", r.vergerId);
      return `<tr class="${r.prioritaire ? "prioritaire" : ""}">
        <td><strong>${echapper(v?.nom ?? "—")}</strong><br><span class="aide-champ">${echapper(r.variete)}</span></td>
        <td>${echapper(nomUtilisateur(v?.agriculteurId))}</td>
        <td>${badgeStatut(TYPE_RECOLTE, r.type)}${r.motifUrgence ? `<br><span class="aide-champ">${echapper(r.motifUrgence)}</span>` : ""}</td>
        <td>${kg(r.quantiteEstimee)}</td>
        <td>${formaterDate(r.dateSouhaitee)}</td>
        <td>${v ? `<span class="badge badge-${v.niveauMaturite}">${NIVEAU_MAT[v.niveauMaturite].libelle}</span>` : "—"}</td>
        <td><div class="actions">
          <button class="btn btn-principal btn-petit" data-accepter="${r.id}">Accepter</button>
          <button class="btn btn-contour btn-petit" data-refuser="${r.id}">Refuser</button>
        </div></td></tr>`;
    }).join("")}</tbody></table></div>`;
  zone.querySelectorAll("[data-accepter]").forEach(b => b.addEventListener("click", () => accepterDemande(Number(b.dataset.accepter))));
  zone.querySelectorAll("[data-refuser]").forEach(b => b.addEventListener("click", () => refuserDemande(Number(b.dataset.refuser))));
}

/** E2 : la demande a pu changer entre-temps (annulée par l'agriculteur…). */
function demandeToujoursEnAttente(id) {
  const r = Magasin.trouver("recoltes", id);
  if (r.statut !== "EN_ATTENTE") {
    afficherToast("Demande déjà traitée", `Cette demande est maintenant « ${STATUT_RECOLTE[r.statut].libelle} ».`, "erreur");
    Espace.rafraichir();
    return null;
  }
  return r;
}

function accepterDemande(id) {
  const r = demandeToujoursEnAttente(id);
  if (!r) return;
  changerStatutRecolte(id, "VALIDEE", { dateDecision: maintenant() });
  Magasin.notifier(agriculteurDeRecolte(r), `Votre demande de récolte (${nomVerger(r.vergerId)}) a été acceptée. Elle sera intégrée à une tournée.`);
  afficherToast("Demande acceptée", `${echapper(nomVerger(r.vergerId))} peut maintenant être planifié.`);
  Espace.rafraichir();
}

function refuserDemande(id) {
  const r = demandeToujoursEnAttente(id);
  if (!r) return;
  ouvrirFormulaire("Refuser la demande", `
    <p>Demande du verger <strong>${echapper(nomVerger(r.vergerId))}</strong> (${kg(r.quantiteEstimee)}).</p>
    <div class="champ"><label for="refus-motif">Motif du refus <span class="obligatoire">*</span></label>
      <textarea id="refus-motif" name="motif" rows="3"></textarea><div class="erreur-msg"></div></div>`,
  { "refus-motif": [Regles.obligatoire("Le motif du refus est obligatoire.")] },        // E1
  d => {
    if (!demandeToujoursEnAttente(id)) return;
    changerStatutRecolte(id, "REFUSEE", { motifRefus: d.motif.trim(), dateDecision: maintenant() });
    Magasin.notifier(agriculteurDeRecolte(r), `Votre demande de récolte (${nomVerger(r.vergerId)}) a été refusée : ${d.motif.trim()}`);
    afficherToast("Demande refusée", "L'agriculteur a été prévenu.");
    Espace.rafraichir();
  });
}

/* ---------- A2 : demandes de modification / d'annulation ---------- */
function afficherDemandesModification(zone) {
  const demandes = Magasin.lire("demandesModification").filter(d => d.statut === "EN_ATTENTE")
    .sort((a, b) => a.dateDemande.localeCompare(b.dateDemande));
  if (demandes.length === 0) { zone.innerHTML = blocVide("inbox", "Aucune demande de modification ou d'annulation."); return; }
  zone.innerHTML = `<div class="liste-cartes">${demandes.map(dm => {
    const r = Magasin.trouver("recoltes", dm.recolteId);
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

function accepterDemandeModification(id) {
  const dm = Magasin.trouver("demandesModification", id);
  const r = Magasin.trouver("recoltes", dm.recolteId);
  const t = r.tourneeId ? Magasin.trouver("tournees", r.tourneeId) : null;
  // La règle de l'énoncé est revérifiée : plus rien n'est possible après le démarrage de la tournée
  if (RECOLTE_FINALE_COLLECTE.includes(r.statut) || r.statut === "EN_COURS" || (t && t.statut !== "PLANIFIEE")) {
    Magasin.modifier("demandesModification", id, { statut: "REFUSEE", motifRefus: "Tournée déjà démarrée ou récolte terminée.", dateDecision: maintenant() });
    Magasin.notifier(dm.agriculteurId, `Votre demande sur ${nomVerger(r.vergerId)} ne peut plus être acceptée : la tournée a démarré.`);
    afficherToast("Demande impossible", "La tournée a déjà démarré : la demande a été refusée automatiquement.", "erreur");
    Espace.rafraichir();
    return;
  }
  let message;
  if (dm.type === "ANNULATION") {
    changerStatutRecolte(r.id, "ANNULEE", { tourneeId: null });
    message = `Votre demande d'annulation (${nomVerger(r.vergerId)}) a été acceptée : la récolte est annulée.`;
  } else {
    const changements = {};
    if (dm.nouvelleQuantite) changements.quantiteEstimee = dm.nouvelleQuantite;
    if (dm.nouvelleDate) changements.dateSouhaitee = dm.nouvelleDate;
    // Une nouvelle date sur une récolte planifiée : elle sort de sa tournée et doit être replanifiée
    if (dm.nouvelleDate && r.statut === "PLANIFIEE" && dm.nouvelleDate !== t?.date) {
      changerStatutRecolte(r.id, "VALIDEE", { ...changements, tourneeId: null });
    } else {
      Magasin.modifier("recoltes", r.id, changements);
    }
    message = `Votre demande de modification (${nomVerger(r.vergerId)}) a été acceptée.`;
  }
  recalculerPoidsTournee(t?.id);
  Magasin.modifier("demandesModification", id, { statut: "ACCEPTEE", dateDecision: maintenant() });
  Magasin.notifier(dm.agriculteurId, message);
  afficherToast("Demande acceptée", "La récolte a été mise à jour et l'agriculteur prévenu.");
  Espace.rafraichir();
}

const RECOLTE_FINALE_COLLECTE = ["REFUSEE", "RECOLTEE", "ANNULEE"];

function refuserDemandeModification(id) {
  const dm = Magasin.trouver("demandesModification", id);
  ouvrirFormulaire("Refuser la demande", `
    <div class="champ"><label for="refus-modif">Motif du refus <span class="obligatoire">*</span></label>
      <textarea id="refus-modif" name="motif" rows="3"></textarea><div class="erreur-msg"></div></div>`,
  { "refus-modif": [Regles.obligatoire("Le motif du refus est obligatoire.")] }, d => {
    Magasin.modifier("demandesModification", id, { statut: "REFUSEE", motifRefus: d.motif.trim(), dateDecision: maintenant() });
    const r = Magasin.trouver("recoltes", dm.recolteId);
    Magasin.notifier(dm.agriculteurId, `Votre demande sur ${nomVerger(r.vergerId)} a été refusée : ${d.motif.trim()}`);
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

Espace.enregistrer("alertes", {
  titre: "Alertes terrain",
  aide: `<p>Les alertes envoyées par les agriculteurs, les plus récentes d'abord, avec leur position sur la carte.
         Les alertes de maturité optimale ou de gravité élevée ont une bordure rouge.</p>
         <ol><li>« Prendre en charge » : l'alerte passe « En cours » et vous est attribuée.</li>
         <li>« Saisir la décision » : récolte urgente, intervention, demande de précisions ou rejet, avec un commentaire.</li></ol>`,
  afficher(conteneur) {
    const alertes = Magasin.lire("signalements")
      .sort((a, b) => b.dateSignalement.localeCompare(a.dateSignalement) || a.type.localeCompare(b.type));
    conteneur.innerHTML = `
      <div class="pile">
        <div id="carte-alertes" class="carte-geo" style="min-height:300px"></div>
        ${alertes.length === 0 ? blocVide("siren", "Aucune alerte.") : `<div class="liste-cartes">${alertes.map(s => `
          <article class="carte-ui element-liste" style="${alerteImportante(s) && ["NOUVELLE", "EN_COURS"].includes(s.statut) ? "box-shadow:inset 4px 0 0 var(--erreur),var(--ombre)" : ""}">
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
        fillColor: ["NOUVELLE", "EN_COURS"].includes(s.statut) ? "#9B2C2C" : "#5F6368", fillOpacity: .9
      }).bindPopup(`<h4>${echapper(s.type)}</h4>${echapper(nomVerger(s.vergerId))}<br>${badgeStatut(STATUT_SIGNALEMENT, s.statut)}`).addTo(groupe));
      if (alertes.length) carte.fitBounds(groupe.getBounds(), { padding: [40, 40], maxZoom: 12 });
    } else conteneur.querySelector("#carte-alertes").hidden = true;

    conteneur.querySelectorAll("[data-alerte]").forEach(b => b.addEventListener("click", () => detailAlerte(Number(b.dataset.alerte))));
  }
});

function detailAlerte(id) {
  const moi = Espace.utilisateur();
  const s = Magasin.trouver("signalements", id);
  const historique = Magasin.lire("suivisSignalement").filter(x => x.signalementId === id);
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

  fenetre.querySelector("[data-prendre]")?.addEventListener("click", () => {
    changerStatutSignalement(id, "EN_COURS", `Prise en charge par ${moi.prenom} ${moi.nom}.`, { responsableId: moi.id });
    fenetre.close();
    afficherToast("Alerte prise en charge", "Analysez la situation puis saisissez votre décision.");
    Espace.rafraichir();
    detailAlerte(id);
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
  }, d => {
    const commentaire = d.commentaire.trim();
    const verger = Magasin.trouver("vergers", s.vergerId);
    let message = `Votre alerte « ${s.type} » (${verger.nom}) a été traitée : ${commentaire}`;

    if (d.decision === "RECOLTE_URGENTE") {
      // A1 : une récolte urgente est créée, déjà acceptée, rattachée au verger de l'alerte
      Magasin.ajouter("recoltes", {
        vergerId: s.vergerId, type: "URGENTE", variete: verger.variete, quantiteEstimee: Number(d.quantite), quantiteRecoltee: 0,
        dateSouhaitee: aujourdhui(), motifUrgence: `Alerte : ${s.type}`, prioritaire: true, avancement: 0,
        statut: "VALIDEE", tourneeId: null, dateDeclaration: maintenant(), dateDecision: maintenant()
      });
      changerStatutSignalement(s.id, "TRAITEE", `Récolte urgente programmée : ${commentaire}`, { decision: d.decision, dateTraitement: maintenant() });
      message = `Suite à votre alerte, une récolte urgente est programmée sur ${verger.nom}.`;
    } else if (d.decision === "PRECISION") {
      // A2 : l'alerte reste « En cours » ; la demande de précision est toujours envoyée
      changerStatutSignalement(s.id, "EN_COURS", `Précisions demandées : ${commentaire}`);
      Magasin.notifier(s.agriculteurId, `Précisions demandées sur votre alerte « ${s.type} » (${verger.nom}) : ${commentaire}`);
      afficherToast("Demande de précision envoyée", "L'alerte reste en cours.");
      Espace.rafraichir();
      return;
    } else {
      const statut = d.decision === "REJET" ? "REJETEE" : "TRAITEE";
      changerStatutSignalement(s.id, statut, `${DECISIONS_ALERTE[d.decision]} : ${commentaire}`, { decision: d.decision, dateTraitement: maintenant() });
      if (statut === "REJETEE") message = `Votre alerte « ${s.type} » (${verger.nom}) a été rejetée : ${commentaire}`;
    }
    if (d.notifier) Magasin.notifier(s.agriculteurId, message);         // « extend » Envoyer des notifications (A3 sinon)
    afficherToast("Alerte traitée", "La décision a été enregistrée dans l'historique.");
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
         <li>Choisissez la date, le créneau et le chef d'équipe : le système vérifie la maturité, la météo et la capacité du pressoir.</li>
         <li>Cochez les ouvriers, tracteurs et bennes <strong>disponibles à cette date</strong>.</li>
         <li>Choisissez le pressoir puis confirmez. Vous pouvez prévenir les agriculteurs.</li></ol>
         <p>Les conflits (ressource déjà prise, pressoir saturé, pluie) sont signalés en rouge ou en orange.</p>`,
  afficher(conteneur, u) {
    const tournee = tourneeEnModification ? Magasin.trouver("tournees", tourneeEnModification) : null;
    tourneeEnModification = null;
    formulaireTournee(conteneur, u, tournee);
  }
});

function formulaireTournee(conteneur, u, tournee) {
  const idIgnore = tournee?.id ?? null;
  const recoltes = Magasin.lire("recoltes")
    .filter(r => r.statut === "VALIDEE" || (tournee && r.tourneeId === tournee.id))
    .sort(parPriorite);
  if (recoltes.length === 0) {           // E3
    conteneur.innerHTML = `<div class="carte-ui vide"><i data-lucide="inbox"></i>
      <p>Aucune demande de récolte acceptée à planifier.</p><a class="btn btn-principal" href="#demandes">Voir les demandes</a></div>`;
    return;
  }
  const chefs = Magasin.lire("utilisateurs").filter(x => x.profil === "ChefEquipe" && x.actif);
  const affectees = tournee ? Magasin.lire("affectations").filter(a => a.tourneeId === tournee.id && STATUTS_AFFECTATION_ACTIFS.includes(a.statut)).map(a => a.ressourceId) : [];
  const dateInitiale = tournee?.date ?? recoltes[0].dateSouhaitee;

  conteneur.innerHTML = `
    ${tournee ? `<p class="message-erreur-global" style="background:var(--olive-clair);color:var(--olive-fonce)">
      Modification de la tournée n°${tournee.id} du ${formaterDate(tournee.date)}</p>` : ""}
    <form id="form-tournee" class="pile">
      <section class="carte-ui">
        <h2 style="font-size:1.1rem">1. Récoltes à regrouper</h2>
        <div class="tableau-conteneur" style="box-shadow:none"><table class="tableau">
          <thead><tr><th></th><th>Verger</th><th>Type</th><th>Quantité</th><th>Souhaitée le</th><th>Maturité</th></tr></thead>
          <tbody>${recoltes.map(r => {
            const v = Magasin.trouver("vergers", r.vergerId);
            return `<tr class="${r.prioritaire ? "prioritaire" : ""}">
              <td><input type="checkbox" name="recolte" value="${r.id}" aria-label="${echapper(v.nom)}" ${tournee && r.tourneeId === tournee.id ? "checked" : ""}></td>
              <td><strong>${echapper(v.nom)}</strong><br><span class="aide-champ">${echapper(v.localisation)}</span></td>
              <td>${badgeStatut(TYPE_RECOLTE, r.type)}</td><td>${kg(r.quantiteEstimee)}</td><td>${formaterDate(r.dateSouhaitee)}</td>
              <td><span class="badge badge-${v.niveauMaturite}">${NIVEAU_MAT[v.niveauMaturite].libelle}</span></td></tr>`;
          }).join("")}</tbody></table></div>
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
  const recoltesCochees = () => [...form.querySelectorAll('[name="recolte"]:checked')].map(c => Magasin.trouver("recoltes", c.value));
  const ressourcesCochees = () => [...form.querySelectorAll('[name="ressource"]:checked')].map(c => Magasin.trouver("ressources", c.value));
  const ligne = (ok, texte, avertissement = false) =>
    `<div style="margin:.3rem 0;color:${ok ? "var(--olive-fonce)" : avertissement ? "#8A5A00" : "var(--erreur)"}">${ok ? "✓" : avertissement ? "⚠" : "✗"} ${texte}</div>`;

  /* --- Ressources : seules celles libres à la date sont cochables --- */
  function afficherRessources() {
    const date = champDate.value;
    const dejaCochees = new Set([...form.querySelectorAll('[name="ressource"]:checked')].map(c => Number(c.value)));
    const groupes = [["Ouvrier", "Ouvriers"], ["Tracteur", "Tracteurs"], ["Benne", "Bennes"]];
    form.querySelector("#ressources").innerHTML = date ? `<div class="grille grille-3">${groupes.map(([type, titre]) => `
      <fieldset style="border:1px solid var(--bordure);border-radius:var(--rayon-petit);padding:.75rem">
        <legend style="font-weight:600;padding:0 .3rem">${titre}</legend>
        ${Magasin.lire("ressources").filter(r => r.type === type).map(r => {
          const raison = raisonIndisponibilite(r, date, idIgnore);
          const coche = !raison && (dejaCochees.has(r.id) || affectees.includes(r.id));
          return `<label class="case-a-cocher" style="${raison ? "opacity:.55" : ""}">
            <input type="checkbox" name="ressource" value="${r.id}" ${raison ? "disabled" : ""} ${coche ? "checked" : ""}>
            ${echapper(r.nom)}${r.capaciteKg ? ` (${kg(r.capaciteKg)})` : ""}${raison ? `<br><span class="aide-champ">${echapper(raison)}</span>` : ""}</label>`;
        }).join("")}
      </fieldset>`).join("")}</div><div id="verif-ressources" aria-live="polite"></div>` : "<p>Choisissez d'abord une date.</p>";
    affectees.length = 0;          // la présélection ne sert qu'au premier affichage
    form.querySelectorAll('[name="ressource"]').forEach(c => c.addEventListener("change", verifier));
  }

  /* --- Pressoirs avec leur capacité restante à la date --- */
  function afficherPressoirs() {
    const choisi = selectPressoir.value || tournee?.pressoirId || "";
    selectPressoir.innerHTML = `<option value="">— Choisir —</option>` + Magasin.lire("pressoirs").map(p =>
      `<option value="${p.id}" ${String(p.id) === String(choisi) ? "selected" : ""}>${echapper(p.nom)} — reste ${kg(champDate.value ? capaciteRestante(p.id, champDate.value, idIgnore) : p.capaciteDisponibleKg)}</option>`).join("");
  }

  /* --- « include » Vérifier maturité, météo, capacité + ressources suffisantes --- */
  function verifier() {
    const choisies = recoltesCochees();
    const date = champDate.value;
    const zone = form.querySelector("#verifications");
    if (choisies.length === 0 || !date) { zone.innerHTML = "<p class='aide-champ'>Cochez des récoltes et choisissez une date pour lancer les vérifications.</p>"; form.querySelector("#verif-pressoir").innerHTML = ""; return null; }
    const res = verifierPlanification(choisies, date, selectPressoir.value, idIgnore);
    const autreDate = res.meteo.favorable ? null : prochaineDateFavorable(date);
    zone.innerHTML = `<h3 style="font-size:.95rem;margin-top:.5rem">Vérifications (données simulées)</h3>
      ${ligne(true, `Quantité totale estimée : <strong>${kg(res.total)}</strong>`)}
      ${res.maturite.map(m => ligne(m.ok, `${echapper(m.verger)} : ${NIVEAU_MAT[m.niveau].libelle}${m.ok ? "" : " — maturité insuffisante"}`, true)).join("")}
      ${ligne(res.meteo.favorable, `Météo du ${formaterDate(date)} : ${res.meteo.libelle}`, true)}
      ${autreDate ? `<button type="button" class="btn btn-contour btn-petit" id="autre-date">Utiliser le ${formaterDate(autreDate)} (temps sec)</button>` : ""}`;
    zone.querySelector("#autre-date")?.addEventListener("click", () => { champDate.value = autreDate; toutActualiser(); });

    // Ressources : au moins un de chaque, bennes assez grandes (A2)
    const ress = ressourcesCochees();
    const compte = type => ress.filter(r => r.type === type).length;
    const capaciteBennes = ress.filter(r => r.type === "Benne").reduce((s, r) => s + r.capaciteKg, 0);
    const zoneRess = form.querySelector("#verif-ressources");
    if (zoneRess) zoneRess.innerHTML = `<div style="margin-top:.5rem">
      ${ligne(compte("Ouvrier") > 0, `${compte("Ouvrier")} ouvrier(s)`)}
      ${ligne(compte("Tracteur") > 0, `${compte("Tracteur")} tracteur(s)`)}
      ${ligne(capaciteBennes >= res.total && compte("Benne") > 0, `Bennes : ${kg(capaciteBennes)} pour ${kg(res.total)}${capaciteBennes < res.total ? " — insuffisant : ajoutez une benne, retirez un verger ou changez de date" : ""}`)}</div>`;

    // Pressoir (E2 : capacité insuffisante → on propose un autre pressoir)
    const zoneP = form.querySelector("#verif-pressoir");
    if (selectPressoir.value) {
      const autre = Magasin.lire("pressoirs").find(p => String(p.id) !== selectPressoir.value && capaciteRestante(p.id, date, idIgnore) >= res.total);
      zoneP.innerHTML = ligne(res.capaciteOk, `Capacité restante le ${formaterDate(date)} : ${kg(res.capacite)}${res.capaciteOk ? "" :
        ` — insuffisante${autre ? `, proposition : ${echapper(autre.nom)}` : ""}`}`);
    } else zoneP.innerHTML = "";
    return { res, ress, compte, capaciteBennes };
  }

  function toutActualiser() { afficherRessources(); afficherPressoirs(); verifier(); }
  champDate.addEventListener("change", toutActualiser);
  selectPressoir.addEventListener("change", verifier);
  form.querySelectorAll('[name="recolte"]').forEach(c => c.addEventListener("change", verifier));
  toutActualiser();

  brancherValidation(form, {
    "t-date": [Regles.obligatoire("Choisissez une date."), pasDansLePasse("La date ne peut pas être dans le passé.")],
    "t-chef": [Regles.obligatoire("Choisissez le chef d'équipe.")],
    "t-pressoir": [Regles.obligatoire("Choisissez le pressoir de destination.")]
  }, async d => {
    const choisies = recoltesCochees();
    const v = verifier();
    // Conflits bloquants, signalés explicitement
    const erreurs = [];
    if (choisies.length === 0) erreurs.push("Cochez au moins une récolte.");
    if (v) {
      if (v.compte("Ouvrier") === 0) erreurs.push("Affectez au moins un ouvrier.");
      if (v.compte("Tracteur") === 0) erreurs.push("Affectez au moins un tracteur.");
      if (v.compte("Benne") === 0 || v.capaciteBennes < v.res.total) erreurs.push("Capacité des bennes insuffisante.");
      if (!v.res.capaciteOk) erreurs.push("Capacité du pressoir insuffisante : choisissez un autre pressoir.");
    }
    if (erreurs.length) { afficherToast("Planification impossible", erreurs.join("<br>"), "erreur"); return; }
    // Avertissements (A1) : le responsable décide de continuer ou non
    if (!v.res.maturiteOk || !v.res.meteo.favorable) {
      const ok = await demanderConfirmation("Conditions défavorables",
        `${!v.res.meteo.favorable ? `Météo : ${v.res.meteo.libelle}.<br>` : ""}${!v.res.maturiteOk ? "Certains vergers n'ont pas la maturité minimale.<br>" : ""}
         Voulez-vous quand même planifier à cette date ?`, "Planifier quand même");
      if (!ok) return;
    }
    const id = enregistrerTournee(tournee, d, choisies, v.ress, v.res.total, Boolean(form.querySelector('[name="notifier"]')?.checked));
    Espace.aller("tournees");
    setTimeout(() => detailTournee(id), 50);
  });
}

/** Enregistre (création ou modification) : tournée, récoltes, affectations, notifications. */
function enregistrerTournee(tournee, d, recoltes, ressources, total, notifierAgriculteurs) {
  const champs = { date: d.date, creneau: Number(d.creneau), poidsEstimeKg: total, chefEquipeId: Number(d.chefEquipeId), pressoirId: Number(d.pressoirId) };
  let id;
  if (tournee) {
    id = tournee.id;
    Magasin.modifier("tournees", id, champs);
    // Récoltes retirées → de nouveau « Validée », à replanifier
    Magasin.lire("recoltes").filter(r => r.tourneeId === id && !recoltes.some(x => x.id === r.id))
      .forEach(r => changerStatutRecolte(r.id, "VALIDEE", { tourneeId: null }));
    // Anciennes affectations supprimées puis recréées (calendrier mis à jour)
    Magasin.lire("affectations").filter(a => a.tourneeId === id && a.statut === "PLANIFIEE").forEach(a => Magasin.supprimer("affectations", a.id));
    Magasin.lire("ressources").filter(r => r.statut === "AFFECTE" && !Magasin.lire("affectations")
      .some(a => a.ressourceId === r.id && STATUTS_AFFECTATION_ACTIFS.includes(a.statut))).forEach(r => Magasin.modifier("ressources", r.id, { statut: "DISPONIBLE" }));
  } else {
    id = Magasin.ajouter("tournees", { ...champs, statut: "PLANIFIEE" }).id;
  }
  recoltes.filter(r => r.tourneeId !== id).forEach(r => changerStatutRecolte(r.id, "PLANIFIEE", { tourneeId: id }));
  ressources.forEach(r => {
    Magasin.ajouter("affectations", { ressourceId: r.id, tourneeId: id, dateDebut: d.date, dateFin: d.date, statut: "PLANIFIEE" });
    if (r.statut === "DISPONIBLE") Magasin.modifier("ressources", r.id, { statut: "AFFECTE" });
  });

  const quand = `le ${formaterDate(d.date)} (${CRENEAUX[d.creneau]})`;
  Magasin.notifier(Number(d.chefEquipeId), tournee ? `La tournée n°${id} a été modifiée : ${quand}.` : `Nouvelle tournée n°${id} à diriger ${quand}.`);
  // Création : seulement si demandé (« extend ») ; modification : toujours (fiche 2.4.9)
  if (tournee || notifierAgriculteurs) {
    recoltes.forEach(r => Magasin.notifier(agriculteurDeRecolte(r),
      `${tournee ? "Tournée modifiée" : "Collecte prévue"} sur ${nomVerger(r.vergerId)} ${quand} (tournée n°${id}).`));
  }
  afficherToast(tournee ? "Tournée modifiée" : "Tournée planifiée", `Tournée n°${id} ${quand}.`);
  return id;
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
  afficher(conteneur) {
    const toutes = Magasin.lire("tournees");
    const avenir = ongletTournees === "avenir";
    const liste = toutes.filter(t => ["PLANIFIEE", "EN_COURS"].includes(t.statut) === avenir)
      .sort((a, b) => avenir ? a.date.localeCompare(b.date) || a.creneau - b.creneau : b.date.localeCompare(a.date));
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
          const vergers = Magasin.lire("recoltes").filter(r => r.tourneeId === t.id).map(r => nomVerger(r.vergerId));
          return `<tr>
            <td><strong>${formaterDate(t.date)}</strong><br><span class="aide-champ">${CRENEAUX[t.creneau]}</span></td>
            <td>${vergers.map(echapper).join("<br>") || "—"}</td>
            <td>${kg(t.poidsEstimeKg)}</td>
            <td>${echapper(Magasin.trouver("pressoirs", t.pressoirId)?.nom ?? "—")}</td>
            <td>${echapper(nomUtilisateur(t.chefEquipeId))}</td>
            <td>${badgeStatut(STATUT_TOURNEE, t.statut)}</td>
            <td><div class="actions">
              <button class="btn btn-contour btn-petit" data-detail="${t.id}" aria-label="Détails"><i data-lucide="eye"></i></button>
              ${avenir ? `<button class="btn btn-contour btn-petit" data-modifier="${t.id}" aria-label="Modifier"><i data-lucide="pencil"></i></button>
              <button class="btn btn-contour btn-petit" data-annuler="${t.id}" aria-label="Annuler la tournée"><i data-lucide="x"></i></button>` : ""}
            </div></td></tr>`;
        }).join("")}</tbody></table></div>`}`;

    conteneur.querySelectorAll("[data-onglet]").forEach(b => b.addEventListener("click", () => { ongletTournees = b.dataset.onglet; Espace.rafraichir(); }));
    conteneur.querySelectorAll("[data-detail]").forEach(b => b.addEventListener("click", () => detailTournee(Number(b.dataset.detail))));
    conteneur.querySelectorAll("[data-modifier]").forEach(b => b.addEventListener("click", () => modifierTournee(Number(b.dataset.modifier))));
    conteneur.querySelectorAll("[data-annuler]").forEach(b => b.addEventListener("click", () => annulerTournee(Number(b.dataset.annuler))));
  }
});

/** A3 : détail d'une tournée et de son avancement. */
function detailTournee(id) {
  const t = Magasin.trouver("tournees", id);
  const recoltes = Magasin.lire("recoltes").filter(r => r.tourneeId === id);
  const ressources = Magasin.lire("affectations").filter(a => a.tourneeId === id && a.statut !== "ANNULEE")
    .map(a => ({ a, r: Magasin.trouver("ressources", a.ressourceId) })).filter(x => x.r);
  const historique = Magasin.lire("suivisTournee").filter(s => s.tourneeId === id);
  const receptions = Magasin.lire("receptions").filter(x => x.tourneeId === id);
  ouvrirFenetre(`Tournée n°${id}`, `
    <p>${badgeStatut(STATUT_TOURNEE, t.statut)} · ${formaterDate(t.date)}, ${CRENEAUX[t.creneau]}<br>
       Pressoir : ${echapper(Magasin.trouver("pressoirs", t.pressoirId)?.nom ?? "—")} · Chef d'équipe : ${echapper(nomUtilisateur(t.chefEquipeId))}
       · Poids estimé : ${kg(t.poidsEstimeKg)}</p>
    <h3 style="font-size:1rem">Vergers</h3>
    ${recoltes.length ? recoltes.map(r => `<div style="margin-bottom:.5rem">
      <div style="display:flex;justify-content:space-between;font-size:.9rem"><span>${echapper(nomVerger(r.vergerId))} ${badgeStatut(STATUT_RECOLTE, r.statut)}</span>
      <span>${kg(r.quantiteRecoltee)} / ${kg(r.quantiteEstimee)} · ${r.avancement} %</span></div>
      <div class="progression"><div style="width:${r.avancement}%"></div></div></div>`).join("") : "<p>Aucune récolte.</p>"}
    <h3 style="font-size:1rem;margin-top:1rem">Ressources affectées</h3>
    <p>${ressources.map(({ a, r }) => `${echapper(r.nom)} ${badgeStatut(STATUT_AFFECTATION, a.statut)}`).join(" · ") || "—"}</p>
    ${historique.length ? `<h3 style="font-size:1rem;margin-top:1rem">Historique</h3><ul>${historique.map(s =>
      `<li>${formaterDate(s.dateMiseAJour)} : ${STATUT_TOURNEE[s.ancienStatut].libelle} → ${STATUT_TOURNEE[s.nouveauStatut].libelle}</li>`).join("")}</ul>` : ""}
    ${receptions.length ? `<h3 style="font-size:1rem;margin-top:1rem">Réception au pressoir</h3><p>${receptions.map(x =>
      `${kg(x.poids)}, qualité ${echapper(x.qualite)} (${formaterDate(x.dateReception)})`).join("<br>")}</p>` : ""}`);
}

/** E1 commun à « Modifier » et « Annuler » : seulement une tournée encore planifiée. */
function tourneeModifiable(id) {
  const t = Magasin.trouver("tournees", id);
  if (t.statut !== "PLANIFIEE") {
    afficherToast("Action refusée", `La tournée est « ${STATUT_TOURNEE[t.statut].libelle} » : elle ne peut plus être modifiée ni annulée.`, "erreur");
    return null;
  }
  return t;
}

function modifierTournee(id) {
  if (!tourneeModifiable(id)) return;
  tourneeEnModification = id;
  Espace.aller("planifier");
}

/** A2 « Supprimer une tournée » : d'après le diagramme 3.12 la tournée passe « Annulée » (historique conservé). */
async function annulerTournee(id) {
  const t = tourneeModifiable(id);
  if (!t) return;
  const ok = await demanderConfirmation("Annuler la tournée ?",
    `La tournée n°${id} du ${formaterDate(t.date)} sera annulée, ses ressources libérées et ses récoltes remises « Validées ».
     Les agriculteurs et le chef d'équipe seront prévenus.`, "Annuler la tournée");
  if (!ok) return;
  const recoltes = Magasin.lire("recoltes").filter(r => r.tourneeId === id);
  changerStatutTournee(id, "ANNULEE");
  recoltes.forEach(r => {
    changerStatutRecolte(r.id, "VALIDEE", { tourneeId: null });
    Magasin.notifier(agriculteurDeRecolte(r), `La collecte prévue le ${formaterDate(t.date)} sur ${nomVerger(r.vergerId)} est annulée ; elle sera replanifiée.`);
  });
  libererRessources(id, "ANNULEE");
  Magasin.notifier(t.chefEquipeId, `La tournée n°${id} du ${formaterDate(t.date)} est annulée.`);
  afficherToast("Tournée annulée", "Ressources libérées, agriculteurs prévenus.");
  Espace.rafraichir();
}

/* =====================================================================
   Carte de tous les vergers (maturité) et des alertes ouvertes
   ===================================================================== */
Espace.enregistrer("carte", {
  titre: "Carte des vergers",
  aide: "<p>Tous les vergers de la coopérative, colorés selon leur maturité. Les points rouges sont les alertes ouvertes. Filtrez par maturité pour repérer les vergers à récolter.</p>",
  afficher(conteneur) {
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
      const vergers = Magasin.lire("vergers").filter(v => !filtre.value || v.niveauMaturite === filtre.value);
      vergers.forEach(v => L.marker([v.latitude, v.longitude], { icon: iconeVerger(v.niveauMaturite), title: v.nom })
        .bindPopup(contenuFenetre(v) + `<div>Agriculteur : ${echapper(nomUtilisateur(v.agriculteurId))}</div>`).addTo(groupe));
      Magasin.lire("signalements").filter(s => ["NOUVELLE", "EN_COURS"].includes(s.statut)).forEach(s =>
        L.circleMarker([s.latitude, s.longitude], { radius: 7, color: "#fff", weight: 2, fillColor: "#9B2C2C", fillOpacity: .95 })
          .bindPopup(`<h4>Alerte : ${echapper(s.type)}</h4>${echapper(nomVerger(s.vergerId))}`).addTo(groupe));
      conteneur.querySelector("#compteur-carte").textContent = `${vergers.length} verger(s) affiché(s)`;
      if (groupe.getLayers().length) carte.fitBounds(groupe.getBounds(), { padding: [40, 40], maxZoom: 12 });
    }
    filtre.addEventListener("change", dessiner);
    dessiner();
  }
});
