/* =====================================================================
   OliveConnect — Espace Agriculteur
   Cas d'utilisation du rapport :
     2.4.3 Gérer ses vergers            → vue « vergers »
     2.4.4 Déclarer une récolte         → vue « declarer »  (FormulaireDeclarationRecolte)
     2.4.5 Signaler une alerte          → vue « signaler »
     2.4.6 Consulter une récolte        → vue « recoltes »  (+ demandes de modification / d'annulation)
           (suivi des alertes)          → vue « alertes »
     2.4.7 Suivre une tournée           → vue « tournees »
   Règle de sécurité (énoncé) : chaque agriculteur ne voit QUE ses données.
   Étape 5 : les lectures/écritures du Magasin seront remplacées par l'API REST.
   ===================================================================== */

/* ---------- Petits outils de cet espace ---------- */

/* (kg, options, nomVerger, nombrePositif, pasDansLePasse : dans espace.js, communs à tous les espaces) */

/** Statuts de récolte « terminés » : plus aucune action possible. */
const RECOLTE_FINALE = ["REFUSEE", "RECOLTEE", "ANNULEE"];

/** Les vergers de l'agriculteur connecté (association « possède »). */
function mesVergers(u) {
  return Magasin.lire("vergers").filter(v => v.agriculteurId === u.id);
}

/** Ses récoltes = celles qui proviennent de ses vergers (association « provient de »). */
function mesRecoltes(u) {
  const ids = mesVergers(u).map(v => v.id);
  return Magasin.lire("recoltes").filter(r => ids.includes(r.vergerId))
    .sort((a, b) => b.dateDeclaration.localeCompare(a.dateDeclaration));
}

function mesSignalements(u) {
  return Magasin.lire("signalements").filter(s => s.agriculteurId === u.id)
    .sort((a, b) => b.dateSignalement.localeCompare(a.dateSignalement));
}

/* =====================================================================
   Accueil : résumé chiffré
   ===================================================================== */
Espace.enregistrer("accueil", {
  resume(zone, u) {
    const recoltes = mesRecoltes(u);
    const enAttente = recoltes.filter(r => r.statut === "EN_ATTENTE").length;
    const tournees = new Set(recoltes.filter(r => r.tourneeId).map(r => r.tourneeId));
    const aVenir = [...tournees].map(id => Magasin.trouver("tournees", id))
      .filter(t => t && ["PLANIFIEE", "EN_COURS"].includes(t.statut)).length;
    const alertes = mesSignalements(u).filter(s => ["NOUVELLE", "EN_COURS"].includes(s.statut)).length;
    zone.innerHTML = `<div class="tuiles">
      <div class="tuile"><div class="valeur">${mesVergers(u).length}</div><div class="libelle">Vergers enregistrés</div></div>
      <div class="tuile"><div class="valeur">${enAttente}</div><div class="libelle">Demandes en attente</div></div>
      <div class="tuile"><div class="valeur">${aVenir}</div><div class="libelle">Tournées prévues ou en cours</div></div>
      <div class="tuile"><div class="valeur">${alertes}</div><div class="libelle">Alertes ouvertes</div></div>
    </div>`;
  }
});

/* =====================================================================
   2.4.3 Gérer ses vergers
   ===================================================================== */
let ouvrirAjoutVerger = false;      // vrai quand on arrive depuis « Déclarer » sans verger (A2)
let revenirADeclaration = false;

Espace.enregistrer("vergers", {
  titre: "Mes vergers",
  aide: `<p>La carte et le tableau montrent <strong>vos</strong> vergers. La couleur de l'épingle indique la maturité.</p>
         <ul><li><strong>Ajouter</strong> : nom, zone, superficie, variété, nombre d'arbres et position (GPS ou clic sur la carte).</li>
         <li><strong>Consulter</strong> (icône œil) : fiche du verger et historique de ses récoltes et alertes.</li>
         <li><strong>Supprimer</strong> : impossible si une récolte ou une tournée est en cours sur le verger.</li></ul>`,
  afficher(conteneur, u) {
    const vergers = mesVergers(u);
    conteneur.innerHTML = `
      <div class="entete-vue">
        <p>${vergers.length} verger(s) enregistré(s)</p>
        <button class="btn btn-principal" id="ajouter-verger"><i data-lucide="plus"></i>Ajouter un verger</button>
      </div>
      <div class="pile">
        <div id="carte-mes-vergers" class="carte-geo" style="min-height:340px"></div>
        ${vergers.length === 0 ? blocVide("trees", "Vous n'avez encore aucun verger. Commencez par en ajouter un.") : `
        <div class="tableau-conteneur"><table class="tableau">
          <caption class="visuellement-cache">Mes vergers</caption>
          <thead><tr><th>Verger</th><th>Zone</th><th>Variété</th><th>Superficie</th><th>Arbres</th><th>Maturité</th><th>Récolte</th><th>Actions</th></tr></thead>
          <tbody>${vergers.map(v => `
            <tr>
              <td><strong>${echapper(v.nom)}</strong></td>
              <td>${echapper(v.localisation)}</td>
              <td>${echapper(v.variete)}</td>
              <td>${v.surface} ha</td>
              <td>${v.nombreArbres ?? "—"}</td>
              <td><span class="badge badge-${v.niveauMaturite}">${NIVEAU_MAT[v.niveauMaturite].libelle}</span></td>
              <td>${badgeStatut(STATUT_VERGER, v.statut)}</td>
              <td><div class="actions">
                <button class="btn btn-contour btn-petit" data-consulter="${v.id}" aria-label="Consulter ${echapper(v.nom)}"><i data-lucide="eye"></i></button>
                <button class="btn btn-contour btn-petit" data-modifier="${v.id}" aria-label="Modifier ${echapper(v.nom)}"><i data-lucide="pencil"></i></button>
                <button class="btn btn-contour btn-petit" data-supprimer="${v.id}" aria-label="Supprimer ${echapper(v.nom)}"><i data-lucide="trash-2"></i></button>
              </div></td>
            </tr>`).join("")}</tbody>
        </table></div>`}
      </div>`;

    // Carte de ses vergers
    if (typeof L !== "undefined") {
      const carte = creerFondDeCarte("carte-mes-vergers", { satellite: true });
      ajouterLegende(carte);
      const groupe = L.featureGroup().addTo(carte);
      vergers.forEach(v => L.marker([v.latitude, v.longitude], { icon: iconeVerger(v.niveauMaturite), title: v.nom })
        .bindPopup(contenuFenetre(v)).addTo(groupe));
      if (vergers.length) carte.fitBounds(groupe.getBounds(), { padding: [40, 40], maxZoom: 12 });
    } else {
      conteneur.querySelector("#carte-mes-vergers").hidden = true;
    }

    conteneur.querySelector("#ajouter-verger").addEventListener("click", () => formulaireVerger(u));
    conteneur.querySelectorAll("[data-consulter]").forEach(b => b.addEventListener("click", () => ficheVerger(Number(b.dataset.consulter))));
    conteneur.querySelectorAll("[data-modifier]").forEach(b => b.addEventListener("click", () => formulaireVerger(u, Magasin.trouver("vergers", b.dataset.modifier))));
    conteneur.querySelectorAll("[data-supprimer]").forEach(b => b.addEventListener("click", () => supprimerVerger(Number(b.dataset.supprimer))));

    if (ouvrirAjoutVerger) { ouvrirAjoutVerger = false; formulaireVerger(u); }
  }
});

