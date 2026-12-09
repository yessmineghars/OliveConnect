/* =====================================================================
   OliveConnect — Règles métier partagées (côté interface, provisoire)
   Ces fonctions jouent le rôle des CLASSES DE CONTRÔLE du rapport
   (GestionnaireDemandes, GestionnaireSuivi, GestionnaireRecoltes…).
   À l'étape 4, elles seront réécrites en Java dans la couche « services » :
   le navigateur ne fera plus qu'afficher les réponses du serveur.
   ===================================================================== */

/** Seuils paramétrables par l'Administrateur (fiche 2.4.11). */
function parametres() {
  return Magasin.trouver("parametres", 1) ?? { maturiteMinimale: "EN_MATURATION", pluieMaxMm: 5 };
}

/** Ordre des niveaux de maturité, pour comparer à un seuil. */
const ORDRE_MATURITE = ["IMMATURE", "EN_MATURATION", "MATURE", "SURMATURE"];

/* ---------------------------------------------------------------------
   Changements de statut contrôlés par les diagrammes d'états-transitions
   (toute transition absente du diagramme est refusée)
   --------------------------------------------------------------------- */

function changerStatutRecolte(id, nouveau, autresChangements = {}) {
  const r = Magasin.trouver("recoltes", id);
  if (!transitionAutorisee(TRANSITIONS_RECOLTE, r.statut, nouveau))
    throw new Error(`Transition interdite pour la récolte : ${r.statut} → ${nouveau}`);
  return Magasin.modifier("recoltes", id, { ...autresChangements, statut: nouveau });
}

function changerStatutTournee(id, nouveau) {
  const t = Magasin.trouver("tournees", id);
  if (!transitionAutorisee(TRANSITIONS_TOURNEE, t.statut, nouveau))
    throw new Error(`Transition interdite pour la tournée : ${t.statut} → ${nouveau}`);
  // SuiviTournee : on garde l'historique de chaque changement
  Magasin.ajouter("suivisTournee", {
    tourneeId: id, dateMiseAJour: maintenant(), ancienStatut: t.statut, nouveauStatut: nouveau
  });
  return Magasin.modifier("tournees", id, { statut: nouveau });
}

function changerStatutSignalement(id, nouveau, commentaire, autresChangements = {}) {
  const s = Magasin.trouver("signalements", id);
  if (s.statut !== nouveau && !transitionAutorisee(TRANSITIONS_SIGNALEMENT, s.statut, nouveau))
    throw new Error(`Transition interdite pour l'alerte : ${s.statut} → ${nouveau}`);
  // SuiviSignalement : historique des traitements (exigence de la fiche 2.4.12)
  Magasin.ajouter("suivisSignalement", { signalementId: id, date: maintenant(), commentaire, nouveauStatut: nouveau });
  return Magasin.modifier("signalements", id, { ...autresChangements, statut: nouveau });
}

/* ---------------------------------------------------------------------
   Liens utiles
   --------------------------------------------------------------------- */

/** Identifiant de l'agriculteur propriétaire du verger d'une récolte. */
function agriculteurDeRecolte(r) {
  return Magasin.trouver("vergers", r.vergerId)?.agriculteurId;
}

/** Recalcule le poids estimé d'une tournée à partir de ses récoltes. */
function recalculerPoidsTournee(tourneeId) {
  if (!tourneeId) return;
  const total = Magasin.lire("recoltes").filter(r => r.tourneeId === tourneeId)
    .reduce((somme, r) => somme + r.quantiteEstimee, 0);
  Magasin.modifier("tournees", tourneeId, { poidsEstimeKg: total });
}

/* ---------------------------------------------------------------------
   Ressources : disponibilité à une date (« include » Affecter les ressources)
   --------------------------------------------------------------------- */

const STATUTS_AFFECTATION_ACTIFS = ["PLANIFIEE", "EN_COURS"];

/**
 * Une ressource est-elle libre à cette date ?
 * Renvoie null si oui, sinon la raison (texte). tourneeIgnoree : la tournée qu'on modifie.
 */
function raisonIndisponibilite(ressource, date, tourneeIgnoree = null) {
  if (["EN_MAINTENANCE", "HORS_SERVICE"].includes(ressource.statut)) return STATUT_RESSOURCE[ressource.statut].libelle;
  const periode = Magasin.lire("disponibilites").find(d =>
    d.ressourceId === ressource.id && d.dateDebut <= date && date <= d.dateFin);
  if (periode) return `Indisponible : ${periode.motif}`;
  const affectation = Magasin.lire("affectations").find(a =>
    a.ressourceId === ressource.id && STATUTS_AFFECTATION_ACTIFS.includes(a.statut) &&
    a.dateDebut <= date && date <= a.dateFin && a.tourneeId !== tourneeIgnoree);
  if (affectation) return `Déjà affecté à la tournée n°${affectation.tourneeId}`;
  return null;
}

/** Remet « disponible » les ressources qui n'ont plus aucune affectation active. */
function libererRessources(tourneeId, statutAffectation) {
  const affectations = Magasin.lire("affectations").filter(a => a.tourneeId === tourneeId && STATUTS_AFFECTATION_ACTIFS.includes(a.statut));
  affectations.forEach(a => Magasin.modifier("affectations", a.id, { statut: statutAffectation }));
  affectations.forEach(a => {
    const encoreAffectee = Magasin.lire("affectations").some(x => x.ressourceId === a.ressourceId && STATUTS_AFFECTATION_ACTIFS.includes(x.statut));
    const r = Magasin.trouver("ressources", a.ressourceId);
    if (r && !encoreAffectee && r.statut === "AFFECTE") Magasin.modifier("ressources", r.id, { statut: "DISPONIBLE" });
  });
}

