/* =====================================================================
   OliveConnect — Référentiels côté interface
   Pour chaque ÉNUMÉRATION du diagramme de classes, chaque valeur
   (identique au rapport) reçoit un libellé lisible et une couleur/badge.
   Les clés sont exactement celles que le serveur Java enverra plus tard.
   ===================================================================== */

/** NiveauMat (Verger.niveauMaturite) */
const NIVEAU_MAT = {
  IMMATURE:      { libelle: "Immature",      couleur: "#8DB255" },
  EN_MATURATION: { libelle: "En maturation", couleur: "#D4A72C" },
  MATURE:        { libelle: "Mature",        couleur: "#6B3E75" },
  SURMATURE:     { libelle: "Surmature",     couleur: "#3B2A20" }
};

/** StatutVerger (Verger.statut) = statut de récolte du verger */
const STATUT_VERGER = {
  NON_RECOLTE:           { libelle: "Non récolté",           badge: "badge-ambre" },
  PARTIELLEMENT_RECOLTE: { libelle: "Partiellement récolté", badge: "badge-vert" },
  RECOLTE:               { libelle: "Récolté",               badge: "badge-olive" }
};

/** TypeRecolte (Recolte.type) — NORMALE = récolte planifiée */
const TYPE_RECOLTE = {
  NORMALE: { libelle: "Planifiée", badge: "badge-bleu" },
  URGENTE: { libelle: "Urgente",   badge: "badge-rouge" }
};

/** StatutRecolte (Recolte.statut) — ANNULEE : ⚠ valeur ajoutée (annulation par l'agriculteur) */
const STATUT_RECOLTE = {
  EN_ATTENTE: { libelle: "En attente", badge: "badge-ambre" },
  VALIDEE:    { libelle: "Validée",    badge: "badge-bleu" },
  REFUSEE:    { libelle: "Refusée",    badge: "badge-rouge" },
  PLANIFIEE:  { libelle: "Planifiée",  badge: "badge-violet" },
  EN_COURS:   { libelle: "En cours",   badge: "badge-vert" },
  RECOLTEE:   { libelle: "Récoltée",   badge: "badge-olive" },
  ANNULEE:    { libelle: "Annulée",    badge: "badge-gris" }
};

/** StatutTournee (Tournee.statut) */
const STATUT_TOURNEE = {
  PLANIFIEE: { libelle: "Planifiée", badge: "badge-violet" },
  EN_COURS:  { libelle: "En cours",  badge: "badge-vert" },
  TERMINEE:  { libelle: "Terminée",  badge: "badge-olive" },
  ANNULEE:   { libelle: "Annulée",   badge: "badge-gris" }
};

/** StatutAffectation (Affectation.statut) */
const STATUT_AFFECTATION = {
  PLANIFIEE: { libelle: "Planifiée", badge: "badge-violet" },
  EN_COURS:  { libelle: "En cours",  badge: "badge-vert" },
  TERMINEE:  { libelle: "Terminée",  badge: "badge-olive" },
  ANNULEE:   { libelle: "Annulée",   badge: "badge-gris" }
};

/** StatutRessource (Ressource.statut) */
const STATUT_RESSOURCE = {
  DISPONIBLE:     { libelle: "Disponible",     badge: "badge-vert" },
  AFFECTE:        { libelle: "Affecté",        badge: "badge-violet" },
  INDISPONIBLE:   { libelle: "Indisponible",   badge: "badge-ambre" },
  EN_MAINTENANCE: { libelle: "En maintenance", badge: "badge-ambre" },
  HORS_SERVICE:   { libelle: "Hors service",   badge: "badge-rouge" }
};

/** StatutSignalement (Signalement.statut) — ⚠ énumération ajoutée (fiches 2.4.5 et 2.4.12) */
const STATUT_SIGNALEMENT = {
  NOUVELLE: { libelle: "Nouvelle", badge: "badge-rouge" },
  EN_COURS: { libelle: "En cours", badge: "badge-ambre" },
  TRAITEE:  { libelle: "Traitée",  badge: "badge-vert" },
  REJETEE:  { libelle: "Rejetée",  badge: "badge-gris" }
};