/** Formulaire d'ajout (verger absent) ou de modification (verger fourni). */
function formulaireVerger(u, verger = null) {
  const v = verger ?? {};
  const champs = `
    <div class="grille-form">
      <div class="champ"><label for="v-nom">Nom du verger <span class="obligatoire">*</span></label>
        <input id="v-nom" name="nom" value="${echapper(v.nom ?? "")}" placeholder="Ex. Verger Agareb 2"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="v-localisation">Zone (délégation) <span class="obligatoire">*</span></label>
        <input id="v-localisation" name="localisation" value="${echapper(v.localisation ?? "")}" placeholder="Ex. Agareb"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="v-surface">Superficie (hectares) <span class="obligatoire">*</span></label>
        <input id="v-surface" name="surface" type="number" step="0.1" min="0.1" value="${v.surface ?? ""}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="v-arbres">Nombre d'arbres <span class="obligatoire">*</span></label>
        <input id="v-arbres" name="nombreArbres" type="number" step="1" min="1" value="${v.nombreArbres ?? ""}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="v-variete">Variété d'olives <span class="obligatoire">*</span></label>
        <select id="v-variete" name="variete"><option value="">— Choisir —</option>${options(listeVarietes().map(x => [x, x]), v.variete)}</select><div class="erreur-msg"></div></div>
    </div>
    <p style="margin:.25rem 0 .5rem;font-weight:600;font-size:.9rem">Position du verger <span class="obligatoire">*</span></p>
    <button type="button" class="btn btn-secondaire btn-petit" id="v-gps"><i data-lucide="locate-fixed"></i>Utiliser ma position</button>
    <span class="aide-champ">ou touchez la carte (l'épingle peut être déplacée)</span>
    <div id="v-carte" class="carte-formulaire" style="margin-top:.5rem"></div>
    <div class="grille-form" style="margin-top:.75rem">
      <div class="champ"><label for="v-lat">Latitude</label><input id="v-lat" name="latitude" readonly value="${v.latitude ?? ""}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="v-lng">Longitude</label><input id="v-lng" name="longitude" readonly value="${v.longitude ?? ""}"><div class="erreur-msg"></div></div>
    </div>`;

  const regles = {
    "v-nom": [Regles.obligatoire(), Regles.longueurMin(3)],
    "v-localisation": [Regles.obligatoire("La localisation est obligatoire.")],
    "v-surface": [Regles.obligatoire(), nombrePositif("La superficie doit être un nombre positif.")],
    "v-arbres": [Regles.obligatoire(), Regles.motif(/^[1-9]\d*$/, "Nombre entier positif attendu.")],
    "v-variete": [Regles.obligatoire("Choisissez une variété.")],
    "v-lat": [Regles.obligatoire("Indiquez la position : bouton GPS ou clic sur la carte.")]
  };

  ouvrirFormulaire(verger ? "Modifier le verger" : "Ajouter un verger", champs, regles, d => {
    const donnees = {
      nom: d.nom.trim(), localisation: d.localisation.trim(), surface: Number(d.surface),
      nombreArbres: Number(d.nombreArbres), variete: d.variete,
      latitude: Number(d.latitude), longitude: Number(d.longitude), dateMiseAJour: maintenant()
    };
    if (verger) {
      Magasin.modifier("vergers", verger.id, donnees);
      afficherToast("Verger modifié", `${echapper(donnees.nom)} a été mis à jour.`);
    } else {
      // Un nouveau verger part « immature » et « non récolté » ; la maturité sera mise à jour
      // par la coopérative et les données de maturité (étape 9).
      Magasin.ajouter("vergers", { ...donnees, niveauMaturite: "IMMATURE", statut: "NON_RECOLTE", agriculteurId: u.id });
      afficherToast("Verger ajouté", `${echapper(donnees.nom)} apparaît maintenant sur la carte.`);
    }
    if (revenirADeclaration) { revenirADeclaration = false; Espace.aller("declarer"); }
    else Espace.rafraichir();
  }, formulaire => {
    if (typeof L === "undefined") return;
    const selecteur = brancherSelecteurPosition("v-carte", formulaire.querySelector("#v-lat"),
      formulaire.querySelector("#v-lng"), formulaire.querySelector("#v-gps"));
    if (verger) selecteur.placer(verger.latitude, verger.longitude);
  });
}

