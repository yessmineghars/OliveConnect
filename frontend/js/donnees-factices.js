/* =====================================================================
   OliveConnect — Données FICTIVES (étapes 1 et 2 uniquement)
   À l'étape 5, ce fichier sera supprimé : les vergers viendront de
   l'API du serveur (fetch). Les noms des propriétés reprennent les
   attributs de la classe Verger du diagramme de classes détaillé :
   id, nom, localisation, surface, niveauMaturite, statut
   + variete, latitude, longitude (attributs ajoutés, voir CLAUDE.md ⚠).
   Coordonnées GPS réelles de localités autour de Sfax.
   Seules des informations PUBLIQUES figurent ici (aucune donnée
   personnelle d'agriculteur : exigence de la fiche 2.4.2).
   ===================================================================== */

const VERGERS_FACTICES = [
  { id: 1,  nom: "Verger Sakiet Ezzit 1",  localisation: "Sakiet Ezzit",   latitude: 34.805, longitude: 10.765, surface: 4.5,  variete: "Chemlali", niveauMaturite: "MATURE",        statut: "NON_RECOLTE" },
  { id: 2,  nom: "Verger El Ain 2",        localisation: "El Ain",         latitude: 34.770, longitude: 10.705, surface: 2.0,  variete: "Chemlali", niveauMaturite: "EN_MATURATION", statut: "NON_RECOLTE" },
  { id: 3,  nom: "Verger Thyna 4",         localisation: "Thyna",          latitude: 34.672, longitude: 10.690, surface: 6.0,  variete: "Chetoui",  niveauMaturite: "IMMATURE",      statut: "NON_RECOLTE" },
  { id: 4,  nom: "Verger Agareb 1",        localisation: "Agareb",         latitude: 34.742, longitude: 10.528, surface: 12.0, variete: "Chemlali", niveauMaturite: "MATURE",        statut: "PARTIELLEMENT_RECOLTE" },
  { id: 5,  nom: "Verger Bir Ali 3",       localisation: "Bir Ali Ben Khalifa", latitude: 34.735, longitude: 10.100, surface: 20.0, variete: "Chemlali", niveauMaturite: "SURMATURE", statut: "NON_RECOLTE" },
  { id: 6,  nom: "Verger Menzel Chaker 2", localisation: "Menzel Chaker",  latitude: 34.960, longitude: 10.370, surface: 8.0,  variete: "Oueslati", niveauMaturite: "EN_MATURATION", statut: "NON_RECOLTE" },
  { id: 7,  nom: "Verger Sakiet Eddaier",  localisation: "Sakiet Eddaier", latitude: 34.810, longitude: 10.840, surface: 3.0,  variete: "Chetoui",  niveauMaturite: "MATURE",        statut: "RECOLTE" },
  { id: 8,  nom: "Verger Gremda 5",        localisation: "Gremda",         latitude: 34.835, longitude: 10.690, surface: 1.5,  variete: "Oueslati", niveauMaturite: "IMMATURE",      statut: "NON_RECOLTE" },
  { id: 9,  nom: "Verger El Hencha 1",     localisation: "El Hencha",      latitude: 35.000, longitude: 10.640, surface: 15.0, variete: "Chemlali", niveauMaturite: "MATURE",        statut: "PARTIELLEMENT_RECOLTE" },
  { id: 10, nom: "Verger Mahrès 2",        localisation: "Mahrès",         latitude: 34.530, longitude: 10.500, surface: 9.0,  variete: "Zalmati",  niveauMaturite: "EN_MATURATION", statut: "NON_RECOLTE" },
  { id: 11, nom: "Verger Jebiniana 3",     localisation: "Jebiniana",      latitude: 35.035, longitude: 10.905, surface: 5.5,  variete: "Chemlali", niveauMaturite: "SURMATURE",     statut: "RECOLTE" },
  { id: 12, nom: "Verger Skhira 1",        localisation: "Skhira",         latitude: 34.300, longitude: 10.070, surface: 18.0, variete: "Zalmati",  niveauMaturite: "IMMATURE",      statut: "NON_RECOLTE" },
  { id: 13, nom: "Verger Agareb 4",        localisation: "Agareb",         latitude: 34.760, longitude: 10.560, surface: 7.0,  variete: "Chetoui",  niveauMaturite: "EN_MATURATION", statut: "NON_RECOLTE" },
  { id: 14, nom: "Verger Ghraiba 2",       localisation: "Ghraiba",        latitude: 34.505, longitude: 10.215, surface: 25.0, variete: "Chemlali", niveauMaturite: "MATURE",        statut: "NON_RECOLTE" }
];