/* ---------------------------------------------------------------------
   Pressoir : capacité restante à une date
   --------------------------------------------------------------------- */
function capaciteRestante(pressoirId, date, tourneeIgnoree = null) {
  const p = Magasin.trouver("pressoirs", pressoirId);
  const dejaPrevu = Magasin.lire("tournees")
    .filter(t => t.pressoirId === Number(pressoirId) && t.date === date && ["PLANIFIEE", "EN_COURS"].includes(t.statut) && t.id !== tourneeIgnoree)
    .reduce((s, t) => s + t.poidsEstimeKg, 0);
  return p.capaciteDisponibleKg - dejaPrevu;
}

/* ---------------------------------------------------------------------
   Météo SIMULÉE (fiche 2.4.11). À l'étape 9, un simulateur Java enverra
   un vrai document XML validé par XSD ; ici, une règle fixe et prévisible
   (pluie certains jours) permet de tester le scénario alternatif A1.
   --------------------------------------------------------------------- */
function previsionMeteo(date) {
  const [a, m, j] = date.split("-").map(Number);
  const graine = (a * 372 + m * 31 + j) % 7;
  const pluieMm = graine === 3 ? 12 : graine === 5 ? 3 : 0;
  return {
    pluieMm,
    libelle: pluieMm === 0 ? "Temps sec" : `Pluie prévue (${pluieMm} mm)`,
    favorable: pluieMm <= parametres().pluieMaxMm
  };
}

/** Prochaine date (après « date ») où la météo est favorable. */
function prochaineDateFavorable(date) {
  const d = new Date(`${date}T12:00`);
  for (let i = 1; i <= 14; i++) {
    d.setDate(d.getDate() + 1);
    const iso = d.toISOString().slice(0, 10);
    if (previsionMeteo(iso).favorable) return iso;
  }
  return null;
}

/**
 * « include » Vérifier la maturité, les données météo et la capacité du pressoir.
 * Renvoie un résultat détaillé que l'écran de planification affiche.
 */
function verifierPlanification(recoltes, date, pressoirId, tourneeIgnoree = null) {
  const seuil = ORDRE_MATURITE.indexOf(parametres().maturiteMinimale);
  const maturite = recoltes.map(r => {
    const v = Magasin.trouver("vergers", r.vergerId);
    return { verger: v.nom, niveau: v.niveauMaturite, ok: ORDRE_MATURITE.indexOf(v.niveauMaturite) >= seuil };
  });
  const total = recoltes.reduce((s, r) => s + r.quantiteEstimee, 0);
  const meteo = date ? previsionMeteo(date) : null;
  const capacite = pressoirId && date ? capaciteRestante(pressoirId, date, tourneeIgnoree) : null;
  return {
    total, maturite, meteo, capacite,
    maturiteOk: maturite.every(m => m.ok),
    capaciteOk: capacite === null || capacite >= total
  };
}

/* ---------------------------------------------------------------------
   Cycle de vie d'une tournée sur le terrain (GestionnaireSuivi)
   --------------------------------------------------------------------- */

/** Prévient tous les agriculteurs dont un verger est dans la tournée. */
function notifierAgriculteursTournee(tourneeId, message) {
  const destinataires = new Set(Magasin.lire("recoltes").filter(r => r.tourneeId === tourneeId).map(agriculteurDeRecolte));
  destinataires.forEach(id => id && Magasin.notifier(id, message));
}

/** Démarrage : tournée, récoltes et affectations passent « En cours ». */
function demarrerTournee(id) {
  changerStatutTournee(id, "EN_COURS");
  Magasin.lire("recoltes").filter(r => r.tourneeId === id && r.statut === "PLANIFIEE")
    .forEach(r => changerStatutRecolte(r.id, "EN_COURS"));
  Magasin.lire("affectations").filter(a => a.tourneeId === id && a.statut === "PLANIFIEE")
    .forEach(a => Magasin.modifier("affectations", a.id, { statut: "EN_COURS" }));
  notifierAgriculteursTournee(id, `La tournée n°${id} a démarré : l'équipe arrive sur vos vergers.`);
  notifierProfil("ResponsableCollecte", `La tournée n°${id} a démarré.`);
}

/** Étape intermédiaire (verger terminé, départ vers le pressoir) : tracée dans SuiviTournee. */
function enregistrerEtapeTournee(id, etape) {
  Magasin.ajouter("suivisTournee", { tourneeId: id, dateMiseAJour: maintenant(), ancienStatut: "EN_COURS", nouveauStatut: "EN_COURS", etape });
  Magasin.modifier("tournees", id, { etapeCourante: etape });
}

/**
 * Fin de tournée (chef d'équipe, ou réception complète au pressoir).
 * - récolte avec une quantité → « Récoltée » ;
 * - récolte non récoltée (pluie, accès impossible) → « Validée » pour être replanifiée (⚠ transition ajoutée) ;
 * - affectations « Terminées », ressources libérées.
 */
function terminerTournee(id) {
  changerStatutTournee(id, "TERMINEE");
  Magasin.lire("recoltes").filter(r => r.tourneeId === id && r.statut === "EN_COURS").forEach(r => {
    if (r.quantiteRecoltee > 0) changerStatutRecolte(r.id, "RECOLTEE", { avancement: 100 });
    else changerStatutRecolte(r.id, "VALIDEE", { tourneeId: null, avancement: 0 });
  });
  libererRessources(id, "TERMINEE");
  Magasin.modifier("tournees", id, { etapeCourante: "Fin de tournée" });
  notifierAgriculteursTournee(id, `La tournée n°${id} est terminée. Consultez le bilan dans « Mes tournées ».`);
  notifierProfil("ResponsableCollecte", `La tournée n°${id} est terminée.`);
}