/** A1 : fiche du verger avec l'historique de ses récoltes et alertes. */
function ficheVerger(id) {
  const v = Magasin.trouver("vergers", id);
  const recoltes = Magasin.lire("recoltes").filter(r => r.vergerId === id);
  const alertes = Magasin.lire("signalements").filter(s => s.vergerId === id);
  ouvrirFenetre(echapper(v.nom), `
    <p>${echapper(v.localisation)} · ${v.surface} ha · ${v.nombreArbres ?? "—"} arbres · ${echapper(v.variete)}<br>
       Maturité : <span class="badge badge-${v.niveauMaturite}">${NIVEAU_MAT[v.niveauMaturite].libelle}</span>
       · Récolte : ${badgeStatut(STATUT_VERGER, v.statut)}</p>
    <h3 style="font-size:1rem;margin-top:1rem">Historique des récoltes</h3>
    ${recoltes.length === 0 ? "<p>Aucune récolte déclarée.</p>" : `<ul>${recoltes.map(r =>
      `<li>${formaterDate(r.dateDeclaration)} — ${badgeStatut(TYPE_RECOLTE, r.type)} ${kg(r.quantiteEstimee)} ${badgeStatut(STATUT_RECOLTE, r.statut)}</li>`).join("")}</ul>`}
    <h3 style="font-size:1rem;margin-top:1rem">Historique des alertes</h3>
    ${alertes.length === 0 ? "<p>Aucune alerte.</p>" : `<ul>${alertes.map(s =>
      `<li>${formaterDate(s.dateSignalement)} — ${echapper(s.type)} ${badgeStatut(STATUT_SIGNALEMENT, s.statut)}</li>`).join("")}</ul>`}`);
}

/** A2 + E2 : suppression avec confirmation, refusée si une récolte est en cours. */
async function supprimerVerger(id) {
  const v = Magasin.trouver("vergers", id);
  const enCours = Magasin.lire("recoltes").filter(r => r.vergerId === id && !RECOLTE_FINALE.includes(r.statut));
  if (enCours.length > 0) {
    afficherToast("Suppression refusée",
      `${echapper(v.nom)} a ${enCours.length} récolte(s) en cours de traitement (en attente, validée, planifiée ou en cours).`, "erreur");
    return;
  }
  const ok = await demanderConfirmation("Supprimer ce verger ?",
    `Le verger <strong>${echapper(v.nom)}</strong> sera retiré de votre liste et de la carte.`, "Supprimer");
  if (!ok) return;                     // l'agriculteur annule : rien ne change
  Magasin.supprimer("vergers", id);
  afficherToast("Verger supprimé", `${echapper(v.nom)} a été supprimé.`);
  Espace.rafraichir();
}

/* =====================================================================
   2.4.4 Déclarer une récolte — classe frontière FormulaireDeclarationRecolte
   ===================================================================== */
Espace.enregistrer("declarer", {
  titre: "Déclarer une récolte",
  aide: `<p>Choisissez le verger et le type de récolte :</p>
         <ul><li><strong>Planifiée</strong> : indiquez la date souhaitée (aujourd'hui ou plus tard).</li>
         <li><strong>Urgente</strong> : indiquez le motif (maturité avancée, risque météo). La demande sera traitée en priorité.</li></ul>
         <p>La coopérative examine ensuite votre demande ; vous suivez son statut dans « Mes récoltes ».</p>`,
  afficher(conteneur, u) {
    const vergers = mesVergers(u);
    if (vergers.length === 0) {          // A2 : aucun verger → on propose d'en ajouter un
      conteneur.innerHTML = `<div class="carte-ui vide"><i data-lucide="trees"></i>
        <p>Vous devez d'abord enregistrer un verger pour déclarer une récolte.</p>
        <button class="btn btn-principal" id="vers-ajout"><i data-lucide="plus"></i>Ajouter un verger</button></div>`;
      conteneur.querySelector("#vers-ajout").addEventListener("click", () => {
        ouvrirAjoutVerger = true; revenirADeclaration = true; Espace.aller("vergers");
      });
      return;
    }

    conteneur.innerHTML = `
      <form id="form-recolte" class="carte-ui" style="max-width:640px">
        <div class="champ"><label for="r-verger">Verger <span class="obligatoire">*</span></label>
          <select id="r-verger" name="vergerId"><option value="">— Choisir —</option>
            ${options(vergers.map(v => [v.id, `${v.nom} (${v.localisation})`]))}</select><div class="erreur-msg"></div></div>
        <div class="champ"><label for="r-type">Type de récolte <span class="obligatoire">*</span></label>
          <select id="r-type" name="type">${options(Object.entries(TYPE_RECOLTE).map(([k, t]) => [k, t.libelle]), "NORMALE")}</select>
          <div class="erreur-msg"></div></div>
        <div class="grille-form">
          <div class="champ"><label for="r-variete">Variété d'olives <span class="obligatoire">*</span></label>
            <select id="r-variete" name="variete"><option value="">— Choisir —</option>${options(listeVarietes().map(x => [x, x]))}</select><div class="erreur-msg"></div></div>
          <div class="champ"><label for="r-quantite">Quantité estimée (kg) <span class="obligatoire">*</span></label>
            <input id="r-quantite" name="quantiteEstimee" type="number" min="1" step="1" inputmode="numeric"><div class="erreur-msg"></div></div>
        </div>
        <div class="champ" id="bloc-date"><label for="r-date">Date souhaitée <span class="obligatoire">*</span></label>
          <input id="r-date" name="dateSouhaitee" type="date" min="${aujourdhui()}"><div class="erreur-msg"></div></div>
        <div class="champ" id="bloc-motif" hidden><label for="r-motif">Motif de l'urgence <span class="obligatoire">*</span></label>
          <select id="r-motif" name="motifUrgence"><option value="">— Choisir —</option>${options(MOTIFS_URGENCE.map(x => [x, x]))}</select>
          <div class="aide-champ">Une récolte urgente est marquée prioritaire.</div><div class="erreur-msg"></div></div>
        <button type="submit" class="btn btn-principal"><i data-lucide="send"></i>Envoyer la demande</button>
      </form>`;

    const form = conteneur.querySelector("#form-recolte");
    const type = form.querySelector("#r-type");
    const estUrgente = () => type.value === "URGENTE";

    // A1 : le type choisi décide quel champ est demandé (date ou motif)
    type.addEventListener("change", () => {
      form.querySelector("#bloc-date").hidden = estUrgente();
      form.querySelector("#bloc-motif").hidden = !estUrgente();
    });
    // La variété est pré-remplie avec celle du verger (modifiable)
    form.querySelector("#r-verger").addEventListener("change", e => {
      const v = Magasin.trouver("vergers", e.target.value);
      if (v) form.querySelector("#r-variete").value = listeVarietes().includes(v.variete) ? v.variete : "Autre";
    });

    brancherValidation(form, {
      "r-verger": [Regles.obligatoire("Choisissez le verger concerné.")],
      "r-variete": [Regles.obligatoire("Choisissez la variété.")],
      "r-quantite": [Regles.obligatoire("Indiquez la quantité estimée."), nombrePositif("La quantité doit être supérieure à 0.")],
      "r-date": [v => (!estUrgente() && !v ? "Indiquez la date souhaitée." : null),
                 v => (estUrgente() ? null : pasDansLePasse("La date souhaitée ne peut pas être antérieure à aujourd'hui.")(v))],
      "r-motif": [v => (estUrgente() && !v ? "Le motif est obligatoire pour une récolte urgente." : null)]
    }, d => enregistrerDeclaration(d, u));
  }
});

