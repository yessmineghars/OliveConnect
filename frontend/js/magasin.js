/* =====================================================================
   OliveConnect — « Magasin » de données (étape 2 uniquement)
   Joue provisoirement le rôle du serveur : il garde les données dans le
   localStorage du navigateur, pour que les actions d'un profil soient
   visibles par les autres (ex. : l'agriculteur déclare une récolte, le
   responsable de collecte la voit en se connectant ensuite).
   À l'étape 5, chaque fonction sera remplacée par un appel à l'API REST
   (fetch) : les pages n'auront presque pas à changer.
   ===================================================================== */

const Magasin = (() => {
  const CLE = "oliveconnect-donnees-v3";   // v3 : nombreArbres, demandesModification, parametres

  /** Lit tout le contenu du magasin (ou l'initialise avec les données fictives). */
  function charger() {
    const texte = localStorage.getItem(CLE);
    if (texte) return JSON.parse(texte);
    const initial = structuredClone(DONNEES_FACTICES);   // copie, pour ne pas modifier l'original
    localStorage.setItem(CLE, JSON.stringify(initial));
    return initial;
  }

  function enregistrer(donnees) {
    localStorage.setItem(CLE, JSON.stringify(donnees));
  }

  return {
    /** Tous les objets d'une collection, ex. Magasin.lire("vergers") */
    lire(collection) {
      return charger()[collection] ?? [];
    },

    /** Un objet par son identifiant, ex. Magasin.trouver("vergers", 4) */
    trouver(collection, id) {
      return this.lire(collection).find(o => (o.id ?? o.idSuivi) === Number(id)) ?? null;
    },

    /** Ajoute un objet et lui donne un nouvel identifiant ; renvoie l'objet créé. */
    ajouter(collection, objet) {
      const donnees = charger();
      const liste = donnees[collection] ?? (donnees[collection] = []);
      const nouvelId = liste.reduce((max, o) => Math.max(max, o.id ?? o.idSuivi ?? 0), 0) + 1;
      const cree = { id: nouvelId, ...objet };
      liste.push(cree);
      enregistrer(donnees);
      return cree;
    },

    /** Modifie certains champs d'un objet ; renvoie l'objet modifié. */
    modifier(collection, id, changements) {
      const donnees = charger();
      const objet = donnees[collection].find(o => o.id === Number(id));
      if (!objet) throw new Error(`${collection} n°${id} introuvable`);
      Object.assign(objet, changements);
      enregistrer(donnees);
      return objet;
    },

    /** Supprime un objet. */
    supprimer(collection, id) {
      const donnees = charger();
      donnees[collection] = donnees[collection].filter(o => o.id !== Number(id));
      enregistrer(donnees);
    },

    /** Crée une notification pour un utilisateur (classe Notification). */
    notifier(destinataireId, message) {
      return this.ajouter("notifications", {
        destinataireId, message, dateEnvoi: maintenant(), lue: false
      });
    },

    /** Remet les données de démonstration de départ. */
    reinitialiser() {
      localStorage.removeItem(CLE);
      charger();
    }
  };
})();

/** Date et heure actuelles au format « 2026-12-08T14:30 ». */
function maintenant() {
  const d = new Date();
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());   // heure locale
  return d.toISOString().slice(0, 16);
}

/** Date du jour au format « 2026-12-08 ». */
function aujourdhui() {
  return maintenant().slice(0, 10);
}

/** Affiche une date ISO en français : « 08/12/2026 » ou « 08/12/2026 à 14:30 ». */
function formaterDate(iso) {
  if (!iso) return "—";
  const [date, heure] = iso.split("T");
  const [a, m, j] = date.split("-");
  return heure ? `${j}/${m}/${a} à ${heure.slice(0, 5)}` : `${j}/${m}/${a}`;
}
