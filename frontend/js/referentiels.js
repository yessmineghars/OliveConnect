/* =====================================================================
   OliveConnect — Référentiels côté interface
   Pour chaque ÉNUMÉRATION du diagramme de classes, on associe à chaque
   valeur (identique au rapport) un libellé lisible et une couleur.
   Les clés (MATURE, RECOLTE…) sont exactement celles que le serveur
   Java enverra plus tard : l'interface reste cohérente avec l'UML.
   ===================================================================== */

/** Énumération NiveauMat (attribut Verger.niveauMaturite) */
const NIVEAU_MAT = {
  IMMATURE:      { libelle: "Immature",      couleur: "#8DB255" },
  EN_MATURATION: { libelle: "En maturation", couleur: "#D4A72C" },
  MATURE:        { libelle: "Mature",        couleur: "#6B3E75" },
  SURMATURE:     { libelle: "Surmature",     couleur: "#3B2A20" }
};

/** Énumération StatutVerger (attribut Verger.statut) = statut de récolte du verger */
const STATUT_VERGER = {
  NON_RECOLTE:           { libelle: "Non récolté",           badge: "badge-ambre" },
  PARTIELLEMENT_RECOLTE: { libelle: "Partiellement récolté", badge: "badge-vert" },
  RECOLTE:               { libelle: "Récolté",               badge: "badge-olive" }
};