async function enregistrerDeclaration(d, u) {
  const urgente = d.type === "URGENTE";
  const vergerId = Number(d.vergerId);
  const date = urgente ? aujourdhui() : d.dateSouhaitee;     // urgente = dès que possible

  // E2 : une demande est déjà en attente pour ce verger à la même date
  const doublon = Magasin.lire("recoltes").find(r =>
    r.vergerId === vergerId && r.statut === "EN_ATTENTE" && r.dateSouhaitee === date);
  if (doublon) {
    const ok = await demanderConfirmation("Demande déjà existante",
      `Une demande est déjà en attente pour <strong>${echapper(nomVerger(vergerId))}</strong> le ${formaterDate(date)}.
       Voulez-vous l'ouvrir pour demander sa modification ?`, "Voir la demande");
    if (ok) { Espace.aller("recoltes"); setTimeout(() => detailRecolte(doublon.id, u), 50); }
    return;
  }

  const recolte = Magasin.ajouter("recoltes", {
    vergerId, type: d.type, variete: d.variete, quantiteEstimee: Number(d.quantiteEstimee), quantiteRecoltee: 0,
    dateSouhaitee: date, motifUrgence: urgente ? d.motifUrgence : "", prioritaire: urgente, avancement: 0,
    statut: "EN_ATTENTE", tourneeId: null, dateDeclaration: maintenant()
  });
  notifierProfil("ResponsableCollecte", urgente
    ? `Nouvelle récolte URGENTE déclarée : ${nomVerger(vergerId)} (${d.motifUrgence}).`
    : `Nouvelle demande de récolte : ${nomVerger(vergerId)}, souhaitée le ${formaterDate(date)}.`);
  afficherToast("Demande enregistrée", "La coopérative a été prévenue. Vous pouvez suivre votre demande ici.");
  Espace.aller("recoltes");
  setTimeout(() => detailRecolte(recolte.id, u), 50);     // étape 7 : afficher le suivi de la demande
}

/* =====================================================================
   2.4.5 Signaler une alerte
   ===================================================================== */
const RAYON_VERGER_KM = 3;      // tolérance « position dans le verger » (E1)

