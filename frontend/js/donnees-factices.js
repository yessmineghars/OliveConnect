/* =====================================================================
   OliveConnect — Données FICTIVES de démonstration (étapes 1 et 2)
   Chaque tableau correspond à une classe du diagramme de classes
   détaillé ; les propriétés reprennent ses attributs. Les associations
   sont représentées par l'identifiant de l'objet lié (ex. vergerId).
   À l'étape 5, ce fichier sera supprimé : les données viendront de l'API.
   Coordonnées GPS réelles de localités autour de Sfax ; personnes fictives.
   ===================================================================== */

const DONNEES_FACTICES = {

  /* Utilisateur (abstraite) et ses sous-classes : le « profil » = nom de la sous-classe.
     Mots de passe en clair UNIQUEMENT ici (factice) : chiffrés côté serveur à l'étape 4. */
  utilisateurs: [
    { id: 1, nom: "Trabelsi",  prenom: "Mohamed", login: "agri1",      motDePasse: "olive2026", profil: "Agriculteur",           email: "m.trabelsi@exemple.tn", telephone: "98123456", actif: true },
    { id: 2, nom: "Ben Salah", prenom: "Fatma",   login: "agri2",      motDePasse: "olive2026", profil: "Agriculteur",           email: "f.bensalah@exemple.tn", telephone: "97234567", actif: true },
    { id: 3, nom: "Karray",    prenom: "Sami",    login: "collecte",   motDePasse: "olive2026", profil: "ResponsableCollecte",   email: "s.karray@exemple.tn",   telephone: "96345678", actif: true },
    { id: 4, nom: "Jemli",     prenom: "Hedi",    login: "chef",       motDePasse: "olive2026", profil: "ChefEquipe",            email: "h.jemli@exemple.tn",    telephone: "95456789", actif: true },
    { id: 5, nom: "Masmoudi",  prenom: "Leila",   login: "logistique", motDePasse: "olive2026", profil: "ResponsableLogistique", email: "l.masmoudi@exemple.tn", telephone: "94567890", actif: true },
    { id: 6, nom: "Ellouze",   prenom: "Nabil",   login: "pressoir",   motDePasse: "olive2026", profil: "ResponsablePressoir",   email: "n.ellouze@exemple.tn",  telephone: "93678901", actif: true, pressoirId: 1 },
    { id: 7, nom: "Gharbi",    prenom: "Amel",    login: "admin",      motDePasse: "olive2026", profil: "Administrateur",        email: "a.gharbi@exemple.tn",   telephone: "92789012", actif: true }
  ],

  /* Demandes d'inscription (fiche 2.4.1) — ⚠ classe à ajouter au rapport */
  demandesInscription: [
    { id: 1, nom: "Hammami", prenom: "Youssef", cin: "09876543", telephone: "99111222", email: "y.hammami@exemple.tn",
      adresse: "Route de Mahdia km 8, Sfax", nbVergers: 2, localisationVergers: "Jebiniana", dateDemande: "2026-12-06", statut: "EN_ATTENTE" }
  ],

  /* Verger (+ variete, latitude, longitude, nombreArbres ⚠ ajoutés) — association « possède » : agriculteurId */
  vergers: [
    { id: 1,  nom: "Verger Sakiet Ezzit 1",  localisation: "Sakiet Ezzit",        latitude: 34.805, longitude: 10.765, surface: 4.5,  nombreArbres: 450, variete: "Chemlali", niveauMaturite: "MATURE",        statut: "NON_RECOLTE",           agriculteurId: 1 },
    { id: 2,  nom: "Verger El Ain 2",        localisation: "El Ain",              latitude: 34.770, longitude: 10.705, surface: 2.0,  nombreArbres: 200, variete: "Chemlali", niveauMaturite: "EN_MATURATION", statut: "NON_RECOLTE",           agriculteurId: 2 },
    { id: 3,  nom: "Verger Thyna 4",         localisation: "Thyna",               latitude: 34.672, longitude: 10.690, surface: 6.0,  nombreArbres: 600, variete: "Chetoui",  niveauMaturite: "IMMATURE",      statut: "NON_RECOLTE",           agriculteurId: 2 },
    { id: 4,  nom: "Verger Agareb 1",        localisation: "Agareb",              latitude: 34.742, longitude: 10.528, surface: 12.0, nombreArbres: 1200, variete: "Chemlali", niveauMaturite: "MATURE",        statut: "PARTIELLEMENT_RECOLTE", agriculteurId: 1 },
    { id: 5,  nom: "Verger Bir Ali 3",       localisation: "Bir Ali Ben Khalifa", latitude: 34.735, longitude: 10.100, surface: 20.0, nombreArbres: 2000, variete: "Chemlali", niveauMaturite: "SURMATURE",     statut: "NON_RECOLTE",           agriculteurId: 2 },
    { id: 6,  nom: "Verger Menzel Chaker 2", localisation: "Menzel Chaker",       latitude: 34.960, longitude: 10.370, surface: 8.0,  nombreArbres: 800, variete: "Oueslati", niveauMaturite: "EN_MATURATION", statut: "NON_RECOLTE",           agriculteurId: 2 },
    { id: 7,  nom: "Verger Sakiet Eddaier",  localisation: "Sakiet Eddaier",      latitude: 34.810, longitude: 10.840, surface: 3.0,  nombreArbres: 300, variete: "Chetoui",  niveauMaturite: "MATURE",        statut: "RECOLTE",               agriculteurId: 1 },
    { id: 8,  nom: "Verger Gremda 5",        localisation: "Gremda",              latitude: 34.835, longitude: 10.690, surface: 1.5,  nombreArbres: 150, variete: "Oueslati", niveauMaturite: "IMMATURE",      statut: "NON_RECOLTE",           agriculteurId: 2 },
    { id: 9,  nom: "Verger El Hencha 1",     localisation: "El Hencha",           latitude: 35.000, longitude: 10.640, surface: 15.0, nombreArbres: 1500, variete: "Chemlali", niveauMaturite: "MATURE",        statut: "PARTIELLEMENT_RECOLTE", agriculteurId: 2 },
    { id: 10, nom: "Verger Mahrès 2",        localisation: "Mahrès",              latitude: 34.530, longitude: 10.500, surface: 9.0,  nombreArbres: 900, variete: "Zalmati",  niveauMaturite: "EN_MATURATION", statut: "NON_RECOLTE",           agriculteurId: 1 },
    { id: 11, nom: "Verger Jebiniana 3",     localisation: "Jebiniana",           latitude: 35.035, longitude: 10.905, surface: 5.5,  nombreArbres: 550, variete: "Chemlali", niveauMaturite: "SURMATURE",     statut: "RECOLTE",               agriculteurId: 2 },
    { id: 12, nom: "Verger Skhira 1",        localisation: "Skhira",              latitude: 34.300, longitude: 10.070, surface: 18.0, nombreArbres: 1800, variete: "Zalmati",  niveauMaturite: "IMMATURE",      statut: "NON_RECOLTE",           agriculteurId: 2 },
    { id: 13, nom: "Verger Agareb 4",        localisation: "Agareb",              latitude: 34.760, longitude: 10.560, surface: 7.0,  nombreArbres: 700, variete: "Chetoui",  niveauMaturite: "EN_MATURATION", statut: "NON_RECOLTE",           agriculteurId: 1 },
    { id: 14, nom: "Verger Ghraiba 2",       localisation: "Ghraiba",             latitude: 34.505, longitude: 10.215, surface: 25.0, nombreArbres: 2500, variete: "Chemlali", niveauMaturite: "MATURE",        statut: "NON_RECOLTE",           agriculteurId: 2 }
  ],

  /* Pressoir (+ latitude/longitude pour la carte) */
  pressoirs: [
    { id: 1, nom: "Pressoir Nord",   localisation: "Sakiet Ezzit", capaciteDisponibleKg: 18000 },
    { id: 2, nom: "Pressoir Centre", localisation: "El Ain",       capaciteDisponibleKg: 25000 },
    { id: 3, nom: "Pressoir Sud",    localisation: "Thyna",        capaciteDisponibleKg: 12000 }
  ],

  /* Recolte — association « provient de » : vergerId ; « regroupe » : tourneeId (0..1) */
  recoltes: [
    { id: 1, vergerId: 1,  type: "NORMALE", variete: "Chemlali", quantiteEstimee: 3000, quantiteRecoltee: 0,    dateSouhaitee: "2026-12-12", motifUrgence: "",               prioritaire: false, avancement: 0,  statut: "EN_ATTENTE", tourneeId: null, dateDeclaration: "2026-12-07" },
    { id: 2, vergerId: 5,  type: "URGENTE", variete: "Chemlali", quantiteEstimee: 9000, quantiteRecoltee: 0,    dateSouhaitee: "2026-12-10", motifUrgence: "Maturité avancée", prioritaire: true,  avancement: 0,  statut: "EN_ATTENTE", tourneeId: null, dateDeclaration: "2026-12-08" },
    { id: 3, vergerId: 4,  type: "NORMALE", variete: "Chemlali", quantiteEstimee: 6000, quantiteRecoltee: 2500, dateSouhaitee: "2026-12-08", motifUrgence: "",               prioritaire: false, avancement: 40, statut: "EN_COURS",   tourneeId: 1,    dateDeclaration: "2026-12-01" },
    { id: 4, vergerId: 9,  type: "NORMALE", variete: "Chemlali", quantiteEstimee: 7000, quantiteRecoltee: 3000, dateSouhaitee: "2026-12-08", motifUrgence: "",               prioritaire: false, avancement: 45, statut: "EN_COURS",   tourneeId: 1,    dateDeclaration: "2026-12-02" },
    { id: 5, vergerId: 14, type: "NORMALE", variete: "Chemlali", quantiteEstimee: 8000, quantiteRecoltee: 0,    dateSouhaitee: "2026-12-14", motifUrgence: "",               prioritaire: false, avancement: 0,  statut: "VALIDEE",    tourneeId: null, dateDeclaration: "2026-12-05" },
    { id: 6, vergerId: 7,  type: "NORMALE", variete: "Chetoui",  quantiteEstimee: 2000, quantiteRecoltee: 2100, dateSouhaitee: "2026-12-03", motifUrgence: "",               prioritaire: false, avancement: 100, statut: "RECOLTEE",  tourneeId: 2,    dateDeclaration: "2026-11-28" },
    { id: 7, vergerId: 11, type: "NORMALE", variete: "Chemlali", quantiteEstimee: 3500, quantiteRecoltee: 3300, dateSouhaitee: "2026-12-03", motifUrgence: "",               prioritaire: false, avancement: 100, statut: "RECOLTEE",  tourneeId: 2,    dateDeclaration: "2026-11-27" }
  ],

  /* DemandeModification (⚠ classe à ajouter au rapport, fiche 2.4.6 : « extend » Demande de modification / de suppression)
     type : MODIFICATION ou ANNULATION ; statut : EN_ATTENTE, ACCEPTEE, REFUSEE */
  demandesModification: [],

  /* Tournee — « dirige » : chefEquipeId ; destination : pressoirId (⚠ association ajoutée) */
  tournees: [
    { id: 1, date: "2026-12-08", creneau: 1, poidsEstimeKg: 13000, statut: "EN_COURS", chefEquipeId: 4, pressoirId: 1 },
    { id: 2, date: "2026-12-03", creneau: 1, poidsEstimeKg: 5500,  statut: "TERMINEE", chefEquipeId: 4, pressoirId: 1 }
  ],

  /* SuiviTournee — historique des changements de statut d'une tournée */
  suivisTournee: [
    { idSuivi: 1, tourneeId: 2, dateMiseAJour: "2026-12-03T07:30", ancienStatut: "PLANIFIEE", nouveauStatut: "EN_COURS" },
    { idSuivi: 2, tourneeId: 2, dateMiseAJour: "2026-12-03T16:10", ancienStatut: "EN_COURS",  nouveauStatut: "TERMINEE" },
    { idSuivi: 3, tourneeId: 1, dateMiseAJour: "2026-12-08T07:15", ancienStatut: "PLANIFIEE", nouveauStatut: "EN_COURS" }
  ],

  /* Ressource (abstraite) → Ouvrier ; Materiel → Tracteur, Benne. « type » = nom de la classe concrète.
     Les matériels simples (filets, vibreurs) ont une quantité en stock : approvisionnements. */
  ressources: [
    { id: 1,  type: "Ouvrier",  nom: "Ali Chaabane",     fonction: "Cueilleur",         telephone: "50111222", statut: "AFFECTE" },
    { id: 2,  type: "Ouvrier",  nom: "Mounir Feki",      fonction: "Cueilleur",         telephone: "50222333", statut: "AFFECTE" },
    { id: 3,  type: "Ouvrier",  nom: "Salma Driss",      fonction: "Conductrice",       telephone: "50333444", statut: "DISPONIBLE" },
    { id: 4,  type: "Ouvrier",  nom: "Karim Bouaziz",    fonction: "Cueilleur",         telephone: "50444555", statut: "DISPONIBLE" },
    { id: 5,  type: "Ouvrier",  nom: "Rim Zouari",       fonction: "Opératrice vibreur", telephone: "50555666", statut: "INDISPONIBLE" },
    { id: 6,  type: "Tracteur", nom: "Tracteur T1",      reference: 101, modele: "New Holland TD5",   quantite: 1, statut: "AFFECTE" },
    { id: 7,  type: "Tracteur", nom: "Tracteur T2",      reference: 102, modele: "Massey Ferguson 375", quantite: 1, statut: "DISPONIBLE" },
    { id: 8,  type: "Tracteur", nom: "Tracteur T3",      reference: 103, modele: "John Deere 5075E",  quantite: 1, statut: "EN_MAINTENANCE" },
    { id: 9,  type: "Benne",    nom: "Benne B1",         reference: 201, capaciteKg: 7000, quantite: 1, statut: "AFFECTE" },
    { id: 10, type: "Benne",    nom: "Benne B2",         reference: 202, capaciteKg: 7000, quantite: 1, statut: "AFFECTE" },
    { id: 11, type: "Benne",    nom: "Benne B3",         reference: 203, capaciteKg: 5000, quantite: 1, statut: "DISPONIBLE" },
    { id: 12, type: "Benne",    nom: "Benne B4",         reference: 204, capaciteKg: 5000, quantite: 1, statut: "DISPONIBLE" },
    { id: 13, type: "Materiel", nom: "Filets de récolte", reference: 301, typeMateriel: "Filet",   quantite: 40, statut: "DISPONIBLE" },
    { id: 14, type: "Materiel", nom: "Vibreurs portatifs", reference: 302, typeMateriel: "Vibreur", quantite: 6,  statut: "DISPONIBLE" }
  ],

  /* Affectation — une ressource affectée à une tournée sur une période */
  affectations: [
    { id: 1, ressourceId: 1,  tourneeId: 1, dateDebut: "2026-12-08", dateFin: "2026-12-08", statut: "EN_COURS" },
    { id: 2, ressourceId: 2,  tourneeId: 1, dateDebut: "2026-12-08", dateFin: "2026-12-08", statut: "EN_COURS" },
    { id: 3, ressourceId: 6,  tourneeId: 1, dateDebut: "2026-12-08", dateFin: "2026-12-08", statut: "EN_COURS" },
    { id: 4, ressourceId: 9,  tourneeId: 1, dateDebut: "2026-12-08", dateFin: "2026-12-08", statut: "EN_COURS" },
    { id: 5, ressourceId: 10, tourneeId: 1, dateDebut: "2026-12-08", dateFin: "2026-12-08", statut: "EN_COURS" },
    { id: 6, ressourceId: 1,  tourneeId: 2, dateDebut: "2026-12-03", dateFin: "2026-12-03", statut: "TERMINEE" },
    { id: 7, ressourceId: 9,  tourneeId: 2, dateDebut: "2026-12-03", dateFin: "2026-12-03", statut: "TERMINEE" }
  ],

  /* Disponibilite — périodes d'indisponibilité déclarées (panne, absence) */
  disponibilites: [
    { id: 1, ressourceId: 5, dateDebut: "2026-12-07", dateFin: "2026-12-11", motif: "Absence (maladie)" },
    { id: 2, ressourceId: 8, dateDebut: "2026-12-05", dateFin: "2026-12-15", motif: "Panne de l'embrayage" }
  ],

  /* ReceptionOlives — « provient de » : tourneeId ; « concerne » : benneId ; « reçoit » : pressoirId */
  receptions: [
    { id: 1, tourneeId: 2, benneId: 9, pressoirId: 1, dateReception: "2026-12-03T17:05", poids: 5350, qualite: "Extra" }
  ],

  /* Signalement (+ latitude/longitude ⚠) — « crée » : agriculteurId ; « concerne » : vergerId */
  signalements: [
    { id: 1, vergerId: 5, agriculteurId: 2, dateSignalement: "2026-12-08T08:20", type: "Maturité optimale", description: "Les olives noircissent rapidement, risque de surmaturité.", gravite: "Élevée",  statut: "NOUVELLE", latitude: 34.736, longitude: 10.101 },
    { id: 2, vergerId: 13, agriculteurId: 1, dateSignalement: "2026-12-06T17:45", type: "Ravageurs",        description: "Présence de mouche de l'olive sur la parcelle est.",     gravite: "Moyenne", statut: "EN_COURS", latitude: 34.761, longitude: 10.561 }
  ],

  /* SuiviSignalement — historique du traitement d'un signalement */
  suivisSignalement: [
    { id: 1, signalementId: 2, date: "2026-12-07T09:00", commentaire: "Pris en charge, visite prévue.", nouveauStatut: "EN_COURS" }
  ],

  /* Paramètres : seuils de la vérification avant planification (fiche 2.4.11), modifiables par l'Administrateur
     (⚠ à ajouter au rapport : classe Parametres ou attributs de configuration) */
  parametres: [
    { id: 1, maturiteMinimale: "EN_MATURATION", pluieMaxMm: 5 }
  ],

  /* Notification — « reçoit » : destinataireId */
  notifications: [
    { id: 1, destinataireId: 1, dateEnvoi: "2026-12-07T10:00", message: "Votre récolte du verger Agareb 1 est planifiée le 08/12/2026 (tournée n°1).", lue: false },
    { id: 2, destinataireId: 3, dateEnvoi: "2026-12-08T08:20", message: "Nouvelle récolte URGENTE déclarée : Verger Bir Ali 3.", lue: false },
    { id: 3, destinataireId: 3, dateEnvoi: "2026-12-08T08:21", message: "Nouvelle alerte « Maturité optimale » : Verger Bir Ali 3.", lue: false },
    { id: 4, destinataireId: 7, dateEnvoi: "2026-12-06T12:00", message: "Nouvelle demande d'inscription : Youssef Hammami.", lue: false }
  ]
};