/** Types de signalement (fiche 2.4.5) — attribut Signalement.type */
const TYPES_SIGNALEMENT = ["Maturité optimale", "Pluie", "Ravageurs", "Autre"];

/** Variétés d'olives proposées (référentiel ; l'administrateur pourra le compléter) */
const VARIETES = ["Chemlali", "Chetoui", "Oueslati", "Zalmati", "Zarrazi", "Autre"];

/** Variétés réellement proposées : celles réglées par l'administrateur, sinon la liste de départ. */
let varietesServeur = null;       // liste gérée par l'administrateur, lue une fois par page

function listeVarietes() {
  return varietesServeur || VARIETES;
}

/** Étape 5 : lit les variétés sur le serveur (GET /api/parametres) ; liste par défaut en cas d'échec. */
async function chargerVarietes() {
  if (!varietesServeur) {
    try { varietesServeur = (await Api.lire("/api/parametres")).varietes; } catch { /* liste par défaut */ }
  }
  return listeVarietes();
}

/** Motifs d'une récolte urgente (fiche 2.4.4) — attribut Recolte.motifUrgence */
const MOTIFS_URGENCE = ["Maturité avancée", "Risque météo"];

/** Créneaux d'une tournée (Tournee.creneau : entier) */
const CRENEAUX = { 1: "Matin (7h – 12h)", 2: "Après-midi (13h – 18h)" };

/** Profils = sous-classes concrètes d'Utilisateur, avec la page de leur espace */
const PROFILS = {
  Agriculteur:           { libelle: "Agriculteur",              page: "agriculteur.html" },
  ResponsableCollecte:   { libelle: "Responsable de collecte",  page: "collecte.html" },
  ChefEquipe:            { libelle: "Chef d'équipe de récolte", page: "chef-equipe.html" },
  ResponsableLogistique: { libelle: "Responsable logistique",   page: "logistique.html" },
  ResponsablePressoir:   { libelle: "Responsable du pressoir",  page: "pressoir.html" },
  Administrateur:        { libelle: "Administrateur",           page: "admin.html" }
};

/* ---------------------------------------------------------------------
   Transitions autorisées = diagrammes d'états-transitions du rapport.
   L'interface ne propose QUE les actions permises ; le serveur Java
   refusera de toute façon les autres (étape 4).
   --------------------------------------------------------------------- */

/** Récolte (fig. 3.11) + annulation par l'agriculteur avant le démarrage (⚠ ajout) */
const TRANSITIONS_RECOLTE = {
  EN_ATTENTE: ["VALIDEE", "REFUSEE", "ANNULEE"],
  VALIDEE:    ["PLANIFIEE", "ANNULEE"],
  PLANIFIEE:  ["VALIDEE", "EN_COURS", "ANNULEE"],   // VALIDEE = annulerTournee
  EN_COURS:   ["RECOLTEE", "VALIDEE"],              // ⚠ VALIDEE : verger non récolté (A1 de 2.4.13), à replanifier
  REFUSEE:    [],
  RECOLTEE:   [],
  ANNULEE:    []
};

/** Tournée (fig. 3.12) */
const TRANSITIONS_TOURNEE = {
  PLANIFIEE: ["EN_COURS", "ANNULEE"],
  EN_COURS:  ["TERMINEE"],
  TERMINEE:  [],
  ANNULEE:   []
};

/** Signalement (⚠ diagramme à ajouter au rapport) */
const TRANSITIONS_SIGNALEMENT = {
  NOUVELLE: ["EN_COURS", "REJETEE"],
  EN_COURS: ["TRAITEE", "REJETEE"],
  TRAITEE:  [],
  REJETEE:  []
};

/** Vrai si le passage de « depuis » à « vers » est autorisé. */
function transitionAutorisee(transitions, depuis, vers) {
  return (transitions[depuis] ?? []).includes(vers);
}

/** Petit badge HTML pour une valeur d'énumération. Ex. : badgeStatut(STATUT_RECOLTE, "VALIDEE") */
function badgeStatut(enumeration, valeur) {
  const e = enumeration[valeur];
  return e ? `<span class="badge ${e.badge}">${e.libelle}</span>` : echapper(valeur);
}