Espace.enregistrer("signaler", {
  titre: "Signaler une alerte",
  aide: `<p>Prévenez la coopérative d'une maturité optimale ou d'un problème (pluie, ravageurs…).</p>
         <ul><li>Choisissez le verger : la carte se centre dessus et le cercle montre la zone acceptée.</li>
         <li>Indiquez votre position avec le bouton GPS, ou touchez la carte si la géolocalisation est refusée.</li></ul>`,
  afficher(conteneur, u) {
    const vergers = mesVergers(u);
    if (vergers.length === 0) {
      conteneur.innerHTML = blocVide("trees", 'Ajoutez d\'abord un verger dans <a href="#vergers">Mes vergers</a>.');
      return;
    }
    conteneur.innerHTML = `
      <form id="form-alerte" class="carte-ui" style="max-width:720px">
        <div class="grille-form">
          <div class="champ"><label for="s-verger">Verger <span class="obligatoire">*</span></label>
            <select id="s-verger" name="vergerId"><option value="">— Choisir —</option>
              ${options(vergers.map(v => [v.id, `${v.nom} (${v.localisation})`]))}</select><div class="erreur-msg"></div></div>
          <div class="champ"><label for="s-type">Type d'alerte <span class="obligatoire">*</span></label>
            <select id="s-type" name="type"><option value="">— Choisir —</option>${options(TYPES_SIGNALEMENT.map(x => [x, x]))}</select><div class="erreur-msg"></div></div>
          <div class="champ"><label for="s-gravite">Gravité</label>
            <select id="s-gravite" name="gravite">${options([["Faible", "Faible"], ["Moyenne", "Moyenne"], ["Élevée", "Élevée"]], "Moyenne")}</select><div class="erreur-msg"></div></div>
        </div>
        <div class="champ"><label for="s-description">Description <span class="obligatoire">*</span></label>
          <textarea id="s-description" name="description" rows="3" placeholder="Ce que vous observez…"></textarea><div class="erreur-msg"></div></div>
        <div class="champ"><label for="s-photo">Photo du verger (facultative)</label>
          <input id="s-photo" type="file" accept="image/*" capture="environment">
          <div class="aide-champ">Sur téléphone, l'appareil photo s'ouvre directement.</div><div class="erreur-msg"></div>
          <img id="s-apercu" alt="Aperçu de la photo" hidden style="margin-top:.5rem;max-height:160px;border-radius:var(--rayon-petit)">
        </div>
        <p style="margin:.25rem 0 .5rem;font-weight:600;font-size:.9rem">Position <span class="obligatoire">*</span></p>
        <button type="button" class="btn btn-secondaire btn-petit" id="s-gps"><i data-lucide="locate-fixed"></i>Utiliser ma position</button>
        <span class="aide-champ">ou touchez la carte</span>
        <div id="s-carte" class="carte-formulaire" style="margin-top:.5rem"></div>
        <div class="grille-form" style="margin-top:.75rem">
          <div class="champ"><label for="s-lat">Latitude</label><input id="s-lat" name="latitude" readonly><div class="erreur-msg"></div></div>
          <div class="champ"><label for="s-lng">Longitude</label><input id="s-lng" name="longitude" readonly><div class="erreur-msg"></div></div>
        </div>
        <button type="submit" class="btn btn-principal"><i data-lucide="siren"></i>Envoyer l'alerte</button>
      </form>`;

    const form = conteneur.querySelector("#form-alerte");
    const selectVerger = form.querySelector("#s-verger");
    let selecteur = null, cercle = null;
    if (typeof L !== "undefined") {
      selecteur = brancherSelecteurPosition("s-carte", form.querySelector("#s-lat"), form.querySelector("#s-lng"), form.querySelector("#s-gps"));
      // Quand on choisit le verger, la carte se centre dessus et montre la zone acceptée
      selectVerger.addEventListener("change", () => {
        const v = Magasin.trouver("vergers", selectVerger.value);
        if (!v) return;
        cercle?.remove();
        cercle = L.circle([v.latitude, v.longitude], { radius: RAYON_VERGER_KM * 1000, color: "#556B2F", weight: 1, fillOpacity: .08 })
          .addTo(selecteur.carte);
        selecteur.carte.fitBounds(cercle.getBounds());
      });
    }

    // E1 : la position doit se trouver dans le verger (à moins de RAYON_VERGER_KM)
    const dansLeVerger = valeur => {
      const v = Magasin.trouver("vergers", selectVerger.value);
      if (!valeur || !v) return null;
      const d = distanceKm(Number(valeur), Number(form.querySelector("#s-lng").value), v.latitude, v.longitude);
      return d > RAYON_VERGER_KM ? `Position hors du verger (à ${d.toFixed(1)} km). Touchez la carte dans le cercle.` : null;
    };

    // A2 : photo jointe, réduite avant d'être gardée (texte « data URL » base64)
    let photo = null;
    const champPhoto = form.querySelector("#s-photo");
    const apercu = form.querySelector("#s-apercu");
    champPhoto.addEventListener("change", async () => {
      const fichier = champPhoto.files[0];
      photo = null; apercu.hidden = true;
      if (!fichier) { afficherErreurChamp(champPhoto, null); return; }
      if (!fichier.type.startsWith("image/")) { afficherErreurChamp(champPhoto, "Le fichier doit être une image."); return; }
      if (fichier.size > 10 * 1024 * 1024) { afficherErreurChamp(champPhoto, "Image trop lourde (10 Mo maximum)."); return; }
      afficherErreurChamp(champPhoto, null);
      photo = await reduireImage(fichier, 800);
      apercu.src = photo; apercu.hidden = false;
    });

    brancherValidation(form, {
      "s-verger": [Regles.obligatoire("Choisissez le verger.")],
      "s-type": [Regles.obligatoire("Choisissez le type d'alerte.")],
      "s-description": [Regles.obligatoire("Décrivez la situation."), Regles.longueurMin(10, "Au moins 10 caractères.")],
      "s-lat": [Regles.obligatoire("Indiquez la position : bouton GPS ou clic sur la carte."), dansLeVerger]
    }, d => enregistrerAlerte({ ...d, photo }, u));
  }
});

/**
 * Réduit une image (côté le plus long ≤ taille px) et la renvoie en JPEG « data URL ».
 * Un canvas est une zone de dessin : on y redessine la photo en plus petit.
 */
function reduireImage(fichier, taille) {
  return new Promise((resoudre, rejeter) => {
    const img = new Image();
    img.onload = () => {
      const echelle = Math.min(1, taille / Math.max(img.width, img.height));
      const canvas = document.createElement("canvas");
      canvas.width = Math.round(img.width * echelle);
      canvas.height = Math.round(img.height * echelle);
      canvas.getContext("2d").drawImage(img, 0, 0, canvas.width, canvas.height);
      URL.revokeObjectURL(img.src);
      resoudre(canvas.toDataURL("image/jpeg", 0.75));
    };
    img.onerror = rejeter;
    img.src = URL.createObjectURL(fichier);
  });
}

async function enregistrerAlerte(d, u) {
  const vergerId = Number(d.vergerId);
  // E2 : une alerte du même type est déjà ouverte pour ce verger → proposer de la compléter
  const existante = Magasin.lire("signalements").find(s =>
    s.vergerId === vergerId && s.type === d.type && ["NOUVELLE", "EN_COURS"].includes(s.statut));
  if (existante) {
    const ok = await demanderConfirmation("Alerte déjà ouverte",
      `Une alerte « ${echapper(d.type)} » est déjà ouverte pour <strong>${echapper(nomVerger(vergerId))}</strong>.
       Voulez-vous la compléter avec votre description ?`, "Compléter l'alerte");
    if (!ok) return;
    Magasin.ajouter("suivisSignalement", {
      signalementId: existante.id, date: maintenant(), nouveauStatut: existante.statut,
      commentaire: `Complément de l'agriculteur : ${d.description.trim()}`, photo: d.photo
    });
    notifierProfil("ResponsableCollecte", `Alerte « ${d.type} » complétée : ${nomVerger(vergerId)}.`);
    afficherToast("Alerte complétée", "Votre complément a été transmis à la coopérative.");
    Espace.aller("alertes");
    return;
  }

  Magasin.ajouter("signalements", {
    vergerId, agriculteurId: u.id, dateSignalement: maintenant(), type: d.type, gravite: d.gravite,
    description: d.description.trim(), statut: "NOUVELLE", latitude: Number(d.latitude), longitude: Number(d.longitude),
    photo: d.photo          // ⚠ attribut ajouté (null si pas de photo)
  });
  notifierProfil("ResponsableCollecte", `Nouvelle alerte « ${d.type} » : ${nomVerger(vergerId)}.`);
  afficherToast("Alerte envoyée", "Le responsable de collecte a été prévenu.");
  Espace.aller("alertes");
}

/* =====================================================================
   2.4.6 Consulter les informations d'une récolte (+ demandes)
   ===================================================================== */
Espace.enregistrer("recoltes", {
  titre: "Mes récoltes",
  aide: `<p>Vos récoltes déclarées et leur statut. Touchez « Détails » pour voir la tournée prévue.</p>
         <p>Avant le <strong>démarrage de la tournée</strong>, vous pouvez demander une modification (date, quantité)
         ou l'annulation : la coopérative examinera votre demande.</p>`,
  afficher(conteneur, u) {
    const recoltes = mesRecoltes(u);
    if (recoltes.length === 0) {         // E2
      conteneur.innerHTML = `<div class="carte-ui vide"><i data-lucide="clipboard-list"></i>
        <p>Vous n'avez encore déclaré aucune récolte.</p><a class="btn btn-principal" href="#declarer">Déclarer une récolte</a></div>`;
      return;
    }
    const demandes = Magasin.lire("demandesModification");
    conteneur.innerHTML = `<div class="liste-cartes">${recoltes.map(r => {
      const demandeEnCours = demandes.some(dm => dm.recolteId === r.id && dm.statut === "EN_ATTENTE");
      return `
      <article class="carte-ui element-liste">
        <div style="flex:1;min-width:220px">
          <h3>${echapper(nomVerger(r.vergerId))}</h3>
          <div class="details">
            <span>${badgeStatut(TYPE_RECOLTE, r.type)}</span>
            <span>${kg(r.quantiteEstimee)}</span>
            <span>Souhaitée le ${formaterDate(r.dateSouhaitee)}</span>
            <span>Déclarée le ${formaterDate(r.dateDeclaration)}</span>
          </div>
          ${r.statut === "EN_COURS" ? `<div class="progression" style="margin-top:.5rem" title="Avancement ${r.avancement} %"><div style="width:${r.avancement}%"></div></div>` : ""}
        </div>
        <div class="ligne-boutons" style="align-items:center">
          ${demandeEnCours ? '<span class="badge badge-ambre">Demande en examen</span>' : ""}
          ${badgeStatut(STATUT_RECOLTE, r.statut)}
          <button class="btn btn-contour btn-petit" data-detail="${r.id}">Détails</button>
        </div>
      </article>`;
    }).join("")}</div>`;
    conteneur.querySelectorAll("[data-detail]").forEach(b =>
      b.addEventListener("click", () => detailRecolte(Number(b.dataset.detail), u)));
  }
});

/** Raison pour laquelle on ne peut plus rien demander ; null si c'est encore possible. */
function raisonRefusDemande(r) {
  if (RECOLTE_FINALE.includes(r.statut)) return `La récolte est « ${STATUT_RECOLTE[r.statut].libelle} » : plus aucune demande possible.`;
  const t = r.tourneeId ? Magasin.trouver("tournees", r.tourneeId) : null;
  if (r.statut === "EN_COURS" || (t && t.statut !== "PLANIFIEE"))
    return "La tournée a déjà démarré : la modification ou l'annulation n'est plus possible.";      // E1
  if (Magasin.lire("demandesModification").some(dm => dm.recolteId === r.id && dm.statut === "EN_ATTENTE"))
    return "Une demande est déjà en cours d'examen pour cette récolte.";
  return null;
}

function detailRecolte(id, u) {
  const r = Magasin.trouver("recoltes", id);
  const t = r.tourneeId ? Magasin.trouver("tournees", r.tourneeId) : null;
  const demandes = Magasin.lire("demandesModification").filter(dm => dm.recolteId === id);
  const ligne = (libelle, valeur) => `<tr><th style="background:none;color:var(--gris);font-weight:500">${libelle}</th><td>${valeur}</td></tr>`;
  const actionsPossibles = !RECOLTE_FINALE.includes(r.statut);

  const fenetre = ouvrirFenetre(`Récolte — ${echapper(nomVerger(r.vergerId))}`, `
    <table class="tableau" style="font-size:.9rem">
      ${ligne("Statut", badgeStatut(STATUT_RECOLTE, r.statut))}
      ${ligne("Type", badgeStatut(TYPE_RECOLTE, r.type) + (r.motifUrgence ? ` — ${echapper(r.motifUrgence)}` : ""))}
      ${ligne("Variété", echapper(r.variete))}
      ${ligne("Quantité estimée", kg(r.quantiteEstimee))}
      ${r.quantiteRecoltee ? ligne("Quantité récoltée", kg(r.quantiteRecoltee)) : ""}
      ${ligne("Date souhaitée", formaterDate(r.dateSouhaitee))}
      ${ligne("Déclarée le", formaterDate(r.dateDeclaration))}
    </table>
    <h3 style="font-size:1rem;margin-top:1rem">Tournée prévue</h3>
    ${t ? `<p>${formaterDate(t.date)} · ${CRENEAUX[t.creneau]} ${badgeStatut(STATUT_TOURNEE, t.statut)}<br>
            Chef d'équipe : ${echapper(nomUtilisateur(t.chefEquipeId))}<br>
            Pressoir : ${echapper(Magasin.trouver("pressoirs", t.pressoirId)?.nom ?? "—")}</p>`
         : "<p>Pas encore de tournée : la demande doit être validée puis planifiée par la coopérative.</p>"}
    ${demandes.length ? `<h3 style="font-size:1rem;margin-top:1rem">Mes demandes</h3><ul>${demandes.map(dm =>
      `<li>${formaterDate(dm.dateDemande)} — ${dm.type === "ANNULATION" ? "Annulation" : "Modification"} :
       ${echapper(dm.motif)} <span class="badge ${{ EN_ATTENTE: "badge-ambre", ACCEPTEE: "badge-vert", REFUSEE: "badge-rouge" }[dm.statut]}">${
         { EN_ATTENTE: "En examen", ACCEPTEE: "Acceptée", REFUSEE: "Refusée" }[dm.statut]}</span></li>`).join("")}</ul>` : ""}`,
    actionsPossibles ? `
      <button class="btn btn-secondaire" data-modif><i data-lucide="pencil"></i>Demander une modification</button>
      <button class="btn btn-contour" data-annul><i data-lucide="x"></i>Demander l'annulation</button>` : "");

  fenetre.querySelector("[data-modif]")?.addEventListener("click", () => { fenetre.close(); demanderModification(r, u); });
  fenetre.querySelector("[data-annul]")?.addEventListener("click", () => { fenetre.close(); demanderAnnulation(r, u); });
}

/** A1 : demande de modification (nouvelle date et/ou quantité + motif). */
function demanderModification(r, u) {
  const refus = raisonRefusDemande(r);
  if (refus) { afficherToast("Demande refusée", refus, "erreur"); return; }
  const champs = `
    <p>Récolte du verger <strong>${echapper(nomVerger(r.vergerId))}</strong> : ${kg(r.quantiteEstimee)}, le ${formaterDate(r.dateSouhaitee)}.</p>
    <div class="grille-form">
      <div class="champ"><label for="m-date">Nouvelle date</label><input id="m-date" name="nouvelleDate" type="date" min="${aujourdhui()}"><div class="erreur-msg"></div></div>
      <div class="champ"><label for="m-quantite">Nouvelle quantité (kg)</label><input id="m-quantite" name="nouvelleQuantite" type="number" min="1"><div class="erreur-msg"></div></div>
    </div>
    <div class="champ"><label for="m-motif">Motif <span class="obligatoire">*</span></label>
      <textarea id="m-motif" name="motif" rows="2"></textarea><div class="erreur-msg"></div></div>`;
  ouvrirFormulaire("Demander une modification", champs, {
    "m-date": [pasDansLePasse("La date ne peut pas être dans le passé."),
               (v) => (!v && !document.getElementById("m-quantite").value ? "Indiquez une nouvelle date ou une nouvelle quantité." : null)],
    "m-quantite": [nombrePositif("La quantité doit être supérieure à 0.")],
    "m-motif": [Regles.obligatoire("Le motif est obligatoire.")]
  }, d => {
    Magasin.ajouter("demandesModification", {
      recolteId: r.id, agriculteurId: u.id, type: "MODIFICATION", motif: d.motif.trim(),
      nouvelleDate: d.nouvelleDate || null, nouvelleQuantite: d.nouvelleQuantite ? Number(d.nouvelleQuantite) : null,
      statut: "EN_ATTENTE", dateDemande: maintenant()
    });
    notifierProfil("ResponsableCollecte", `Demande de modification de récolte : ${nomVerger(r.vergerId)}.`);
    afficherToast("Demande envoyée", "Le responsable de collecte va examiner votre demande de modification.");
    Espace.rafraichir();
  });
}

/** A2 : demande d'annulation (motif + confirmation). */
function demanderAnnulation(r, u) {
  const refus = raisonRefusDemande(r);
  if (refus) { afficherToast("Demande refusée", refus, "erreur"); return; }
  ouvrirFormulaire("Demander l'annulation", `
    <p>Vous demandez l'annulation de la récolte du verger <strong>${echapper(nomVerger(r.vergerId))}</strong>
       (${kg(r.quantiteEstimee)}, le ${formaterDate(r.dateSouhaitee)}).</p>
    <div class="champ"><label for="a-motif">Motif <span class="obligatoire">*</span></label>
      <textarea id="a-motif" name="motif" rows="2"></textarea><div class="erreur-msg"></div></div>`,
  { "a-motif": [Regles.obligatoire("Le motif est obligatoire.")] }, d => {
    Magasin.ajouter("demandesModification", {
      recolteId: r.id, agriculteurId: u.id, type: "ANNULATION", motif: d.motif.trim(),
      nouvelleDate: null, nouvelleQuantite: null, statut: "EN_ATTENTE", dateDemande: maintenant()
    });
    notifierProfil("ResponsableCollecte", `Demande d'annulation de récolte : ${nomVerger(r.vergerId)}.`);
    afficherToast("Demande envoyée", "Le responsable de collecte va examiner votre demande d'annulation.");
    Espace.rafraichir();
  });
}

/* =====================================================================
   Mes alertes : suivi des signalements
   ===================================================================== */
Espace.enregistrer("alertes", {
  titre: "Mes alertes",
  aide: "<p>Le suivi de vos alertes : Nouvelle → En cours → Traitée (ou Rejetée), avec les commentaires de la coopérative.</p>",
  afficher(conteneur, u) {
    const alertes = mesSignalements(u);
    if (alertes.length === 0) {
      conteneur.innerHTML = `<div class="carte-ui vide"><i data-lucide="siren"></i>
        <p>Aucune alerte envoyée.</p><a class="btn btn-principal" href="#signaler">Signaler une alerte</a></div>`;
      return;
    }
    const suivis = Magasin.lire("suivisSignalement");
    conteneur.innerHTML = `<div class="liste-cartes">${alertes.map(s => {
      const historique = suivis.filter(x => x.signalementId === s.id);
      return `
      <article class="carte-ui">
        <div class="element-liste">
          <h3>${echapper(s.type)} — ${echapper(nomVerger(s.vergerId))}</h3>
          ${badgeStatut(STATUT_SIGNALEMENT, s.statut)}
        </div>
        <div class="details" style="font-size:.88rem;color:var(--gris)">${formaterDate(s.dateSignalement)} · Gravité : ${echapper(s.gravite ?? "—")}</div>
        <p style="margin:.5rem 0 0">${echapper(s.description)}</p>
        ${s.photo ? `<img src="${s.photo}" alt="Photo jointe à l'alerte" data-agrandir
            style="margin-top:.5rem;max-height:120px;border-radius:var(--rayon-petit);cursor:zoom-in">` : ""}
        ${historique.length ? `<details style="margin-top:.5rem"><summary>Suivi (${historique.length})</summary><ul>${historique.map(x =>
          `<li>${formaterDate(x.date)} — ${echapper(x.commentaire)}${x.photo ? ` <img src="${x.photo}" alt="Photo du complément" data-agrandir
            style="max-height:60px;vertical-align:middle;border-radius:6px;cursor:zoom-in">` : ""}</li>`).join("")}</ul></details>` : ""}
      </article>`;
    }).join("")}</div>`;
    // Un clic sur une photo l'affiche en grand
    conteneur.querySelectorAll("[data-agrandir]").forEach(img => img.addEventListener("click", () =>
      ouvrirFenetre("Photo", `<img src="${img.src}" alt="${img.alt}" style="width:100%;border-radius:var(--rayon-petit)">`)));
  }
});

/* =====================================================================
   2.4.7 Suivre une tournée
   ===================================================================== */
Espace.enregistrer("tournees", {
  titre: "Mes tournées",
  aide: `<p>Les tournées de collecte qui passent par vos vergers : statut, avancement sur vos vergers,
         heure d'arrivée prévue et pressoir de destination. L'écran se met à jour quand le chef d'équipe avance.</p>`,
  afficher(conteneur, u) {
    const recoltes = mesRecoltes(u).filter(r => r.tourneeId);
    const tournees = [...new Set(recoltes.map(r => r.tourneeId))]
      .map(id => Magasin.trouver("tournees", id)).filter(Boolean)
      .sort((a, b) => b.date.localeCompare(a.date));
    if (tournees.length === 0) {          // E1
      conteneur.innerHTML = blocVide("route", "Aucune tournée ne concerne vos vergers pour le moment.");
      return;
    }
    const suivis = Magasin.lire("suivisTournee");
    const receptions = Magasin.lire("receptions");
    conteneur.innerHTML = `<div class="liste-cartes">${tournees.map(t => {
      const miennes = recoltes.filter(r => r.tourneeId === t.id);
      const historique = suivis.filter(s => s.tourneeId === t.id).sort((a, b) => a.dateMiseAJour.localeCompare(b.dateMiseAJour));
      const derniere = historique.at(-1);
      const bilan = receptions.filter(x => x.tourneeId === t.id);
      return `
      <article class="carte-ui">
        <div class="element-liste">
          <h3>Tournée n°${t.id} — ${formaterDate(t.date)}</h3>
          ${badgeStatut(STATUT_TOURNEE, t.statut)}
        </div>
        <div class="details" style="font-size:.88rem;color:var(--gris);margin:.25rem 0 .75rem">
          Arrivée prévue : ${CRENEAUX[t.creneau]} · Pressoir : ${echapper(Magasin.trouver("pressoirs", t.pressoirId)?.nom ?? "—")}
          · Chef d'équipe : ${echapper(nomUtilisateur(t.chefEquipeId))}
        </div>
        ${miennes.map(r => `
          <div style="margin-bottom:.6rem">
            <div style="display:flex;justify-content:space-between;font-size:.9rem">
              <span>${echapper(nomVerger(r.vergerId))}</span>
              <span>${kg(r.quantiteRecoltee)} / ${kg(r.quantiteEstimee)} · ${r.avancement} %</span>
            </div>
            <div class="progression"><div style="width:${r.avancement}%"></div></div>
          </div>`).join("")}
        ${t.statut === "TERMINEE" && bilan.length ? `<p style="margin:.5rem 0 0"><strong>Bilan au pressoir :</strong> ${bilan.map(x =>
          `${kg(x.poids)}, qualité ${echapper(x.qualite)}`).join(" ; ")}</p>` : ""}
        <p class="aide-champ" style="margin:.5rem 0 0">Dernière mise à jour : ${derniere ? formaterDate(derniere.dateMiseAJour) +
          " (" + echapper(derniere.etape ?? STATUT_TOURNEE[derniere.nouveauStatut].libelle) + ")" : "—"}</p>
      </article>`;
    }).join("")}</div>`;
  }
});
